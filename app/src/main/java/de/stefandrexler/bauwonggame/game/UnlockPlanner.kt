package de.stefandrexler.bauwonggame.game

import kotlin.math.floor
import kotlin.random.Random

/**
 * Reihenfolge und Tempo für das langsame Hinzufügen von Spielmodi. Reine Rechenlogik ohne
 * Android-Abhängigkeiten, damit sie sich testen lässt.
 */
object UnlockPlanner {

    /**
     * Mischt die Modi grob gestuft: Jeder Modus bekommt die Nummer seiner Stufe plus einen
     * Zufallswert zwischen 0 und 1 + [overlap] und wird danach sortiert. Innerhalb einer Stufe ist
     * die Reihenfolge damit völlig zufällig; mit [overlap] > 0 kann ein Modus auch mal vor einem
     * aus der vorigen Stufe landen. Bei [overlap] < 1 kommt eine Stufe nie vor allen Modi der
     * vorletzten Stufe.
     */
    fun shuffleTiered(tiers: List<List<String>>, overlap: Double, random: Random = Random.Default): List<String> =
        tiers.flatMapIndexed { tier, modes -> modes.map { it to tier + random.nextDouble() * (1 + overlap) } }
            .sortedBy { it.second }
            .map { it.first }

    /**
     * In welcher Reihenfolge versucht wird, den nächsten Modus freizuschalten: die Modi aus
     * [queue], die gerade möglich sind ([possible]). Modi aus [preferred] kommen zuerst
     * (z. B. Stufe 1 für den Startmodus), sonst bleibt die Reihenfolge der Liste erhalten.
     */
    fun unlockOrder(queue: List<String>, possible: Set<String>, preferred: Set<String> = emptySet()): List<String> =
        queue.filter { it in possible }.sortedBy { it !in preferred }

    /**
     * Abstand in Runden bis zur nächsten Freischaltung. Die [remaining] noch fehlenden Modi werden
     * gleichmäßig bis [targetRound] verteilt; der Wunschwert wird zufällig auf- oder abgerundet,
     * so dass es im Schnitt aufgeht, und liegt immer zwischen [minGap] und [maxGap].
     */
    fun nextGap(
        currentRound: Int,
        remaining: Int,
        targetRound: Int,
        minGap: Int,
        maxGap: Int,
        random: Random = Random.Default
    ): Int {
        if (remaining <= 0) return maxGap
        val ideal = (targetRound - currentRound).toDouble() / remaining
        val lower = floor(ideal)
        val gap = if (random.nextDouble() < ideal - lower) lower + 1 else lower
        return gap.toInt().coerceIn(minGap, maxGap)
    }
}
