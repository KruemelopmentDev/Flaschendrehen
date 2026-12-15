package org.kruemelopment.de.flaschendrehen.domain

import kotlin.math.floor
import kotlin.random.Random

/**
 * Exakte, Float-basierte Flaschendreh-Geometrie & Spiellogik.
 *
 * Konvention:
 * - 0° = 12 Uhr (Flaschenhals zeigt nach oben)
 * - Winkel wachsen im Uhrzeigersinn (90° = 3 Uhr, 180° = 6 Uhr, 270° = 9 Uhr)
 * - Bei N Spielern hat Spieler i (0..N-1) den Sektor [i * sectorSize, (i+1) * sectorSize)
 *   und steht optisch exakt in der Mitte dieses Sektors bei (i + 0.5f) * sectorSize.
 */
object BottleSpinLogic {

    fun normalizeAngle(angle: Float): Float {
        val mod = angle % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    fun playerCenterAngle(playerIndex: Int, playerCount: Int): Float {
        require(playerCount > 0) { "playerCount must be > 0" }
        val sectorSize = 360f / playerCount
        return (playerIndex % playerCount) * sectorSize + sectorSize / 2f
    }

    fun playerIndexForAngle(angle: Float, playerCount: Int): Int {
        require(playerCount > 0) { "playerCount must be > 0" }
        val normalized = normalizeAngle(angle)
        val sectorSize = 360f / playerCount
        return floor(normalized / sectorSize).toInt().coerceIn(0, playerCount - 1)
    }

    data class SpinPlan(
        val targetRotation: Float,
        val selectedPlayerIndex: Int?,
        val durationMs: Int
    )

    /**
     * Berechnet eine neue Zielrotation im freien Modus (ohne Namen).
     */
    fun planFreeSpin(
        currentRotation: Float,
        clockwise: Boolean = true,
        extraRotations: Int? = null,
        random: Random = Random.Default
    ): SpinPlan {
        val rotations = (extraRotations ?: random.nextInt(4, 8)).coerceIn(3, 10)
        val randomOffset = random.nextFloat() * 360f
        val delta = rotations * 360f + randomOffset
        val target = if (clockwise) currentRotation + delta else currentRotation - delta
        val durationMs = (1650 + rotations * 130).coerceIn(1800, 2900)
        return SpinPlan(
            targetRotation = target,
            selectedPlayerIndex = null,
            durationMs = durationMs
        )
    }

    /**
     * Berechnet eine neue Zielrotation im klassischen Modus (mit Namen).
     * Verhindert zuverlässig Endlosschleifen (auch bei 1 Spieler) und respektiert [avoidSamePlayer].
     */
    fun planClassicSpin(
        currentRotation: Float,
        playerCount: Int,
        lastPlayerIndex: Int?,
        avoidSamePlayer: Boolean,
        clockwise: Boolean = true,
        extraRotations: Int? = null,
        random: Random = Random.Default
    ): SpinPlan {
        require(playerCount > 0) { "playerCount must be > 0" }

        val targetIndex = if (avoidSamePlayer && playerCount > 1 && lastPlayerIndex != null) {
            val candidates = (0 until playerCount).filter { it != lastPlayerIndex }
            candidates[random.nextInt(candidates.size)]
        } else {
            random.nextInt(playerCount)
        }

        val sectorSize = 360f / playerCount
        // Leichte natürliche Streuung innerhalb der inneren 60% des Sektors,
        // damit die Flasche eindeutig auf den Spieler zeigt und nie genau auf der Grenze landet.
        val jitter = (random.nextFloat() - 0.5f) * sectorSize * 0.55f
        val desiredFinalAngle = normalizeAngle(playerCenterAngle(targetIndex, playerCount) + jitter)

        val rotations = (extraRotations ?: random.nextInt(4, 8)).coerceIn(3, 10)
        val targetRotation = computeTargetRotation(
            currentRotation = currentRotation,
            desiredFinalAngle = desiredFinalAngle,
            fullRotations = rotations,
            clockwise = clockwise
        )
        val durationMs = (1700 + rotations * 130).coerceIn(1850, 2950)
        return SpinPlan(
            targetRotation = targetRotation,
            selectedPlayerIndex = targetIndex,
            durationMs = durationMs
        )
    }

    /**
     * Berechnet die Zielrotation im Reihenfolge-Modus direkt auf den nächsten Spieler.
     */
    fun planOrderedSpin(
        currentRotation: Float,
        playerCount: Int,
        nextPlayerIndex: Int,
        clockwise: Boolean = true,
        extraRotations: Int = 3
    ): SpinPlan {
        require(playerCount > 0) { "playerCount must be > 0" }
        val safeIndex = ((nextPlayerIndex % playerCount) + playerCount) % playerCount
        val desiredFinalAngle = playerCenterAngle(safeIndex, playerCount)
        val rotations = extraRotations.coerceIn(2, 8)
        val targetRotation = computeTargetRotation(
            currentRotation = currentRotation,
            desiredFinalAngle = desiredFinalAngle,
            fullRotations = rotations,
            clockwise = clockwise
        )
        val durationMs = (1550 + rotations * 120).coerceIn(1700, 2600)
        return SpinPlan(
            targetRotation = targetRotation,
            selectedPlayerIndex = safeIndex,
            durationMs = durationMs
        )
    }

    private fun computeTargetRotation(
        currentRotation: Float,
        desiredFinalAngle: Float,
        fullRotations: Int,
        clockwise: Boolean
    ): Float {
        val currentNormalized = normalizeAngle(currentRotation)
        val angularDelta = if (clockwise) {
            val forward = (desiredFinalAngle - currentNormalized + 360f) % 360f
            fullRotations * 360f + forward
        } else {
            val backward = (currentNormalized - desiredFinalAngle + 360f) % 360f
            -(fullRotations * 360f + backward)
        }
        return currentRotation + angularDelta
    }
}
