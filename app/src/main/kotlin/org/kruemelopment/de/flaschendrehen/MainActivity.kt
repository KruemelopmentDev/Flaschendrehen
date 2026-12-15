package org.kruemelopment.de.flaschendrehen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.kruemelopment.de.flaschendrehen.data.GameMode
import org.kruemelopment.de.flaschendrehen.data.TaskType
import org.kruemelopment.de.flaschendrehen.ui.AppDestination
import org.kruemelopment.de.flaschendrehen.ui.MainViewModel
import org.kruemelopment.de.flaschendrehen.ui.components.ChoiceBottomSheet
import org.kruemelopment.de.flaschendrehen.ui.components.InfoBottomSheet
import org.kruemelopment.de.flaschendrehen.ui.components.PlayerInputBottomSheet
import org.kruemelopment.de.flaschendrehen.ui.components.TaskResultBottomSheet
import org.kruemelopment.de.flaschendrehen.ui.screens.CustomTasksScreen
import org.kruemelopment.de.flaschendrehen.ui.screens.GameScreen
import org.kruemelopment.de.flaschendrehen.ui.screens.HomeScreen
import org.kruemelopment.de.flaschendrehen.ui.screens.SettingsScreen
import org.kruemelopment.de.flaschendrehen.ui.theme.FlaschendrehenTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.core.net.toUri

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var pendingImportType: TaskType? = null
    private var pendingExportType: TaskType = TaskType.TRUTH

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(this)) {
                startMiniVersionService()
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            startMiniVersionInternal()
        }

    private val importDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                viewModel.importFile(uri, pendingImportType)
            }
            pendingImportType = null
        }

    private val exportDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
            if (uri != null) {
                viewModel.exportFile(uri, pendingExportType)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            FlaschendrehenTheme {
                FlaschendrehenRoot(
                    viewModel = viewModel,
                    onToggleMiniVersion = { toggleMiniVersion() },
                    onRequestImport = { type -> launchImport(type) },
                    onRequestExport = { type -> launchExport(type) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val shortcutModeName = intent.getStringExtra(EXTRA_SHORTCUT_MODE)
        if (shortcutModeName != null) {
            runCatching { GameMode.valueOf(shortcutModeName) }
                .onSuccess { mode -> viewModel.handleShortcutLaunch(mode) }
            return
        }

        if (intent.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            viewModel.importFile(uri, expectedType = null)
        }
    }

    private fun toggleMiniVersion() {
        if (PopupServiceState.isRunning.value) {
            stopService(Intent(this, Popup::class.java))
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                "package:$packageName".toUri()
            )
            overlayPermissionLauncher.launch(permIntent)
            return
        }

        startMiniVersionService()
    }

    private fun startMiniVersionService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startMiniVersionInternal()
    }

    private fun startMiniVersionInternal() {
        val serviceIntent = Intent(this, Popup::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        finishAndRemoveTask()
    }

    private fun launchImport(type: TaskType) {
        pendingImportType = type
        importDocumentLauncher.launch(arrayOf("*/*"))
    }

    private fun launchExport(type: TaskType) {
        if (!viewModel.canExport(type)) {
            val msg = getString(
                if (type == TaskType.TRUTH) R.string.no_questions_created else R.string.no_dares_created
            )
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            return
        }
        pendingExportType = type
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.GERMANY).format(Date())
        val prefix = if (type == TaskType.TRUTH) "Wahrheiten" else "Pflichten"
        val fileName = "${prefix}_$timestamp.${type.fileExtension}"
        exportDocumentLauncher.launch(fileName)
    }

    companion object {
        const val EXTRA_SHORTCUT_MODE = "extra_shortcut_mode"
    }
}

@Composable
private fun FlaschendrehenRoot(
    viewModel: MainViewModel,
    onToggleMiniVersion: () -> Unit,
    onRequestImport: (TaskType) -> Unit,
    onRequestExport: (TaskType) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = state.destination != AppDestination.Home) {
        viewModel.navigateHome()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val dest = state.destination) {
            AppDestination.Home -> {
                HomeScreen(
                    selectedMode = state.selectedHomeMode,
                    taskCounts = state.taskCounts,
                    isMiniVersionRunning = state.isMiniVersionRunning,
                    onSelectMode = viewModel::selectHomeMode,
                    onStartGame = { viewModel.startSelectedMode() },
                    onToggleMiniVersion = onToggleMiniVersion,
                    onOpenCustomTasks = viewModel::openCustomTasks,
                    onOpenSettings = viewModel::openSettings,
                    onOpenInfo = viewModel::openInfoDialog
                )
            }

            AppDestination.Game -> {
                GameScreen(
                    game = state.game,
                    onRequestSpin = viewModel::requestSpin,
                    onSpinFinished = viewModel::onSpinAnimationFinished,
                    onEditPlayers = viewModel::openEditPlayersInGame,
                    onToggleControls = viewModel::toggleGameControlsVisibility,
                    onBack = viewModel::navigateHome
                )
            }

            is AppDestination.CustomTasks -> {
                CustomTasksScreen(
                    type = dest.type,
                    tasks = state.customTasks,
                    searchQuery = state.customTaskSearchQuery,
                    onSearchChange = viewModel::updateCustomTaskSearch,
                    onAddTask = { text -> viewModel.addCustomTask(dest.type, text) },
                    onUpdateTask = viewModel::updateCustomTask,
                    onDeleteTask = viewModel::deleteCustomTask,
                    onImportClick = { onRequestImport(dest.type) },
                    onExportClick = { onRequestExport(dest.type) },
                    onBack = viewModel::navigateHome
                )
            }

            AppDestination.Settings -> {
                SettingsScreen(
                    taskSourceMode = state.taskSourceMode,
                    taskCounts = state.taskCounts,
                    respinSamePlayer = state.respinSamePlayer,
                    onSelectTaskSourceMode = viewModel::setTaskSourceMode,
                    onToggleRespinSamePlayer = viewModel::setRespinSamePlayer,
                    onDeleteTruths = { viewModel.deleteAllCustomTasks(TaskType.TRUTH) },
                    onDeleteDares = { viewModel.deleteAllCustomTasks(TaskType.DARE) },
                    onDeleteSavedNames = viewModel::clearSavedPlayerGroups,
                    onBack = viewModel::navigateHome
                )
            }
        }

        // BottomSheets
        if (state.showInfoDialog) {
            InfoBottomSheet(
                counts = state.taskCounts,
                onDismiss = viewModel::dismissInfoDialog
            )
        }

        if (state.playerInputForMode != null) {
            PlayerInputBottomSheet(
                initialPlayers = if (state.editingPlayersInGame) state.game.players else emptyList(),
                savedGroups = state.savedPlayerGroups,
                title = if (state.editingPlayersInGame) "Spieler bearbeiten" else "Spieler festlegen",
                confirmLabel = if (state.editingPlayersInGame) "Übernehmen" else "Spielen",
                onDismiss = viewModel::dismissPlayerInputDialog,
                onConfirm = viewModel::confirmPlayers
            )
        }

        if (state.game.showChoiceDialog) {
            ChoiceBottomSheet(
                playerName = state.game.pendingChoiceForPlayer,
                onSelect = viewModel::onChallengeSelected,
                onDismiss = viewModel::dismissChoiceDialog
            )
        }

        state.game.activeTaskResult?.let { result ->
            TaskResultBottomSheet(
                result = result,
                onDismiss = viewModel::dismissTaskResult
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 12.dp)
        )
    }
}
