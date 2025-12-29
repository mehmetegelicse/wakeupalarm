package com.dailyapps.wakeupalarm.data

/**
 * Represents a custom in-app alarm sound using its filename
 */
data class AppRingtone(
    val name: String,     // Display name (e.g., "Siren")
    val fileName: String  // Resource name (e.g., "siren")
)

/**
 * Provides the list of all available custom alarm sounds
 */
object RingtoneProvider {

    /**
     * Returns all available custom alarm sounds.
     * These sounds should be placed in res/raw/
     */
    fun getAllRingtones(): List<AppRingtone> {
        return listOf(
            AppRingtone(name = "Siren", fileName = "siren"),
            AppRingtone(name = "Digital Alarm", fileName = "digital_alarm"),
            AppRingtone(name = "Nature", fileName = "nature"),
            AppRingtone(name = "Classic Bell", fileName = "classic_bell"),
            AppRingtone(name = "Gentle Wake", fileName = "gentle_wake")
        )
    }

    /**
     * Gets the default ringtone
     */
    fun getDefaultRingtone(): AppRingtone {
        return getAllRingtones().first()
    }

    /**
     * Finds a ringtone by its filename
     */
    fun getByFileName(fileName: String): AppRingtone {
        return getAllRingtones().find { it.fileName == fileName } ?: getDefaultRingtone()
    }
}
