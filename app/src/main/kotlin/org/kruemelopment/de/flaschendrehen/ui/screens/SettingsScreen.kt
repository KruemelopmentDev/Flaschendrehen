package org.kruemelopment.de.flaschendrehen.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.kruemelopment.de.flaschendrehen.R
import org.kruemelopment.de.flaschendrehen.data.TaskCounts
import org.kruemelopment.de.flaschendrehen.data.TaskSourceMode
import org.kruemelopment.de.flaschendrehen.data.TaskType

private enum class ConfirmDeleteAction {
    TRUTHS,
    DARES,
    NAMES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    taskSourceMode: TaskSourceMode,
    taskCounts: TaskCounts,
    respinSamePlayer: Boolean,
    onSelectTaskSourceMode: (TaskSourceMode) -> Unit,
    onToggleRespinSamePlayer: (Boolean) -> Unit,
    onDeleteTruths: () -> Unit,
    onDeleteDares: () -> Unit,
    onDeleteSavedNames: () -> Unit,
    onBack: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<ConfirmDeleteAction?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Zurück"
                            )
                        }
                        Text(
                            text = "Einstellungen",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Aufgabenquelle
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Aufgabenquelle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))

                    SourceOptionRow(
                        title = "Nur App-Aufgaben",
                        subtitle = "${taskCounts.builtInTruths} Wahrheiten & ${taskCounts.builtInDares} Pflichten",
                        selected = taskSourceMode == TaskSourceMode.APP_ONLY,
                        enabled = true,
                        onClick = { onSelectTaskSourceMode(TaskSourceMode.APP_ONLY) }
                    )

                    SourceOptionRow(
                        title = "App- & eigene Aufgaben gemischt",
                        subtitle = if (taskCounts.canUseBoth) {
                            "Mischt alle App-Aufgaben mit deinen eigenen (${taskCounts.customTruths} W / ${taskCounts.customDares} P)"
                        } else {
                            "Erstelle mindestens 1 eigene Aufgabe, um diese Option zu nutzen"
                        },
                        selected = taskSourceMode == TaskSourceMode.BOTH,
                        enabled = taskCounts.canUseBoth,
                        onClick = { onSelectTaskSourceMode(TaskSourceMode.BOTH) }
                    )

                    SourceOptionRow(
                        title = "Nur eigene Aufgaben",
                        subtitle = if (taskCounts.canUseCustomOnly) {
                            "${taskCounts.customTruths} Wahrheiten & ${taskCounts.customDares} Pflichten"
                        } else {
                            "Benötigt mind. 1 eigene Wahrheit und 3 eigene Pflichten (für Konsum)"
                        },
                        selected = taskSourceMode == TaskSourceMode.CUSTOM_ONLY,
                        enabled = taskCounts.canUseCustomOnly,
                        onClick = { onSelectTaskSourceMode(TaskSourceMode.CUSTOM_ONLY) }
                    )
                }
            }

            // Spielverhalten
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleRespinSamePlayer(!respinSamePlayer) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nicht zweimal dieselbe Person",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Im klassischen Spiel wird dieselbe Person nicht direkt hintereinander getroffen (ab 2 Spielern).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = respinSamePlayer,
                        onCheckedChange = onToggleRespinSamePlayer
                    )
                }
            }

            // Daten löschen
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Daten verwalten",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider()
                    DeleteActionButton(
                        label = "Eigene Wahrheiten löschen (${taskCounts.customTruths})",
                        onClick = { pendingDelete = ConfirmDeleteAction.TRUTHS }
                    )
                    DeleteActionButton(
                        label = "Eigene Pflichten löschen (${taskCounts.customDares})",
                        onClick = { pendingDelete = ConfirmDeleteAction.DARES }
                    )
                    DeleteActionButton(
                        label = stringResource(R.string.delete_name_proposes),
                        onClick = { pendingDelete = ConfirmDeleteAction.NAMES }
                    )
                }
            }
        }
    }

    val deleteAction = pendingDelete
    if (deleteAction != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val (title, text) = when (deleteAction) {
            ConfirmDeleteAction.TRUTHS ->
                stringResource(R.string.delete_truth) to stringResource(R.string.delete_truth_text)
            ConfirmDeleteAction.DARES ->
                stringResource(R.string.delete_dares) to stringResource(R.string.delete_dares_text)
            ConfirmDeleteAction.NAMES ->
                stringResource(R.string.delete_name_proposes) to stringResource(R.string.delete_name_proposes_text)
        }
        ModalBottomSheet(
            onDismissRequest = { pendingDelete = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 22.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Abbrechen")
                    }
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Button(
                        onClick = {
                            when (deleteAction) {
                                ConfirmDeleteAction.TRUTHS -> onDeleteTruths()
                                ConfirmDeleteAction.DARES -> onDeleteDares()
                                ConfirmDeleteAction.NAMES -> onDeleteSavedNames()
                            }
                            pendingDelete = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Löschen")
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.6f)
            )
        }
    }
}

@Composable
private fun DeleteActionButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.error
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null
        )
        Spacer(Modifier.padding(horizontal = 4.dp))
        Text(label)
    }
}
