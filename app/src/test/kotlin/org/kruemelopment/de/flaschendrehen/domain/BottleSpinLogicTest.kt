package org.kruemelopment.de.flaschendrehen.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BottleSpinLogicTest {

    @Test
    fun normalizeAngleHandlesNegativeAndLargeAngles() {
        assertEquals(0f, BottleSpinLogic.normalizeAngle(0f), 0.001f)
        assertEquals(0f, BottleSpinLogic.normalizeAngle(360f), 0.001f)
        assertEquals(315f, BottleSpinLogic.normalizeAngle(-45f), 0.001f)
        assertEquals(45f, BottleSpinLogic.normalizeAngle(1845f), 0.001f)
    }

    @Test
    fun playerIndexMatchesCenterAngleForAllPlayerCounts1To25() {
        for (count in 1..25) {
            for (index in 0 until count) {
                val center = BottleSpinLogic.playerCenterAngle(index, count)
                val resolved = BottleSpinLogic.playerIndexForAngle(center, count)
                assertEquals("Mismatch for count=$count, index=$index", index, resolved)
            }
        }
    }

    @Test
    fun playerIndexNeverOutOfBoundsOnBoundaryAngles() {
        val boundaryAngles = listOf(-360f, -0.01f, 0f, 359.999f, 360f, 720f, 1439.999f)
        for (count in listOf(1, 2, 7, 11, 13, 19, 25)) {
            for (angle in boundaryAngles) {
                val idx = BottleSpinLogic.playerIndexForAngle(angle, count)
                assertTrue("Out of bounds for count=$count, angle=$angle: $idx", idx in 0 until count)
            }
        }
    }

    @Test
    fun classicSpinWithSinglePlayerAndAvoidSameDoesNotLoop() {
        val plan = BottleSpinLogic.planClassicSpin(
            currentRotation = 0f,
            playerCount = 1,
            lastPlayerIndex = 0,
            avoidSamePlayer = true,
            random = Random(42)
        )
        assertEquals(0, plan.selectedPlayerIndex)
        assertTrue(plan.targetRotation > 360f)
    }

    @Test
    fun classicSpinAvoidsSamePlayerWhenEnabled() {
        val rng = Random(123)
        var rotation = 0f
        var lastPlayer: Int? = null
        repeat(50) {
            val plan = BottleSpinLogic.planClassicSpin(
                currentRotation = rotation,
                playerCount = 4,
                lastPlayerIndex = lastPlayer,
                avoidSamePlayer = true,
                random = rng
            )
            assertNotNull(plan.selectedPlayerIndex)
            if (lastPlayer != null) {
                assertNotEquals(lastPlayer, plan.selectedPlayerIndex)
            }
            val resolvedFromAngle = BottleSpinLogic.playerIndexForAngle(plan.targetRotation, 4)
            assertEquals(plan.selectedPlayerIndex, resolvedFromAngle)
            rotation = plan.targetRotation
            lastPlayer = plan.selectedPlayerIndex
        }
    }

    @Test
    fun orderedSpinHitsExactPlayerInSequence() {
        var rotation = 0f
        val count = 7
        for (turn in 0 until 14) {
            val expectedPlayer = turn % count
            val plan = BottleSpinLogic.planOrderedSpin(
                currentRotation = rotation,
                playerCount = count,
                nextPlayerIndex = turn
            )
            assertEquals(expectedPlayer, plan.selectedPlayerIndex)
            assertEquals(
                expectedPlayer,
                BottleSpinLogic.playerIndexForAngle(plan.targetRotation, count)
            )
            rotation = plan.targetRotation
        }
    }

    @Test
    fun freeSpinSupportsBothDirections() {
        val cw = BottleSpinLogic.planFreeSpin(currentRotation = 100f, clockwise = true, random = Random(1))
        val ccw = BottleSpinLogic.planFreeSpin(currentRotation = 100f, clockwise = false, random = Random(1))
        assertNull(cw.selectedPlayerIndex)
        assertNull(ccw.selectedPlayerIndex)
        assertTrue(cw.targetRotation > 100f)
        assertTrue(ccw.targetRotation < 100f)
    }
}
