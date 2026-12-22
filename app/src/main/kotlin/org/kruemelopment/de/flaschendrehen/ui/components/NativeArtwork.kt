package org.kruemelopment.de.flaschendrehen.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.kruemelopment.de.flaschendrehen.data.GameMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Nativ gezeichneter, warmer Eichenholz-Tisch im Bar-Lounge-Stil
 * mit feinen Planken, organischer Maserung, warmem Spotlight und sanfter Vignette.
 * Alle Pfade und Verläufe werden per drawWithCache pro Größe einmalig berechnet.
 */
@Composable
fun OakWoodTableBackground(
    modifier: Modifier = Modifier,
    dimAlpha: Float = 0f
) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val plankCount = 7
                val plankWidth = w / plankCount

                val plankPalettes = listOf(
                    Color(0xFF7B4D29) to Color(0xFF633B1D),
                    Color(0xFF87562E) to Color(0xFF6B4121),
                    Color(0xFF744724) to Color(0xFF5D371B),
                    Color(0xFF8D5B32) to Color(0xFF704523),
                    Color(0xFF794B28) to Color(0xFF60391C),
                    Color(0xFF84532C) to Color(0xFF683E1F),
                    Color(0xFF764825) to Color(0xFF5E381B)
                )

                val plankBrushes = List(plankCount) { i ->
                    val (topColor, bottomColor) = plankPalettes[i % plankPalettes.size]
                    Brush.verticalGradient(
                        colors = listOf(bottomColor, topColor, bottomColor),
                        startY = 0f,
                        endY = h
                    )
                }

                val darkGrainPath = Path()
                val lightGrainPath = Path()
                val lines = 9
                val steps = 16
                for (i in 0 until plankCount) {
                    val left = i * plankWidth
                    val seed = i + 1
                    for (j in 0 until lines) {
                        val ratio = (j + 0.5f) / lines
                        val baseX = left + plankWidth * ratio
                        val phase = seed * 1.7f + j * 0.85f
                        val amp = plankWidth * (0.045f + (j % 3) * 0.015f)
                        val target = if ((j + seed) % 2 == 0) darkGrainPath else lightGrainPath
                        for (s in 0..steps) {
                            val t = s / steps.toFloat()
                            val y = t * h
                            val wave = sin((t * 5.2f + phase).toDouble()).toFloat() * amp
                            val x = (baseX + wave).coerceIn(left + 2f, left + plankWidth - 2f)
                            if (s == 0) target.moveTo(x, y) else target.lineTo(x, y)
                        }
                    }
                }

                val spotlightBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x38FFD399),
                        0.42f to Color(0x10FFB969),
                        0.75f to Color(0x38190D06),
                        1.0f to Color(0x780D0603)
                    ),
                    center = Offset(w / 2f, h / 2f),
                    radius = size.maxDimension * 0.72f
                )

                val darkGrainStroke = Stroke(width = 1.6f)
                val lightGrainStroke = Stroke(width = 1.1f)
                val dimColor = if (dimAlpha > 0f) Color(0xFF140D08).copy(alpha = dimAlpha) else null

                onDrawBehind {
                    for (i in 0 until plankCount) {
                        val left = i * plankWidth
                        drawRect(
                            brush = plankBrushes[i],
                            topLeft = Offset(left, 0f),
                            size = Size(plankWidth + 1f, h)
                        )
                    }

                    drawPath(path = darkGrainPath, color = Color(0x20281306), style = darkGrainStroke)
                    drawPath(path = lightGrainPath, color = Color(0x14FFE0B8), style = lightGrainStroke)

                    for (i in 1 until plankCount) {
                        val left = i * plankWidth
                        drawLine(
                            color = Color(0x551A0D05),
                            start = Offset(left, 0f),
                            end = Offset(left, h),
                            strokeWidth = 2.5f
                        )
                        drawLine(
                            color = Color(0x18FFDAB0),
                            start = Offset(left + 2f, 0f),
                            end = Offset(left + 2f, h),
                            strokeWidth = 1.2f
                        )
                    }

                    drawRect(brush = spotlightBrush, size = size)

                    if (dimColor != null) {
                        drawRect(color = dimColor, size = size)
                    }
                }
            }
    )
}

/**
 * Nativ gezeichnete smaragdgrüne Glasflasche mit goldenem Etikett,
 * goldener Halsfolie, Korken/Kronkorken, Glasglanz und weichem Schlagschatten.
 * Flaschenhals zeigt exakt auf 0° (12 Uhr). Alle Pfade/Brushes werden gecacht.
 */
@Composable
fun EmeraldLoungeBottle(
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val silhouette = Path().apply {
                moveTo(w * 0.39f, h * 0.055f)
                lineTo(w * 0.61f, h * 0.055f)
                lineTo(w * 0.61f, h * 0.255f)
                cubicTo(w * 0.62f, h * 0.335f, w * 0.83f, h * 0.365f, w * 0.83f, h * 0.455f)
                lineTo(w * 0.83f, h * 0.90f)
                quadraticTo(w * 0.83f, h * 0.965f, w * 0.72f, h * 0.965f)
                lineTo(w * 0.28f, h * 0.965f)
                quadraticTo(w * 0.17f, h * 0.965f, w * 0.17f, h * 0.90f)
                lineTo(w * 0.17f, h * 0.455f)
                cubicTo(w * 0.17f, h * 0.365f, w * 0.38f, h * 0.335f, w * 0.39f, h * 0.255f)
                close()
            }

            val bodyBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A2E20),
                    0.18f to Color(0xFF15563C),
                    0.42f to Color(0xFF237D58),
                    0.65f to Color(0xFF1A6446),
                    0.86f to Color(0xFF0F3F2C),
                    1.0f to Color(0xFF082419)
                ),
                startX = w * 0.17f,
                endX = w * 0.83f
            )

            val foilPath = Path().apply {
                moveTo(w * 0.388f, h * 0.055f)
                lineTo(w * 0.612f, h * 0.055f)
                lineTo(w * 0.612f, h * 0.205f)
                lineTo(w * 0.388f, h * 0.205f)
                close()
            }
            val foilBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF8C621C),
                    0.28f to Color(0xFFF3D281),
                    0.55f to Color(0xFFD7A548),
                    0.85f to Color(0xFFA77826),
                    1.0f to Color(0xFF6E4B12)
                ),
                startX = w * 0.388f,
                endX = w * 0.612f
            )

            val capBrush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF7A5416), Color(0xFFF7DC96), Color(0xFF9C6D20)),
                startX = w * 0.36f,
                endX = w * 0.64f
            )

            val labelLeft = w * 0.23f
            val labelTop = h * 0.51f
            val labelW = w * 0.54f
            val labelH = h * 0.285f
            val labelCorner = CornerRadius(w * 0.045f, w * 0.045f)
            val labelBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFD6BE96),
                    0.25f to Color(0xFFFBF2E0),
                    0.55f to Color(0xFFF5E6C8),
                    0.85f to Color(0xFFE0C89F),
                    1.0f to Color(0xFFC4AA7F)
                ),
                startX = labelLeft,
                endX = labelLeft + labelW
            )

            val cx = w * 0.5f
            val cy = labelTop + labelH * 0.44f
            val dSize = w * 0.085f
            val diamond = Path().apply {
                moveTo(cx, cy - dSize)
                lineTo(cx + dSize * 0.78f, cy)
                lineTo(cx, cy + dSize)
                lineTo(cx - dSize * 0.78f, cy)
                close()
            }

            val leftGloss = Path().apply {
                moveTo(w * 0.26f, h * 0.46f)
                lineTo(w * 0.26f, h * 0.89f)
            }
            val leftGlossBrush = Brush.verticalGradient(
                colors = listOf(Color(0x55FFFFFF), Color(0x28FFFFFF), Color(0x05FFFFFF)),
                startY = h * 0.46f,
                endY = h * 0.89f
            )
            val shoulderGloss = Path().apply {
                moveTo(w * 0.43f, h * 0.23f)
                cubicTo(w * 0.42f, h * 0.31f, w * 0.27f, h * 0.35f, w * 0.265f, h * 0.425f)
            }

            val rimStroke = Stroke(width = w * 0.016f)
            val labelOuterStroke = Stroke(width = w * 0.018f)
            val labelInnerStroke = Stroke(width = w * 0.008f)
            val diamondStroke = Stroke(width = w * 0.014f)
            val leftGlossStroke = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
            val shoulderGlossStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
            val inset = w * 0.036f

            onDrawBehind {
                withTransform({ translate(left = w * 0.085f, top = h * 0.028f) }) {
                    drawPath(path = silhouette, color = Color(0x28000000))
                }
                withTransform({ translate(left = w * 0.048f, top = h * 0.016f) }) {
                    drawPath(path = silhouette, color = Color(0x3E000000))
                }

                drawPath(path = silhouette, brush = bodyBrush)
                drawPath(path = silhouette, color = Color(0x45A8F0CE), style = rimStroke)

                drawPath(path = foilPath, brush = foilBrush)
                drawLine(
                    color = Color(0xFFFFEAB0),
                    start = Offset(w * 0.388f, h * 0.205f),
                    end = Offset(w * 0.612f, h * 0.205f),
                    strokeWidth = h * 0.008f
                )

                drawRoundRect(
                    brush = capBrush,
                    topLeft = Offset(w * 0.36f, h * 0.022f),
                    size = Size(w * 0.28f, h * 0.042f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )

                drawRoundRect(
                    brush = labelBrush,
                    topLeft = Offset(labelLeft, labelTop),
                    size = Size(labelW, labelH),
                    cornerRadius = labelCorner
                )
                drawRoundRect(
                    color = Color(0xFFB8862D),
                    topLeft = Offset(labelLeft, labelTop),
                    size = Size(labelW, labelH),
                    cornerRadius = labelCorner,
                    style = labelOuterStroke
                )
                drawRoundRect(
                    color = Color(0x998C621C),
                    topLeft = Offset(labelLeft + inset, labelTop + inset),
                    size = Size(labelW - inset * 2f, labelH - inset * 2f),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
                    style = labelInnerStroke
                )

                drawPath(path = diamond, color = Color(0xFF175B40))
                drawPath(path = diamond, color = Color(0xFFC79538), style = diamondStroke)

                drawLine(
                    color = Color(0xBB8C621C),
                    start = Offset(cx - labelW * 0.28f, labelTop + labelH * 0.72f),
                    end = Offset(cx + labelW * 0.28f, labelTop + labelH * 0.72f),
                    strokeWidth = w * 0.012f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0x808C621C),
                    start = Offset(cx - labelW * 0.16f, labelTop + labelH * 0.80f),
                    end = Offset(cx + labelW * 0.16f, labelTop + labelH * 0.80f),
                    strokeWidth = w * 0.009f,
                    cap = StrokeCap.Round
                )

                drawPath(path = leftGloss, brush = leftGlossBrush, style = leftGlossStroke)
                drawPath(path = shoulderGloss, color = Color(0x58FFFFFF), style = shoulderGlossStroke)
                drawLine(
                    color = Color(0x28B8F5D8),
                    start = Offset(w * 0.775f, h * 0.48f),
                    end = Offset(w * 0.775f, h * 0.88f),
                    strokeWidth = w * 0.02f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0x30A8E8C8),
                    start = Offset(w * 0.30f, h * 0.942f),
                    end = Offset(w * 0.70f, h * 0.942f),
                    strokeWidth = h * 0.010f,
                    cap = StrokeCap.Round
                )
            }
        }
    )
}

/**
 * Nativ gezeichnete Lounge-Emblem-Illustration für die 3 Spielmodus-Karten auf dem Startscreen.
 */
@Composable
fun ModeCardIllustration(
    mode: GameMode,
    size: Dp = 128.dp,
    modifier: Modifier = Modifier
) {
    val bottleRotation = when (mode) {
        GameMode.CLASSIC -> 32f
        GameMode.NO_NAMES -> -28f
        GameMode.ORDERED -> 60f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension * 0.44f

            // Warmes goldenes Glow-Medaillon im Hintergrund
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x45E7AA55),
                        Color(0x1AE7AA55),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.18f
                ),
                radius = r * 1.18f,
                center = Offset(cx, cy)
            )

            // Dunkler Tisch-Kreis
            drawCircle(
                color = Color(0xFF1A100A),
                radius = r * 0.88f,
                center = Offset(cx, cy)
            )

            when (mode) {
                GameMode.CLASSIC -> {
                    // Gestrichelter goldener Kreis + 6 Spieler-Punkte (einer hervorgehoben)
                    drawCircle(
                        color = Color(0x66E7AA55),
                        radius = r * 0.88f,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                    val dotCount = 6
                    for (i in 0 until dotCount) {
                        val deg = i * (360f / dotCount) - 58f
                        val rad = deg * (PI / 180.0)
                        val px = cx + (r * 0.88f * cos(rad)).toFloat()
                        val py = cy + (r * 0.88f * sin(rad)).toFloat()
                        val isTarget = i == 0
                        if (isTarget) {
                            drawCircle(
                                color = Color(0x44E7AA55),
                                radius = r * 0.19f,
                                center = Offset(px, py)
                            )
                        }
                        drawCircle(
                            color = if (isTarget) Color(0xFFE7AA55) else Color(0xFF9C7B5C),
                            radius = if (isTarget) r * 0.11f else r * 0.075f,
                            center = Offset(px, py)
                        )
                    }
                }

                GameMode.NO_NAMES -> {
                    // Dynamische goldene Dreh-Bögen (Bewegung / Schnellstart)
                    val arcTopLeft = Offset(cx - r * 0.90f, cy - r * 0.90f)
                    val arcSize = Size(r * 1.80f, r * 1.80f)
                    drawArc(
                        color = Color(0xDDE7AA55),
                        startAngle = -140f,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0x88E7AA55),
                        startAngle = 40f,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                    // Kleine goldene Funken
                    val sparks = listOf(
                        Offset(cx - r * 0.72f, cy - r * 0.62f) to 5f,
                        Offset(cx + r * 0.78f, cy + r * 0.56f) to 4.5f,
                        Offset(cx + r * 0.64f, cy - r * 0.70f) to 3.5f
                    )
                    sparks.forEach { (pos, rad) ->
                        drawCircle(color = Color(0xFFF7DC96), radius = rad, center = pos)
                    }
                }

                GameMode.ORDERED -> {
                    // Durchgehender goldener Ring + geordnete Fortschrittspunkte im Uhrzeigersinn
                    val arcTopLeft = Offset(cx - r * 0.88f, cy - r * 0.88f)
                    val arcSize = Size(r * 1.76f, r * 1.76f)
                    drawCircle(
                        color = Color(0x38E7AA55),
                        radius = r * 0.88f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f)
                    )
                    drawArc(
                        color = Color(0xFFE7AA55),
                        startAngle = -90f,
                        sweepAngle = 210f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                    // 4 geordnete Stations-Punkte
                    val angles = listOf(-90f, 0f, 90f, 180f)
                    angles.forEachIndexed { idx, deg ->
                        val rad = deg * (PI / 180.0)
                        val px = cx + (r * 0.88f * cos(rad)).toFloat()
                        val py = cy + (r * 0.88f * sin(rad)).toFloat()
                        drawCircle(
                            color = if (idx <= 2) Color(0xFFE7AA55) else Color(0xFF6B5038),
                            radius = r * 0.095f,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // Gestochen scharfe Miniatur-Flasche im Zentrum
        EmeraldLoungeBottle(
            modifier = Modifier
                .size(width = size * 0.34f, height = size * 0.68f)
                .graphicsLayer {
                    rotationZ = bottleRotation
                }
        )
    }
}
