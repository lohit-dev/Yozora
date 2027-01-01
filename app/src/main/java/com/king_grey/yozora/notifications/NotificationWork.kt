package com.king_grey.yozora.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.king_grey.yozora.data.models.AiringEpisode
import com.king_grey.yozora.data.models.AppNotification
import com.king_grey.yozora.data.models.NotificationKind
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.data.models.notificationsFor
import com.king_grey.yozora.data.models.toNotification
import com.king_grey.yozora.data.repositories.LibraryRepository
import com.king_grey.yozora.data.repositories.NotificationRepository
import com.king_grey.yozora.data.repositories.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

private const val SlotKey = "slot"
private const val ItemKey = "item"
private fun reminderWork(id: Long) = "reminder-$id"

/** Queues the background work: a regular check, and one job per reminder. Both survive a restart of the phone. */
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    fun startChecking() {
        // Keeps whatever interval is already queued.
        enqueueChecks(1, ExistingPeriodicWorkPolicy.KEEP)
        checkNow()
    }

    fun setInterval(hours: Long) = enqueueChecks(hours, ExistingPeriodicWorkPolicy.UPDATE)

    private fun enqueueChecks(hours: Long, policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<AiringCheckWorker>(hours, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("airing-check", policy, request)
    }

    /** A check straight away, so opening the app does not wait up to an hour for one. */
    fun checkNow() {
        val request = OneTimeWorkRequestBuilder<AiringCheckWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("airing-check-now", ExistingWorkPolicy.KEEP, request)
    }

    /** Announces an episode of a followed show when it airs, not at the next hourly check. */
    fun announce(item: AppNotification) {
        val delay = Duration.between(clock.instant(), item.at).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<AnnounceWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ItemKey to Json.encodeToString(AppNotification.serializer(), item)))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("announce-${item.kind}-${item.id}", ExistingWorkPolicy.REPLACE, request)
    }

    /** Fires when [episode] airs. Android may delay it a few minutes to save battery. */
    fun schedule(episode: AiringEpisode) {
        val delay = Duration.between(clock.instant(), episode.airsAt).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(SlotKey to episode.id))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(reminderWork(episode.id), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(id: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(reminderWork(id))
    }
}

/** What the workers need from Hilt; WorkManager builds them itself. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun notifications(): NotificationRepository
    fun settings(): SettingsRepository
    fun library(): LibraryRepository
    fun airing(): AiringSource
    fun notifier(): Notifier
    fun scheduler(): NotificationScheduler
    fun clock(): Clock
}

private fun Context.entryPoint() =
    EntryPointAccessors.fromApplication(applicationContext, NotificationEntryPoint::class.java)

/** Lists and announces what aired since the last check, and moves reminders whose air time has changed. */
class AiringCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        val app = applicationContext.entryPoint()
        announceAired(app)
        moveReminders(app)
        Result.success()
    } catch (_: IOException) {
        Result.retry()
    }

    private suspend fun announceAired(app: NotificationEntryPoint) {
        val now = app.clock().instant()
        // The first run only notes the time, so installing the app does not announce old episodes.
        val last = app.notifications().lastCheck() ?: now
        val settings = app.settings().settings.first()
        val newEpisodes = settings.isOn(Toggle.NewEpisodes)
        val seasonStarts = settings.isOn(Toggle.SeasonStarts)
        if (newEpisodes || seasonStarts) {
            val entries = app.library().current(refresh = true)
            fun idsOn(status: WatchStatus) = entries.filter { it.status == status }.mapTo(HashSet()) { it.id }
            val followed = listOfNotNull(
                WatchStatus.Watching.takeIf { settings.isOn(Toggle.NotifyWatching) },
                WatchStatus.Rewatching.takeIf { settings.isOn(Toggle.NotifyRewatching) },
                WatchStatus.Planning.takeIf { settings.isOn(Toggle.NotifyPlanning) },
            )
            val watching = if (newEpisodes) followed.flatMapTo(HashSet()) { idsOn(it) } else emptySet<Long>()
            val planning = if (seasonStarts) idsOn(WatchStatus.Planning) else emptySet<Long>()
            val from = maxOf(last, now - MaxLookBack)
            val aired = app.airing().between(watching + planning, from, now)
            app.notifications().add(notificationsFor(aired, watching, planning)).forEach { app.notifier().post(it) }
            // And what is due before long is timed to the minute it airs.
            val due = app.airing().between(watching + planning, now, now + AlertAhead)
            notificationsFor(due, watching, planning).forEach(app.scheduler()::announce)
        }
        app.notifications().setLastCheck(now)
    }

    private suspend fun moveReminders(app: NotificationEntryPoint) {
        val reminders = app.notifications().reminders.first()
        if (reminders.isEmpty()) return
        val now = app.clock().instant()
        val titles = reminders.values.mapTo(HashSet()) { it.titleId }
        app.airing().between(titles, now, now + LookAhead).forEach { fresh ->
            val saved = reminders[fresh.id] ?: return@forEach
            if (saved.airsAt != fresh.airsAt) {
                app.notifications().setReminder(fresh)
                app.scheduler().schedule(fresh)
            }
        }
    }

    private companion object {
        /** After a long time offline, only the last few days are worth telling about. */
        val MaxLookBack: Duration = Duration.ofDays(3)
        val LookAhead: Duration = Duration.ofDays(14)
        val AlertAhead: Duration = Duration.ofHours(36)
    }
}

/** Runs when an episode of a followed show airs. */
class AnnounceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.entryPoint()
        val item = inputData.getString(ItemKey)
            ?.let { runCatching { Json.decodeFromString(AppNotification.serializer(), it) }.getOrNull() }
            ?: return Result.success()
        val toggle = if (item.kind == NotificationKind.Season) Toggle.SeasonStarts else Toggle.NewEpisodes
        if (app.settings().settings.first().isOn(toggle)) {
            // Listed once: the hourly check finds it already there.
            app.notifications().add(listOf(item)).forEach { app.notifier().post(it) }
        }
        return Result.success()
    }
}

/** Runs when a reminded episode airs. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.entryPoint()
        val id = inputData.getLong(SlotKey, -1)
        val episode = app.notifications().reminders.first()[id] ?: return Result.success()
        if (app.settings().settings.first().isOn(Toggle.Reminders)) {
            app.notifications().add(listOf(episode.toNotification(NotificationKind.Reminder)))
                .forEach { app.notifier().post(it) }
        }
        app.notifications().removeReminder(id)
        return Result.success()
    }
}
