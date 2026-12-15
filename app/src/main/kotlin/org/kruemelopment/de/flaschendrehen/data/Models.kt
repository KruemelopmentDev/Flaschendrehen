package org.kruemelopment.de.flaschendrehen.data

enum class GameMode {
    CLASSIC,
    NO_NAMES,
    ORDERED
}

enum class TaskType(val dbValue: String, val fileExtension: String) {
    TRUTH("Wahrheit", "fldw"),
    DARE("Pflicht", "fldp");

    companion object {
        fun fromDbValue(value: String?): TaskType =
            if (value == TRUTH.dbValue) TRUTH else DARE
    }
}

enum class ChallengeChoice {
    TRUTH,
    DARE,
    KONSUM
}

/**
 * Kompatibel zu den bisherigen SharedPreferences-Werten für "Aufgaben":
 * 0 = App + Eigene (BOTH)
 * 1 = Nur App-Aufgaben (APP_ONLY)
 * 2 = Nur eigene Aufgaben (CUSTOM_ONLY)
 */
enum class TaskSourceMode(val prefValue: Int) {
    BOTH(0),
    APP_ONLY(1),
    CUSTOM_ONLY(2);

    companion object {
        fun fromPrefValue(value: Int): TaskSourceMode =
            entries.firstOrNull { it.prefValue == value } ?: APP_ONLY
    }
}

data class CustomTask(
    val id: Long,
    val text: String,
    val type: TaskType
)

data class TaskResult(
    val choice: ChallengeChoice,
    val playerName: String?,
    val tasks: List<String>
)

data class TaskCounts(
    val builtInTruths: Int = 0,
    val builtInDares: Int = 0,
    val customTruths: Int = 0,
    val customDares: Int = 0
) {
    val canUseBoth: Boolean get() = customTruths >= 1 || customDares >= 1
    val canUseCustomOnly: Boolean get() = customTruths >= 1 && customDares >= 3
}
