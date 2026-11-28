package de.stefandrexler.bauwonggame

import de.stefandrexler.bauwonggame.config.GameConfig
import de.stefandrexler.bauwonggame.game.UnlockPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class UnlockPlannerTest {

    private val tiers = GameConfig.UNLOCK_TIERS
    private val allModes = tiers.flatten()
    private fun tierOf(mode: String) = tiers.indexOfFirst { mode in it }

    private fun shuffled(seed: Int) =
        UnlockPlanner.shuffleTiered(tiers, GameConfig.UNLOCK_TIER_OVERLAP, Random(seed))

    @Test
    fun everyModeComesExactlyOnce() {
        repeat(500) { seed ->
            val order = shuffled(seed)
            assertEquals(allModes.size, order.size)
            assertEquals(allModes.toSet(), order.toSet())
        }
    }

    @Test
    fun orderIsRoughlyTiered() {
        var neighbourOverlap = false
        val orders = mutableSetOf<List<String>>()
        repeat(1000) { seed ->
            val order = shuffled(seed)
            orders += order
            val tierPositions = order.map { tierOf(it) }
            // Stufe 3 kommt nie vor einem Modus aus Stufe 1
            assertTrue(tierPositions.lastIndexOf(0) < tierPositions.indexOf(2))
            // Benachbarte Stufen dürfen sich überlappen
            if (tierPositions.indexOf(1) < tierPositions.lastIndexOf(0)) neighbourOverlap = true
        }
        assertTrue("Stufen sollen sich gelegentlich überlappen", neighbourOverlap)
        assertTrue("Reihenfolge soll zufällig sein", orders.size > 900)
    }

    @Test
    fun withoutOverlapTiersAreStrict() {
        repeat(200) { seed ->
            val order = UnlockPlanner.shuffleTiered(tiers, 0.0, Random(seed))
            assertEquals(order.map { tierOf(it) }, order.map { tierOf(it) }.sorted())
        }
    }

    @Test
    fun startModeComesFromFirstTierWhenPossible() {
        repeat(500) { seed ->
            val order = shuffled(seed)
            val start = UnlockPlanner.unlockOrder(order, possible = allModes.toSet(), preferred = tiers.first().toSet())
            assertEquals(0, tierOf(start.first()))
        }
    }

    @Test
    fun unlockOrderSkipsImpossibleAndKeepsQueueOrder() {
        val queue = listOf("A", "B", "C", "D")
        assertEquals(listOf("B", "D"), UnlockPlanner.unlockOrder(queue, possible = setOf("B", "D")))
        assertEquals(listOf("C", "A", "D"), UnlockPlanner.unlockOrder(queue, setOf("A", "C", "D"), preferred = setOf("C")))
        // Ist kein bevorzugter Modus möglich, geht es mit der normalen Reihenfolge weiter
        assertEquals(listOf("A", "B"), UnlockPlanner.unlockOrder(queue, setOf("A", "B"), preferred = setOf("D")))
    }

    @Test
    fun gapStaysWithinBounds() {
        val random = Random(1)
        for (round in 1..60) for (remaining in 0..14) repeat(5) {
            val gap = UnlockPlanner.nextGap(round, remaining, 25, 2, 5, random)
            assertTrue("Abstand $gap bei Runde $round, $remaining fehlend", gap in 2..5)
        }
    }

    @Test
    fun gapAveragesToIdealValue() {
        val random = Random(7)
        // (25 - 1) / 5 = 4,8 -> im Schnitt 4,8 Runden
        val mean = (1..10_000).map { UnlockPlanner.nextGap(1, 5, 25, 2, 5, random) }.average()
        assertEquals(4.8, mean, 0.05)
    }

    /** Simuliert die Freischalt-Runden für [count] aktivierte Modi (der erste kommt in Runde 1). */
    private fun unlockRounds(count: Int, random: Random): List<Int> {
        val rounds = mutableListOf(1)
        while (rounds.size < count) {
            val round = rounds.last()
            rounds += round + UnlockPlanner.nextGap(
                round, count - rounds.size, GameConfig.UNLOCK_TARGET_ROUND,
                GameConfig.UNLOCK_GAP_MIN, GameConfig.UNLOCK_GAP_MAX, random
            )
        }
        return rounds
    }

    @Test
    fun allModesAreUnlockedAroundTargetRound() {
        val random = Random(3)
        // Alle 14 Modi: Mindestabstand 2 -> Runde 1, 3, ..., 27
        repeat(100) { assertEquals(27, unlockRounds(14, random).last()) }
        // Mittlere Anzahl Modi: fertig rund um Runde 25
        for (count in 6..13) {
            val lasts = (1..200).map { unlockRounds(count, random).last() }
            assertTrue("$count Modi: spätestens Runde ${lasts.max()}", lasts.max() <= 27)
            assertEquals("$count Modi", 25.0, lasts.average(), 1.5)
        }
        // Wenige Modi: Höchstabstand 5 -> früher fertig
        assertEquals(listOf(1, 6, 11), unlockRounds(3, random))
    }
}
