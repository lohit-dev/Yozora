package com.king_grey.yozora.data.models

/** The on/off settings. [key] is the name each is saved under, [default] what it is until changed. */
enum class Toggle(val key: String, val default: Boolean) {
    Autoplay("autoplay_next", true),
    SkipIntros("skip_intros", true),
    WifiOnly("wifi_only", true),
    NewEpisodes("notify_episodes", true),
    SeasonStarts("notify_seasons", true),
    Reminders("notify_reminders", true),
    RemoveWatched("remove_watched", true),
    DownloadNext("download_next", false),
    SubtitleBox("subtitle_box", false),
    SubtitleRaised("subtitle_raised", false),
    SubtitlesAlways("subtitles_always", true),
    Adult("show_adult", false),
    HoldSpeed("hold_speed", true),
    PictureInPicture("picture_in_picture", true),
    NotifyDownloads("notify_downloads", true),
    NotifyWatching("notify_watching", true),
    NotifyRewatching("notify_rewatching", true),
    NotifyPlanning("notify_planning", false),
    QuietHours("quiet_hours", false),
    Vibrate("vibrate", true),
    HideSpoilers("hide_spoilers", false),
}

enum class AudioLanguage(val label: String) { Japanese("Japanese"), English("English") }

enum class SubtitleStyle(val label: String) { Plain("Plain"), Outline("Outline"), Box("Box"), Shadow("Shadow") }

enum class SubtitleSize(val label: String, val sp: Int) { Small("Small", 18), Medium("Medium", 23), Large("Large", 28) }

enum class DownloadQuality(val label: String, val detail: String, val height: Int) {
    Low("Low", "360p, about 120 MB per episode", 360),
    Standard("Standard", "480p, about 190 MB per episode", 480),
    High("High", "720p, about 380 MB per episode", 720),
    Best("Best", "1080p, about 720 MB per episode", 1080),
}

enum class PlaybackSpeed(val label: String, val value: Float) {
    Slow("0.75\u00D7", 0.75f), Normal("1\u00D7", 1f), Faster("1.25\u00D7", 1.25f), Fast("1.5\u00D7", 1.5f), Double("2\u00D7", 2f)
}

/** How the picture sits on the screen when an episode opens. The player's button still changes it. */
enum class PictureFit(val label: String) { Fit("Fit"), Crop("Crop"), Stretch("Stretch") }

enum class SeekStep(val label: String, val seconds: Int) { Five("5 s", 5), Ten("10 s", 10), Fifteen("15 s", 15), Thirty("30 s", 30) }

/** How far into an episode it counts as watched. */
enum class WatchedAt(val label: String, val fraction: Float) {
    P75("75%", 0.75f), P85("85%", 0.85f), P90("90%", 0.9f), P95("95%", 0.95f)
}

enum class CheckEvery(val label: String, val hours: Long) { Hourly("Every hour", 1), ThreeHours("Every 3 hours", 3), Daily("Once a day", 24) }

/** Notices that arrive between [from] and [to], across midnight or not, make no sound. */
enum class QuietRange(val label: String, val from: Int, val to: Int) {
    Evening("22:00 \u2013 07:00", 22, 7),
    Night("23:00 \u2013 07:00", 23, 7),
    Midnight("00:00 \u2013 08:00", 0, 8),
    Late("01:00 \u2013 09:00", 1, 9);

    operator fun contains(hour: Int): Boolean = if (from < to) hour in from until to else hour >= from || hour < to
}

/** Which of a show's names is shown, where AniList has both. */
enum class TitleLanguage(val label: String) { English("English"), Romaji("Romaji") }
