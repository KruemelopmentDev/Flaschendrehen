package org.kruemelopment.de.flaschendrehen.data

import android.content.Context

/**
 * 100 % kompatibel zu den bisherigen SharedPreferences-Dateien "Einstellungen" und "Start".
 */
class PreferencesRepository(context: Context) {

    private val settingsPrefs =
        context.applicationContext.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
    private val startPrefs =
        context.applicationContext.getSharedPreferences(PREFS_START, Context.MODE_PRIVATE)

    var agbsAccepted: Boolean
        get() = startPrefs.getBoolean(KEY_AGBS, false)
        set(value) {
            startPrefs.edit().putBoolean(KEY_AGBS, value).apply()
        }

    var taskSourceMode: TaskSourceMode
        get() = TaskSourceMode.fromPrefValue(settingsPrefs.getInt(KEY_TASKS_MODE, TaskSourceMode.APP_ONLY.prefValue))
        set(value) {
            settingsPrefs.edit().putInt(KEY_TASKS_MODE, value.prefValue).apply()
        }

    var respinSamePlayer: Boolean
        get() = settingsPrefs.getBoolean(KEY_RESPIN, true)
        set(value) {
            settingsPrefs.edit().putBoolean(KEY_RESPIN, value).apply()
        }

    fun getSavedPlayerGroups(): List<List<String>> {
        val raw = settingsPrefs.getString(KEY_NAMES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(GROUP_DELIMITER)
            .map { groupStr ->
                groupStr.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun savePlayerGroup(players: List<String>) {
        val cleaned = players.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return

        val joined = cleaned.joinToString(", ")
        val existing = settingsPrefs.getString(KEY_NAMES, "").orEmpty()
        val existingGroups = if (existing.isBlank()) {
            mutableListOf()
        } else {
            existing.split(GROUP_DELIMITER).filter { it.isNotBlank() }.toMutableList()
        }

        val normalizedNew = cleaned.map { it.lowercase() }
        val alreadyExists = existingGroups.any { group ->
            group.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() } == normalizedNew
        }
        if (!alreadyExists) {
            existingGroups.add(0, joined)
            settingsPrefs.edit()
                .putString(KEY_NAMES, existingGroups.joinToString(GROUP_DELIMITER))
                .apply()
        }
    }

    fun clearSavedPlayerGroups() {
        settingsPrefs.edit().putString(KEY_NAMES, "").apply()
    }

    fun getPopupPosition(): Pair<Int, Int>? {
        val y = settingsPrefs.getInt(KEY_POPUP_Y, -1)
        val x = settingsPrefs.getInt(KEY_POPUP_X, -1)
        return if (y == -1 && x == -1) null else x to y
    }

    fun savePopupPosition(x: Int, y: Int) {
        settingsPrefs.edit()
            .putInt(KEY_POPUP_X, x)
            .putInt(KEY_POPUP_Y, y)
            .apply()
    }

    companion object {
        private const val PREFS_SETTINGS = "Einstellungen"
        private const val PREFS_START = "Start"
        private const val KEY_AGBS = "agbs"
        private const val KEY_TASKS_MODE = "Aufgaben"
        private const val KEY_RESPIN = "Nochmal"
        private const val KEY_NAMES = "Namen"
        private const val KEY_POPUP_Y = "position"
        private const val KEY_POPUP_X = "position2"
        private const val GROUP_DELIMITER = "§%20teiler02%§"
    }
}
