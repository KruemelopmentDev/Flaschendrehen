package org.kruemelopment.de.flaschendrehen.ui.screens

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlinx.coroutines.launch
import org.kruemelopment.de.flaschendrehen.data.GameMode
import org.kruemelopment.de.flaschendrehen.domain.BottleSpinLogic
import org.kruemelopment.de.flaschendrehen.ui.GameSessionState
import org.kruemelopment.de.flaschendrehen.ui.components.EmeraldLoungeBottle
import org.kruemelopment.de.flaschendrehen.ui.components.OakWoodTableBackground
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val BottleDecelerationEasing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1.0f)

@Composable
fun GameScreen(
    game: GameSessionState,
    onRequestSpin: (clockwise: Boolean, extraRotations: Int?) -> BottleSpinLogic.SpinPlan?,
    onSpinFinished: (BottleSpinLogic.SpinPlan) -> Unit,
    onEditPlayers: () -> Unit,
    onToggleControls: () -> Unit,
    onBack: () -> Unit
) {
    val rotationAnim = remember { Animatable(game.bottleRotation) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(game.bottleRotation, game.isSpinning) {
        if (!game.isSpinning) {
            rotationAnim.snapTo(game.bottleRotation)
        }
    }

    fun triggerSpin(clockwise: Boolean = true, extraRotations: Int? = null) {
        val plan = onRequestSpin(clockwise, extraRotations) ?: return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            rotationAnim.animateTo(
                targetValue = plan.targetRotation,
                animationSpec = tween(
                    durationMillis = plan.durationMs,
                    easing = BottleDecelerationEasing
                )
            )
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSpinFinished(plan)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Nativ gezeichneter Eichenholz-Tisch – dunkel abgestimmt aufs Lounge-Menü
        OakWoodTableBackground(dimAlpha = 0.46f)

        // Adaptives Spielfeld (Hochformat, Querformat & Tablet)
        @SuppressLint("UnusedBoxWithConstraintsScope")
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val minSide = min(this@BoxWithConstraints.maxWidth, this@BoxWithConstraints.maxHeight)
            val boardRadiusDp = (minSide * 0.37f).coerceAtLeast(96.dp)
            val boardRadiusPx = with(density) { boardRadiusDp.toPx() }
            val bottleHeight = (minSide * 0.40f).coerceIn(130.dp, 260.dp)
            val bottleWidth = bottleHeight * 0.50f

            // Dezenter Tisch-Kreis & Sektor-Linien bei Spielern
            if (game.players.isNotEmpty()) {
                Canvas(modifier = Modifier.size(boardRadiusDp * 2.15f)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val ringRadius = size.minDimension / 2f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = ringRadius,
                        center = center
                    )
                    if (game.players.size > 1) {
                        val sectorSize = 360f / game.players.size
                        for (i in game.players.indices) {
                            val angleRad = Math.toRadians((i * sectorSize - 90f).toDouble())
                            val end = Offset(
                                x = center.x + (ringRadius * cos(angleRad)).toFloat(),
                                y = center.y + (ringRadius * sin(angleRad)).toFloat()
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.22f),
                                start = center,
                                end = end,
                                strokeWidth = 2f
                            )
                        }
                    }
                }

                // Spielernamen exakt im Zentrum jedes Sektors
                game.players.forEachIndexed { index, playerName ->
                    val angleDeg = BottleSpinLogic.playerCenterAngle(index, game.players.size)
                    // 0° = 12 Uhr -> mathematischer Winkel = angleDeg - 90°
                    val angleRad = (angleDeg - 90f) * (PI / 180.0)
                    val offsetX = (boardRadiusPx * cos(angleRad)).roundToInt()
                    val offsetY = (boardRadiusPx * sin(angleRad)).roundToInt()

                    val isHighlighted = !game.isSpinning && game.lastSelectedPlayerIndex == index
                    val isNextOrdered = game.mode == GameMode.ORDERED &&
                        !game.isSpinning &&
                        game.nextOrderedPlayerIndex == index

                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .widthIn(max = (minSide * 0.34f).coerceIn(92.dp, 160.dp)),
                        shape = RoundedCornerShape(50),
                        color = when {
                            isHighlighted -> MaterialTheme.colorScheme.primary
                            isNextOrdered -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color(0xCC1E150F)
                        },
                        shadowElevation = if (isHighlighted) 8.dp else 3.dp
                    ) {
                        Text(
                            text = playerName,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isHighlighted || isNextOrdered) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = when {
                                isHighlighted -> MaterialTheme.colorScheme.onPrimary
                                isNextOrdered -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> Color(0xFFF7EFE6)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Interaktive Flasche (Tap ODER Wischgeste)
            var dragDeltaX by remember { mutableFloatStateOf(0f) }
            var dragDeltaY by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .size(bottleHeight * 1.15f)
                    .pointerInput(game.isSpinning, game.showChoiceDialog, game.activeTaskResult) {
                        detectTapGestures {
                            triggerSpin(clockwise = true, extraRotations = null)
                        }
                    }
                    .pointerInput(game.isSpinning, game.showChoiceDialog, game.activeTaskResult) {
                        detectDragGestures(
                            onDragStart = {
                                dragDeltaX = 0f
                                dragDeltaY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDeltaX += dragAmount.x
                                dragDeltaY += dragAmount.y
                            },
                            onDragEnd = {
                                val distance = hypot(dragDeltaX, dragDeltaY)
                                if (distance > 35f) {
                                    // Drehrichtung aus dominanter Wischrichtung ableiten
                                    val clockwise = if (abs(dragDeltaX) >= abs(dragDeltaY)) {
                                        dragDeltaX >= 0f
                                    } else {
                                        dragDeltaY >= 0f
                                    }
                                    val impulseRotations = (3 + (distance / 140f).toInt()).coerceIn(4, 9)
                                    triggerSpin(clockwise = clockwise, extraRotations = impulseRotations)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                EmeraldLoungeBottle(
                    modifier = Modifier
                        .width(bottleWidth)
                        .height(bottleHeight)
                        .graphicsLayer {
                            rotationZ = rotationAnim.value
                        }
                )
            }
        }

        // Kompakte Top-Leiste direkt unter der Statusleiste (Auge bleibt fest oben rechts)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .align(Alignment.TopCenter)
        ) {
            AnimatedVisibility(
                visible = game.controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zurück zum Hauptmenü"
                    )
                }
            }

            AnimatedVisibility(
                visible = game.controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                val hintText = when {
                    game.isSpinning -> "Flasche dreht..."
                    game.mode == GameMode.ORDERED && game.players.isNotEmpty() ->
                        "Als Nächstes: ${game.players[game.nextOrderedPlayerIndex % game.players.size]}"
                    else -> "Tippen oder wischen zum Drehen"
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC1E150F)
                ) {
                    Text(
                        text = hintText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF7EFE6)
                    )
                }
            }

            // Auge-Button zum Ausblenden der UI (bleibt immer oben rechts fixiert)
            FilledTonalIconButton(
                onClick = onToggleControls,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = if (game.controlsVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (game.controlsVisible) "Steuerung ausblenden" else "Steuerung einblenden"
                )
            }
        }

        // Unten rechts: Spieler bearbeiten (nur bei Modi mit Namen)
        if (game.mode != GameMode.NO_NAMES) {
            AnimatedVisibility(
                visible = game.controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(14.dp)
            ) {
                FilledTonalButton(
                    onClick = onEditPlayers,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Spieler (${game.players.size})")
                }
            }
        }
    }
}
