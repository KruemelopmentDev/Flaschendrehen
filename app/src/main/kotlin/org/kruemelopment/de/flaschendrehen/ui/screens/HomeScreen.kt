package org.kruemelopment.de.flaschendrehen.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.kruemelopment.de.flaschendrehen.R
import org.kruemelopment.de.flaschendrehen.data.GameMode
import org.kruemelopment.de.flaschendrehen.data.TaskCounts
import org.kruemelopment.de.flaschendrehen.data.TaskType
import org.kruemelopment.de.flaschendrehen.ui.components.ModeCardIllustration
import org.kruemelopment.de.flaschendrehen.ui.components.OakWoodTableBackground
import org.kruemelopment.de.flaschendrehen.ui.theme.DareColor
import org.kruemelopment.de.flaschendrehen.ui.theme.TruthColor
import kotlin.math.absoluteValue

private data class ModeInfo(
    val mode: GameMode,
    val titleRes: Int,
    val badge: String,
    val description: String
)

private val GameModesList = listOf(
    ModeInfo(
        mode = GameMode.CLASSIC,
        titleRes = R.string.classic_game,
        badge = "BELIEBT",
        description = "Drehe die Flasche zufällig auf einen Spieler im Kreis."
    ),
    ModeInfo(
        mode = GameMode.NO_NAMES,
        titleRes = R.string.noname_game,
        badge = "SCHNELLSTART",
        description = "Einfach drauf los drehen — ganz ohne Namen einzugeben."
    ),
    ModeInfo(
        mode = GameMode.ORDERED,
        titleRes = R.string.ordered_game,
        badge = "FAIR",
        description = "Jeder Spieler kommt reihum und garantiert gleich oft dran."
    )
)

@Composable
fun HomeScreen(
    selectedMode: GameMode,
    taskCounts: TaskCounts,
    isMiniVersionRunning: Boolean,
    onSelectMode: (GameMode) -> Unit,
    onStartGame: () -> Unit,
    onToggleMiniVersion: () -> Unit,
    onOpenCustomTasks: (TaskType) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val initialPage = GameModesList.indexOfFirst { it.mode == selectedMode }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { GameModesList.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        onSelectMode(GameModesList[pagerState.currentPage].mode)
    }

    LaunchedEffect(selectedMode) {
        val targetIndex = GameModesList.indexOfFirst { it.mode == selectedMode }
        if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dunkelbrauner, stark abgedunkelter Eichenholz-Tisch für nahtlosen Lounge-Look
        OakWoodTableBackground(dimAlpha = 0.68f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ModeCarousel(
                            pagerState = pagerState,
                            compact = true,
                            onPrev = {
                                scope.launch {
                                    val prev = (pagerState.currentPage - 1 + GameModesList.size) % GameModesList.size
                                    pagerState.animateScrollToPage(prev)
                                }
                            },
                            onNext = {
                                scope.launch {
                                    val next = (pagerState.currentPage + 1) % GameModesList.size
                                    pagerState.animateScrollToPage(next)
                                }
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HomeHeader(
                            compact = true,
                            onOpenInfo = onOpenInfo,
                            onOpenSettings = onOpenSettings
                        )
                        PrimaryActions(
                            isMiniVersionRunning = isMiniVersionRunning,
                            onStartGame = onStartGame,
                            onToggleMiniVersion = onToggleMiniVersion
                        )
                        BottomToolbar(
                            taskCounts = taskCounts,
                            compact = true,
                            modifier = Modifier.fillMaxWidth(0.88f),
                            onOpenCustomTasks = onOpenCustomTasks
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HomeHeader(
                        compact = false,
                        onOpenInfo = onOpenInfo,
                        onOpenSettings = onOpenSettings
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ModeCarousel(
                            pagerState = pagerState,
                            compact = false,
                            onPrev = {
                                scope.launch {
                                    val prev = (pagerState.currentPage - 1 + GameModesList.size) % GameModesList.size
                                    pagerState.animateScrollToPage(prev)
                                }
                            },
                            onNext = {
                                scope.launch {
                                    val next = (pagerState.currentPage + 1) % GameModesList.size
                                    pagerState.animateScrollToPage(next)
                                }
                            }
                        )

                        Spacer(Modifier.height(20.dp))

                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            PrimaryActions(
                                isMiniVersionRunning = isMiniVersionRunning,
                                onStartGame = onStartGame,
                                onToggleMiniVersion = onToggleMiniVersion
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BottomToolbar(
                            taskCounts = taskCounts,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(0.88f),
                            onOpenCustomTasks = onOpenCustomTasks
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    compact: Boolean,
    onOpenInfo: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = onOpenInfo,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Info"
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Wahrheit, Pflicht oder Konsum",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FilledTonalIconButton(
            onClick = onOpenSettings,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Optionen"
            )
        }
    }
}

@Composable
private fun ModeCarousel(
    pagerState: PagerState,
    compact: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = if (compact) 28.dp else 40.dp),
            pageSpacing = 12.dp
        ) { page ->
            val item = GameModesList[page]
            val pageOffset = (
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            ).absoluteValue.coerceIn(0f, 1f)

            val scale = 1f - (0.09f * pageOffset)
            val cardAlpha = 1f - (0.35f * pageOffset)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = cardAlpha
                    },
                shape = RoundedCornerShape(28.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (pageOffset < 0.25f) 1.5.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                    )
                ),
                shadowElevation = if (pageOffset < 0.25f) 10.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF3A2416),
                                    Color(0xFF24150C)
                                )
                            )
                        )
                        .padding(
                            horizontal = if (compact) 16.dp else 22.dp,
                            vertical = if (compact) 14.dp else 22.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = item.badge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.height(if (compact) 8.dp else 14.dp))

                    ModeCardIllustration(
                        mode = item.mode,
                        size = if (compact) 96.dp else 132.dp
                    )

                    Spacer(Modifier.height(if (compact) 8.dp else 14.dp))

                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        minLines = 2
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Vorheriger Modus",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(GameModesList.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (selected) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            )
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Nächster Modus",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PrimaryActions(
    isMiniVersionRunning: Boolean,
    onStartGame: () -> Unit,
    onToggleMiniVersion: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onStartGame,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Spiel starten",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        FilledTonalButton(
            onClick = onToggleMiniVersion,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(46.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureInPictureAlt,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (isMiniVersionRunning) R.string.stop_mini_version else R.string.start_mini_version
                ),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun BottomToolbar(
    taskCounts: TaskCounts,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onOpenCustomTasks: (TaskType) -> Unit
) {
    val barShape = RoundedCornerShape(16.dp)
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier,
        shape = barShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF332014),
                            Color(0xFF24150C)
                        )
                    )
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedTaskItem(
                icon = Icons.Rounded.Psychology,
                title = "Wahrheit",
                subtitle = if (taskCounts.customTruths > 0) "${taskCounts.customTruths} eigene" else "Eigene erstellen",
                iconTint = TruthColor,
                compact = compact,
                modifier = Modifier.weight(1f),
                onClick = { onOpenCustomTasks(TaskType.TRUTH) }
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(borderColor)
            )

            SegmentedTaskItem(
                icon = Icons.Rounded.Whatshot,
                title = "Pflicht",
                subtitle = if (taskCounts.customDares > 0) "${taskCounts.customDares} eigene" else "Eigene erstellen",
                iconTint = DareColor,
                compact = compact,
                modifier = Modifier.weight(1f),
                onClick = { onOpenCustomTasks(TaskType.DARE) }
            )
        }
    }
}

@Composable
private fun SegmentedTaskItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 9.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(if (compact) 19.dp else 21.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
