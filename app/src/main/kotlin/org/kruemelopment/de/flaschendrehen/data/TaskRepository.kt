package org.kruemelopment.de.flaschendrehen.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kruemelopment.de.flaschendrehen.R
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.random.Random

class TaskRepository(
    private val context: Context,
    private val dbHelper: TaskDatabaseHelper = TaskDatabaseHelper(context)
) {

    val builtInTruths: List<String> by lazy {
        context.resources.getStringArray(R.array.wahrheiten).map { it.trim() }.filter { it.isNotEmpty() }
    }

    val builtInDares: List<String> by lazy {
        context.resources.getStringArray(R.array.pflichten).map { it.trim() }.filter { it.isNotEmpty() }
    }

    suspend fun getCounts(): TaskCounts = withContext(Dispatchers.IO) {
        TaskCounts(
            builtInTruths = builtInTruths.size,
            builtInDares = builtInDares.size,
            customTruths = dbHelper.countByType(TaskType.TRUTH),
            customDares = dbHelper.countByType(TaskType.DARE)
        )
    }

    suspend fun getCustomTasks(type: TaskType): List<CustomTask> = withContext(Dispatchers.IO) {
        dbHelper.getTasks(type)
    }

    suspend fun addCustomTask(text: String, type: TaskType): AddTaskResult = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext AddTaskResult.Empty
        val existing = dbHelper.getTasks(type)
        if (existing.any { it.text.equals(trimmed, ignoreCase = true) }) {
            return@withContext AddTaskResult.Duplicate
        }
        val id = dbHelper.insertTask(trimmed, type)
        if (id != -1L) AddTaskResult.Success(CustomTask(id, trimmed, type)) else AddTaskResult.Error
    }

    suspend fun updateCustomTask(id: Long, newText: String, type: TaskType): AddTaskResult =
        withContext(Dispatchers.IO) {
            val trimmed = newText.trim()
            if (trimmed.isEmpty()) return@withContext AddTaskResult.Empty
            val existing = dbHelper.getTasks(type)
            if (existing.any { it.id != id && it.text.equals(trimmed, ignoreCase = true) }) {
                return@withContext AddTaskResult.Duplicate
            }
            val updated = dbHelper.updateTask(id, trimmed, type)
            if (updated) AddTaskResult.Success(CustomTask(id, trimmed, type)) else AddTaskResult.Error
        }

    suspend fun deleteCustomTask(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.deleteTask(id)
    }

    suspend fun deleteAllCustomTasks(type: TaskType) = withContext(Dispatchers.IO) {
        dbHelper.deleteAllByType(type)
    }

    suspend fun pickTask(
        choice: ChallengeChoice,
        sourceMode: TaskSourceMode,
        playerName: String?,
        random: Random = Random.Default
    ): TaskResult = withContext(Dispatchers.IO) {
        val customTruths = dbHelper.getTasks(TaskType.TRUTH).map { it.text }
        val customDares = dbHelper.getTasks(TaskType.DARE).map { it.text }

        val selected = selectTasksPure(
            choice = choice,
            sourceMode = sourceMode,
            builtInTruths = builtInTruths,
            builtInDares = builtInDares,
            customTruths = customTruths,
            customDares = customDares,
            random = random
        )
        TaskResult(choice = choice, playerName = playerName, tasks = selected)
    }

    suspend fun importFromUri(uri: Uri, expectedType: TaskType?): ImportResult = withContext(Dispatchers.IO) {
        val fileName = getFileName(uri).orEmpty().lowercase()
        val resolvedType = when {
            fileName.endsWith(".fldw") || fileName.contains("fldw") -> TaskType.TRUTH
            fileName.endsWith(".fldp") || fileName.contains("fldp") -> TaskType.DARE
            else -> null
        }

        if (resolvedType == null || (expectedType != null && resolvedType != expectedType)) {
            return@withContext ImportResult.InvalidFile
        }

        return@withContext try {
            val lines = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).readLines()
            } ?: return@withContext ImportResult.Failed

            val parsed = parseImportLines(lines)
            val existing = dbHelper.getTasks(resolvedType).map { it.text.lowercase() }.toMutableSet()
            var importedCount = 0
            for (task in parsed) {
                if (existing.add(task.lowercase())) {
                    if (dbHelper.insertTask(task, resolvedType) != -1L) {
                        importedCount++
                    }
                }
            }
            ImportResult.Success(resolvedType, importedCount)
        } catch (_: Exception) {
            ImportResult.Failed
        }
    }

    suspend fun exportToUri(uri: Uri, type: TaskType): Boolean = withContext(Dispatchers.IO) {
        val tasks = dbHelper.getTasks(type)
        if (tasks.isEmpty()) return@withContext false
        val content = tasks.joinToString("\n") { it.text }
        try {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(content.toByteArray(Charsets.UTF_8))
                os.flush()
            } ?: return@withContext false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getFileName(uri: Uri): String? {
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && cursor.moveToFirst()) {
                        return cursor.getString(nameIndex)
                    }
                }
            } catch (_: Exception) {
            }
        }
        val path = uri.path ?: return null
        val cut = path.lastIndexOf('/')
        return if (cut != -1) path.substring(cut + 1) else path
    }

    companion object {
        fun parseImportLines(lines: List<String>): List<String> =
            lines.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

        /**
         * Reine, testbare Auswahl-Funktion ohne Endlosschleifen und ohne Trennzeichen-Hacks.
         */
        fun selectTasksPure(
            choice: ChallengeChoice,
            sourceMode: TaskSourceMode,
            builtInTruths: List<String>,
            builtInDares: List<String>,
            customTruths: List<String>,
            customDares: List<String>,
            random: Random = Random.Default
        ): List<String> {
            val effectiveMode = when (sourceMode) {
                TaskSourceMode.CUSTOM_ONLY -> {
                    val hasEnough = customTruths.isNotEmpty() && customDares.size >= 3
                    if (hasEnough) TaskSourceMode.CUSTOM_ONLY else TaskSourceMode.APP_ONLY
                }
                TaskSourceMode.BOTH -> {
                    if (customTruths.isNotEmpty() || customDares.isNotEmpty()) TaskSourceMode.BOTH else TaskSourceMode.APP_ONLY
                }
                TaskSourceMode.APP_ONLY -> TaskSourceMode.APP_ONLY
            }

            fun buildPool(builtIn: List<String>, custom: List<String>): List<String> = when (effectiveMode) {
                TaskSourceMode.APP_ONLY -> builtIn
                TaskSourceMode.CUSTOM_ONLY -> custom.ifEmpty { builtIn }
                TaskSourceMode.BOTH -> (builtIn + custom).distinct()
            }

            return when (choice) {
                ChallengeChoice.TRUTH -> {
                    val pool = buildPool(builtInTruths, customTruths)
                    if (pool.isEmpty()) emptyList() else listOf(pool[random.nextInt(pool.size)])
                }
                ChallengeChoice.DARE -> {
                    val pool = buildPool(builtInDares, customDares)
                    if (pool.isEmpty()) emptyList() else listOf(pool[random.nextInt(pool.size)])
                }
                ChallengeChoice.KONSUM -> {
                    val pool = buildPool(builtInDares, customDares).distinct()
                    pool.shuffled(random).take(3)
                }
            }
        }
    }
}

sealed class AddTaskResult {
    data class Success(val task: CustomTask) : AddTaskResult()
    data object Duplicate : AddTaskResult()
    data object Empty : AddTaskResult()
    data object Error : AddTaskResult()
}

sealed class ImportResult {
    data class Success(val type: TaskType, val count: Int) : ImportResult()
    data object InvalidFile : ImportResult()
    data object Failed : ImportResult()
}
