package com.king_grey.yozora

import android.app.Application
import com.king_grey.yozora.di.AnimeExtensionInjektModule
import dagger.hilt.android.HiltAndroidApp
import dev.mihon.injekt.patchInjekt
import eu.kanade.tachiyomi.network.NetworkHelper
import javax.inject.Inject
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import com.king_grey.yozora.notifications.NotificationScheduler

@HiltAndroidApp
class YozoraApplication : Application() {
    @Inject lateinit var extensionNetworkHelper: NetworkHelper
    @Inject lateinit var extensionJson: Json
    @Inject lateinit var notificationScheduler: NotificationScheduler

    override fun onCreate() {
        super.onCreate()
        notificationScheduler.startChecking()
        patchInjekt()
        Injekt.importModule(AnimeExtensionInjektModule(this, extensionNetworkHelper, extensionJson))
    }
}
