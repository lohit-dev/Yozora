package com.king_grey.yozora.data.models

/**
 * The settings as last read, for code with no way to wait for them: name mapping, notification posting and the
 * first frame of the player. [com.king_grey.yozora.data.repositories.SettingsRepository] keeps it current.
 */
object CurrentSettings {
    @Volatile
    var value: UserSettings = UserSettings()
}
