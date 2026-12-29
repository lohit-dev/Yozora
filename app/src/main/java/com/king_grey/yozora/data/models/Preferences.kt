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
}

enum class AudioLanguage(val label: String) { Japanese("Japanese"), English("English") }

enum class SubtitleStyle(val label: String) { Plain("Plain"), Outline("Outline"), Box("Box"), Shadow("Shadow") }

enum class SubtitleSize(val label: String, val sp: Int) { Small("Small", 13), Medium("Medium", 17), Large("Large", 21) }

enum class DownloadQuality(val label: String, val detail: String, val height: Int) {
    Low("Low", "360p, about 120 MB per episode", 360),
    Standard("Standard", "480p, about 190 MB per episode", 480),
    High("High", "720p, about 380 MB per episode", 720),
    Best("Best", "1080p, about 720 MB per episode", 1080),
}
