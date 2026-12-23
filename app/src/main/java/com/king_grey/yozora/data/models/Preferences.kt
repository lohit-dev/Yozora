package com.king_grey.yozora.data.models

/** The on/off settings. [key] is the name each is saved under, [default] what it is until changed. */
enum class Toggle(val key: String, val default: Boolean) {
    Autoplay("autoplay_next", true),
    SkipIntros("skip_intros", true),
    WifiOnly("wifi_only", true),
    NewEpisodes("notify_episodes", true),
    SeasonStarts("notify_seasons", true),
    Reminders("notify_reminders", false),
}

enum class AudioLanguage(val label: String) { Japanese("Japanese"), English("English") }

enum class SubtitleStyle(val label: String) { Plain("Plain"), Outline("Outline"), Box("Box"), Shadow("Shadow") }

enum class DownloadQuality(val label: String) { Best("Best \u00B7 1080p"), High("High \u00B7 720p"), Saver("Data saver \u00B7 480p") }
