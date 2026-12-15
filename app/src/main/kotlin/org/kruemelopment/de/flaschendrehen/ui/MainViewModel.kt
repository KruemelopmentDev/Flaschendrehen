package org.kruemelopment.de.flaschendrehen.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kruemelopment.de.flaschendrehen.PopupServiceState
import org.kruemelopment.de.flaschendrehen.R
import org.kruemelopment.de.flaschendrehen.data.AddTaskResult
import org.kruemelopment.de.flaschendrehen.data.ChallengeChoice
import org.kruemelopment.de.flaschendrehen.data.CustomTask
import org.kruemelopment.de.flaschendrehen.data.GameMode
import org.kruemelopment.de.flaschendrehen.data.ImportResult
import org.kruemelopment.de.flaschendrehen.data.PreferencesRepository
import org.kruemelopment.de.flaschendrehen.data.TaskCounts
import org.kruemelopment.de.flaschendrehen.data.TaskRepository
import org.kruemelopment.de.flaschendrehen.data.TaskResult
import org.kruemelopment.de.flaschendrehen.data.TaskSourceMode
import org.kruemelopment.de.flaschendrehen.data.TaskType
import org.kruemelopment.de.flaschendrehen.domain.BottleSpinLogic

sealed interface AppDestination {
    data object Home : AppDestination
    data object Game : AppDestination
    data class CustomTasks(val type: TaskType) : AppDestination
    data object Settings : AppDestination
}

data class GameSessionState(
    val mode: GameMode = GameMode.CLASSIC,
    val players: List<String> = emptyList(),
    val bottleRotation: Float = 0f,
    val isSpinning: Boolean = false,
    val lastSelectedPlayerIndex: Int? = null,
    val nextOrderedPlayerIndex: Int = 0,
    val controlsVisible: Boolean = true,
    val pendingChoiceForPlayer: String? = null,
    val showChoiceDialog: Boolean = false,
    val activeTaskResult: TaskResult? = null
)

data class AppUiState(
    val destination: AppDestination = AppDestination.Home,
    val selectedHomeMode: GameMode = GameMode.CLASSIC,
    val showInfoDialog: Boolean = false,
    val playerInputForMode: GameMode? = null,
    val editingPlayersInGame: Boolean = false,
    val savedPlayerGroups: List<List<String>> = emptyList(),
    val taskCounts: TaskCounts = TaskCounts(),
    val taskSourceMode: TaskSourceMode = TaskSourceMode.APP_ONLY,
    val respinSamePlayer: Boolean = true,
    val customTasks: List<CustomTask> = emptyList(),
    val customTaskSearchQuery: String = "",
    val game: GameSessionState = GameSessionState(),
    val isMiniVersionRunning: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesRepository(application)
    private val taskRepository = TaskRepository(application)

    private val _uiState = MutableStateFlow(
        AppUiState(
            savedPlayerGroups = prefs.getSavedPlayerGroups(),
            taskSourceMode = prefs.taskSourceMode,
            respinSamePlayer = prefs.respinSamePlayer,
            isMiniVersionRunning = PopupServiceState.isRunning.value
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshCountsAndValidateSourceMode()
        viewModelScope.launch {
            PopupServiceState.isRunning.collect { running ->
                _uiState.update { it.copy(isMiniVersionRunning = running) }
            }
        }
    }

    private fun refreshCountsAndValidateSourceMode() {
        viewModelScope.launch {
            val counts = taskRepository.getCounts()
            val validatedMode = validateTaskSourceMode(prefs.taskSourceMode, counts)
            if (validatedMode != prefs.taskSourceMode) {
                prefs.taskSourceMode = validatedMode
            }
            _uiState.update {
                it.copy(
                    taskCounts = counts,
                    taskSourceMode = validatedMode
                )
            }
        }
    }

    private fun validateTaskSourceMode(current: TaskSourceMode, counts: TaskCounts): TaskSourceMode =
        when (current) {
            TaskSourceMode.CUSTOM_ONLY -> if (counts.canUseCustomOnly) current else TaskSourceMode.APP_ONLY
            TaskSourceMode.BOTH -> if (counts.canUseBoth) current else TaskSourceMode.APP_ONLY
            TaskSourceMode.APP_ONLY -> TaskSourceMode.APP_ONLY
        }

    fun selectHomeMode(mode: GameMode) {
        _uiState.update { it.copy(selectedHomeMode = mode) }
    }

    fun startSelectedMode(mode: GameMode = _uiState.value.selectedHomeMode) {
        when (mode) {
            GameMode.NO_NAMES -> startGame(GameMode.NO_NAMES, emptyList())
            GameMode.CLASSIC, GameMode.ORDERED -> {
                _uiState.update {
                    it.copy(
                        selectedHomeMode = mode,
                        savedPlayerGroups = prefs.getSavedPlayerGroups(),
                        playerInputForMode = mode,
                        editingPlayersInGame = false
                    )
                }
            }
        }
    }

    fun handleShortcutLaunch(mode: GameMode) {
        _uiState.update { it.copy(selectedHomeMode = mode) }
        startSelectedMode(mode)
    }

    fun dismissPlayerInputDialog() {
        _uiState.update {
            it.copy(
                playerInputForMode = null,
                editingPlayersInGame = false
            )
        }
    }

    fun confirmPlayers(players: List<String>) {
        val cleaned = players.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return
        prefs.savePlayerGroup(cleaned)

        val state = _uiState.value
        val mode = state.playerInputForMode ?: state.game.mode
        val isEditingExisting = state.editingPlayersInGame

        _uiState.update {
            it.copy(
                savedPlayerGroups = prefs.getSavedPlayerGroups(),
                playerInputForMode = null,
                editingPlayersInGame = false
            )
        }

        if (isEditingExisting) {
            _uiState.update {
                it.copy(
                    game = it.game.copy(
                        players = cleaned,
                        lastSelectedPlayerIndex = null,
                        nextOrderedPlayerIndex = 0,
                        isSpinning = false,
                        showChoiceDialog = false,
                        activeTaskResult = null
                    )
                )
            }
        } else {
            startGame(mode, cleaned)
        }
    }

    private fun startGame(mode: GameMode, players: List<String>) {
        _uiState.update {
            it.copy(
                destination = AppDestination.Game,
                game = GameSessionState(
                    mode = mode,
                    players = players,
                    bottleRotation = 0f,
                    isSpinning = false,
                    lastSelectedPlayerIndex = null,
                    nextOrderedPlayerIndex = 0,
                    controlsVisible = true
                )
            )
        }
    }

    fun openEditPlayersInGame() {
        val currentGame = _uiState.value.game
        if (currentGame.mode == GameMode.NO_NAMES) return
        _uiState.update {
            it.copy(
                savedPlayerGroups = prefs.getSavedPlayerGroups(),
                playerInputForMode = currentGame.mode,
                editingPlayersInGame = true
            )
        }
    }

    fun toggleGameControlsVisibility() {
        _uiState.update {
            it.copy(game = it.game.copy(controlsVisible = !it.game.controlsVisible))
        }
    }

    fun requestSpin(clockwise: Boolean = true, extraRotations: Int? = null): BottleSpinLogic.SpinPlan? {
        val state = _uiState.value
        val game = state.game
        if (game.isSpinning || game.showChoiceDialog || game.activeTaskResult != null) return null

        val plan = when (game.mode) {
            GameMode.NO_NAMES -> BottleSpinLogic.planFreeSpin(
                currentRotation = game.bottleRotation,
                clockwise = clockwise,
                extraRotations = extraRotations
            )
            GameMode.CLASSIC -> {
                if (game.players.isEmpty()) return null
                BottleSpinLogic.planClassicSpin(
                    currentRotation = game.bottleRotation,
                    playerCount = game.players.size,
                    lastPlayerIndex = game.lastSelectedPlayerIndex,
                    avoidSamePlayer = state.respinSamePlayer,
                    clockwise = clockwise,
                    extraRotations = extraRotations
                )
            }
            GameMode.ORDERED -> {
                if (game.players.isEmpty()) return null
                BottleSpinLogic.planOrderedSpin(
                    currentRotation = game.bottleRotation,
                    playerCount = game.players.size,
                    nextPlayerIndex = game.nextOrderedPlayerIndex,
                    clockwise = clockwise,
                    extraRotations = extraRotations ?: 3
                )
            }
        }

        _uiState.update {
            it.copy(game = it.game.copy(isSpinning = true))
        }
        return plan
    }

    fun onSpinAnimationFinished(plan: BottleSpinLogic.SpinPlan) {
        _uiState.update { state ->
            val game = state.game
            val selectedIndex = plan.selectedPlayerIndex
            val selectedPlayerName = if (selectedIndex != null && selectedIndex in game.players.indices) {
                game.players[selectedIndex]
            } else {
                null
            }
            val nextOrdered = if (game.mode == GameMode.ORDERED && game.players.isNotEmpty()) {
                (game.nextOrderedPlayerIndex + 1) % game.players.size
            } else {
                game.nextOrderedPlayerIndex
            }
            state.copy(
                game = game.copy(
                    bottleRotation = plan.targetRotation,
                    isSpinning = false,
                    lastSelectedPlayerIndex = selectedIndex,
                    nextOrderedPlayerIndex = nextOrdered,
                    pendingChoiceForPlayer = selectedPlayerName,
                    showChoiceDialog = true
                )
            )
        }
    }

    fun dismissChoiceDialog() {
        _uiState.update {
            it.copy(game = it.game.copy(showChoiceDialog = false))
        }
    }

    fun onChallengeSelected(choice: ChallengeChoice) {
        val state = _uiState.value
        val playerName = state.game.pendingChoiceForPlayer
        _uiState.update {
            it.copy(game = it.game.copy(showChoiceDialog = false))
        }
        viewModelScope.launch {
            val result = taskRepository.pickTask(
                choice = choice,
                sourceMode = state.taskSourceMode,
                playerName = playerName
            )
            _uiState.update {
                it.copy(game = it.game.copy(activeTaskResult = result))
            }
        }
    }

    fun dismissTaskResult() {
        _uiState.update {
            it.copy(game = it.game.copy(activeTaskResult = null))
        }
    }

    fun navigateHome() {
        _uiState.update {
            it.copy(
                destination = AppDestination.Home,
                customTaskSearchQuery = "",
                game = GameSessionState()
            )
        }
        refreshCountsAndValidateSourceMode()
    }

    fun openCustomTasks(type: TaskType) {
        _uiState.update {
            it.copy(
                destination = AppDestination.CustomTasks(type),
                customTaskSearchQuery = ""
            )
        }
        loadCustomTasks(type)
    }

    private fun loadCustomTasks(type: TaskType) {
        viewModelScope.launch {
            val list = taskRepository.getCustomTasks(type)
            _uiState.update { it.copy(customTasks = list) }
            refreshCountsAndValidateSourceMode()
        }
    }

    fun updateCustomTaskSearch(query: String) {
        _uiState.update { it.copy(customTaskSearchQuery = query) }
    }

    fun addCustomTask(type: TaskType, text: String) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            when (taskRepository.addCustomTask(text, type)) {
                is AddTaskResult.Success -> loadCustomTasks(type)
                AddTaskResult.Duplicate -> {
                    val msg = if (type == TaskType.TRUTH) {
                        app.getString(R.string.question_already_exisits)
                    } else {
                        app.getString(R.string.dare_already_noted)
                    }
                    _messages.tryEmit(msg)
                }
                AddTaskResult.Empty -> Unit
                AddTaskResult.Error -> _messages.tryEmit("Speichern fehlgeschlagen.")
            }
        }
    }

    fun updateCustomTask(task: CustomTask, newText: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            when (taskRepository.updateCustomTask(task.id, newText, task.type)) {
                is AddTaskResult.Success -> {
                    loadCustomTasks(task.type)
                    onDone()
                }
                AddTaskResult.Duplicate -> {
                    val msg = if (task.type == TaskType.TRUTH) {
                        app.getString(R.string.question_already_exisits)
                    } else {
                        app.getString(R.string.dare_already_noted)
                    }
                    _messages.tryEmit(msg)
                }
                AddTaskResult.Empty -> Unit
                AddTaskResult.Error -> _messages.tryEmit("Aktualisieren fehlgeschlagen.")
            }
        }
    }

    fun deleteCustomTask(task: CustomTask) {
        viewModelScope.launch {
            taskRepository.deleteCustomTask(task.id)
            loadCustomTasks(task.type)
        }
    }

    fun importFile(uri: Uri, expectedType: TaskType?) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            when (val result = taskRepository.importFromUri(uri, expectedType)) {
                is ImportResult.Success -> {
                    val dest = _uiState.value.destination
                    if (dest is AppDestination.CustomTasks && dest.type == result.type) {
                        loadCustomTasks(dest.type)
                    } else {
                        refreshCountsAndValidateSourceMode()
                    }
                    _messages.tryEmit("${app.getString(R.string.import_finished)} (${result.count} neu)")
                }
                ImportResult.InvalidFile -> _messages.tryEmit(app.getString(R.string.no_truth_dare_file))
                ImportResult.Failed -> _messages.tryEmit(app.getString(R.string.import_failed))
            }
        }
    }

    fun exportFile(uri: Uri, type: TaskType) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val ok = taskRepository.exportToUri(uri, type)
            _messages.tryEmit(
                app.getString(if (ok) R.string.tasks_saved else R.string.export_failed)
            )
        }
    }

    fun canExport(type: TaskType): Boolean {
        val counts = _uiState.value.taskCounts
        return if (type == TaskType.TRUTH) counts.customTruths > 0 else counts.customDares > 0
    }

    fun openSettings() {
        refreshCountsAndValidateSourceMode()
        _uiState.update { it.copy(destination = AppDestination.Settings) }
    }

    fun setTaskSourceMode(mode: TaskSourceMode) {
        val counts = _uiState.value.taskCounts
        when (mode) {
            TaskSourceMode.BOTH -> if (!counts.canUseBoth) {
                _messages.tryEmit("Erstelle zuerst mindestens 1 eigene Wahrheit oder Pflicht.")
                return
            }
            TaskSourceMode.CUSTOM_ONLY -> if (!counts.canUseCustomOnly) {
                _messages.tryEmit("Erstelle zuerst mindestens 1 eigene Wahrheit und 3 eigene Pflichten.")
                return
            }
            TaskSourceMode.APP_ONLY -> Unit
        }
        prefs.taskSourceMode = mode
        _uiState.update { it.copy(taskSourceMode = mode) }
    }

    fun setRespinSamePlayer(enabled: Boolean) {
        prefs.respinSamePlayer = enabled
        _uiState.update { it.copy(respinSamePlayer = enabled) }
    }

    fun deleteAllCustomTasks(type: TaskType) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            taskRepository.deleteAllCustomTasks(type)
            refreshCountsAndValidateSourceMode()
            _messages.tryEmit(
                app.getString(if (type == TaskType.TRUTH) R.string.all_truth_deleted else R.string.all_dares_deleted)
            )
        }
    }

    fun clearSavedPlayerGroups() {
        val app = getApplication<Application>()
        prefs.clearSavedPlayerGroups()
        _uiState.update { it.copy(savedPlayerGroups = emptyList()) }
        _messages.tryEmit(app.getString(R.string.name_proposals_deleted))
    }

    fun openInfoDialog() {
        refreshCountsAndValidateSourceMode()
        _uiState.update { it.copy(showInfoDialog = true) }
    }

    fun dismissInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = false) }
    }
}
