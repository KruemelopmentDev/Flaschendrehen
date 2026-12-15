package org.kruemelopment.de.flaschendrehen.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.kruemelopment.de.flaschendrehen.R

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerInputBottomSheet(
    initialPlayers: List<String>,
    savedGroups: List<List<String>>,
    title: String = "Spieler festlegen",
    confirmLabel: String = "Spielen",
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val players = remember {
        mutableStateListOf<String>().apply { addAll(initialPlayers) }
    }
    var currentInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun commitInput(raw: String) {
        val parts = raw.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        parts.forEach { name ->
            if (players.none { it.equals(name, ignoreCase = true) }) {
                players.add(name)
            }
        }
        currentInput = ""
        errorMessage = null
    }

    val filteredGroups = remember(savedGroups, currentInput) {
        val query = currentInput.trim().lowercase()
        if (query.isEmpty()) {
            savedGroups.take(5)
        } else {
            savedGroups.filter { group ->
                group.joinToString(", ").lowercase().contains(query)
            }.take(5)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tippe Namen ein und bestätige mit Enter oder Komma.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = currentInput,
                onValueChange = { value ->
                    if (value.contains(",") || value.contains("\n")) {
                        commitInput(value)
                    } else {
                        currentInput = value
                        errorMessage = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Spielername") },
                placeholder = { Text("z. B. Anna, Max, Lisa") },
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (currentInput.isNotBlank()) {
                            commitInput(currentInput)
                        }
                    }
                ),
                trailingIcon = {
                    if (currentInput.isNotBlank()) {
                        IconButton(onClick = { commitInput(currentInput) }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Hinzufügen"
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp)
            )

            if (players.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    players.forEach { player ->
                        InputChip(
                            selected = true,
                            onClick = { players.remove(player) },
                            label = { Text(player) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Entfernen",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            if (filteredGroups.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Gespeicherte Runden",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filteredGroups.forEach { group ->
                        SuggestionChip(
                            onClick = {
                                players.clear()
                                players.addAll(group)
                                currentInput = ""
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = group.joinToString(", "),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            val emptyErrorText = stringResource(R.string.insert_names_error_msg)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
                Spacer(Modifier.size(8.dp))
                Button(
                    onClick = {
                        if (currentInput.isNotBlank()) {
                            commitInput(currentInput)
                        }
                        if (players.isEmpty()) {
                            errorMessage = emptyErrorText
                        } else {
                            onConfirm(players.toList())
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("$confirmLabel (${players.size})")
                }
            }
        }
    }
}
