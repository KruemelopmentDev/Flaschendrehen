package org.kruemelopment.de.flaschendrehen.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
                        HomeHeader(compact = true)
                        PrimaryActions(
                            isMiniVersionRunning = isMiniVersionRunning,
                            onStartGame = onStartGame,
                            onToggleMiniVersion = onToggleMiniVersion
                        )
                        BottomToolbar(
                            taskCounts = taskCounts,
                            onOpenCustomTasks = onOpenCustomTasks,
                            onOpenSettings = onOpenSettings,
                            onOpenInfo = onOpenInfo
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
                    HomeHeader(compact = false)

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

                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        BottomToolbar(
                            taskCounts = taskCounts,
                            onOpenCustomTasks = onOpenCustomTasks,
                            onOpenSettings = onOpenSettings,
                            onOpenInfo = onOpenInfo
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(compact: Boolean) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        if (!compact) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Wahrheit, Pflicht oder Konsum",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    onOpenCustomTasks: (TaskType) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            )
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF0311F14),
                            Color(0xF520130B)
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionItem(
                icon = Icons.Rounded.Psychology,
                label = "Wahrheit",
                accentColor = TruthColor,
                badgeCount = taskCounts.customTruths,
                modifier = Modifier.weight(1f),
                onClick = { onOpenCustomTasks(TaskType.TRUTH) }
            )
            DockActionItem(
                icon = Icons.Rounded.Whatshot,
                label = "Pflicht",
                accentColor = DareColor,
                badgeCount = taskCounts.customDares,
                modifier = Modifier.weight(1f),
                onClick = { onOpenCustomTasks(TaskType.DARE) }
            )
            DockActionItem(
                icon = Icons.Rounded.Settings,
                label = "Optionen",
                accentColor = MaterialTheme.colorScheme.primary,
                badgeCount = 0,
                modifier = Modifier.weight(1f),
                onClick = onOpenSettings
            )
            DockActionItem(
                icon = Icons.Rounded.Info,
                label = "Info",
                accentColor = MaterialTheme.colorScheme.secondary,
                badgeCount = 0,
                modifier = Modifier.weight(1f),
                onClick = onOpenInfo
            )
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    badgeCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    border = BorderStroke(1.5.dp, Color(0xFF24150C))
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
