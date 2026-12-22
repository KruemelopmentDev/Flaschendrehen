package org.kruemelopment.de.flaschendrehen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TaskSelectionTest {

    @Test
    fun konsumDoesNotInfiniteLoopOnSubstringTasksOrSpecialChars() {
        // Früher verursachte "A" als Substring von "A B" oder "§" im Text Endlosschleifen/Bugs
        val customDares = listOf("Trink", "Trink zwei", "Trink § drei")
        val selected = TaskRepository.selectTasksPure(
            choice = ChallengeChoice.KONSUM,
            sourceMode = TaskSourceMode.CUSTOM_ONLY,
            builtInTruths = listOf("App W1"),
            builtInDares = listOf("App P1", "App P2", "App P3"),
            customTruths = listOf("Eigene W1"),
            customDares = customDares,
            random = Random(7)
        )
        assertEquals(3, selected.size)
        assertEquals(customDares.toSet(), selected.toSet())
    }

    @Test
    fun customOnlyFallsBackToAppOnlyIfNotEnoughTasks() {
        val selected = TaskRepository.selectTasksPure(
            choice = ChallengeChoice.KONSUM,
            sourceMode = TaskSourceMode.CUSTOM_ONLY,
            builtInTruths = listOf("App W1"),
            builtInDares = listOf("App P1", "App P2", "App P3"),
            customTruths = listOf("Eigene W1"),
            customDares = listOf("Nur 1 Pflicht"),
            random = Random(1)
        )
        assertEquals(3, selected.size)
        assertTrue(selected.all { it.startsWith("App P") })
    }

    @Test
    fun bothModeWorksWithSingleCustomTask() {
        val builtIn = listOf("App W1")
        val custom = listOf("Eigene W1")
        val seen = mutableSetOf<String>()
        val rng = Random(99)
        repeat(30) {
            val res = TaskRepository.selectTasksPure(
                choice = ChallengeChoice.TRUTH,
                sourceMode = TaskSourceMode.BOTH,
                builtInTruths = builtIn,
                builtInDares = listOf("App P1", "App P2", "App P3"),
                customTruths = custom,
                customDares = emptyList(),
                random = rng
            )
            seen.addAll(res)
        }
        assertEquals(setOf("App W1", "Eigene W1"), seen)
    }

    @Test
    fun parseImportLinesTrimsFiltersBlanksAndDeduplicatesCaseInsensitive() {
        val parsed = TaskRepository.parseImportLines(
            listOf("  Frage 1 ", "", "   ", "frage 1", "Frage 2")
        )
        assertEquals(listOf("Frage 1", "Frage 2"), parsed)
    }
}
