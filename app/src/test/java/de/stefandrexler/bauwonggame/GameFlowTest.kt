package de.stefandrexler.bauwonggame

import de.stefandrexler.bauwonggame.config.GameConfig
import de.stefandrexler.bauwonggame.game.*
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.model.Settings
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.repo.SettingsRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Spielt ganze Spiele mit der echten [GameEngine] durch. Statt der Spielinhalte werden neutrale
 * Platzhalter eingesetzt (die Inhalte werden in der App aus res/xml geladen).
 */
class GameFlowTest {

    private data class Entry(val round: Int, val mode: String?, val explanation: Boolean)

    private val inputModes = setOf(GameModes.ANONYMOUS_QUESTIONS_INPUT, GameModes.CUSTOM_TASKS_INPUT)
    private val allModes = GameConfig.UNLOCK_TIERS.flatten()
    private fun tierOf(mode: String?) = GameConfig.UNLOCK_TIERS.indexOfFirst { mode in it }

    @Before
    fun setUp() {
        PeopleRepository.replaceAll(
            listOf(
                Person("Spieler 1", Gender.MALE), Person("Spieler 2", Gender.FEMALE),
                Person("Spieler 3", Gender.MALE), Person("Spieler 4", Gender.FEMALE)
            )
        )
        fillPlaceholderContent()
        SettingsRepository.update(Settings())
        GameEngine.reset()
    }

    @Suppress("UNCHECKED_CAST")
    private fun contentList(name: String): MutableList<Any> =
        GameEngine::class.java.getDeclaredField(name).apply { isAccessible = true }.get(GameEngine) as MutableList<Any>

    private fun fillPlaceholderContent() {
        fun fill(name: String, create: (Int) -> Any) {
            contentList(name).apply { clear(); addAll((1..5).map(create)) }
        }
        fill("structuredTruths") { GameEngine.StructuredTruth("Wahrheit $it") }
        fill("structuredDares") { GameEngine.StructuredDare("Pflicht $it") }
        fill("structuredWhoWould") { GameEngine.StructuredWhoWould("Wer würde eher $it") }
        fill("structuredNevers") { GameEngine.StructuredNever("Ich hab noch nie $it") }
        fill("structuredDrinking") { GameEngine.StructuredDrink("Trinkspiel $it") }
        fill("structuredTimed") { GameEngine.StructuredTimed("Aufgabe auf Zeit $it", seconds = 15) }
        fill("structuredGroupTasks") { GameEngine.StructuredTask("Aufgabe $it") }
        fill("structuredRules") { GameEngine.StructuredRule("Regel $it", rounds = 3) }
        fill("structuredSecretVoting") { GameEngine.StructuredSecretVote("Abstimmung $it") }
        fill("structuredSecretPolls") { GameEngine.StructuredSecretPoll("Umfrage $it") }
        fill("structuredEitherOr") { GameEngine.StructuredEitherOr("Option A $it", "Option B $it") }
        fill("structuredEstimates") { GameEngine.StructuredEstimate("Schätzfrage $it", "42") }
        fill("structuredBombs") { GameEngine.StructuredBomb("Bombe $it", 10, 30) }
        fill("structuredChains") {
            GameEngine.StructuredChain(
                listOf(GameEngine.StructuredChainStep("Kette $it, Schritt 1"), GameEngine.StructuredChainStep("Kette $it, Schritt 2", delay = 1))
            )
        }
    }

    private fun modeOf(content: GameContent): String? = when (content) {
        is TruthOrDareExplanation, is TruthOrDareChoice -> GameModes.TRUTH_OR_DARE
        is WhoWouldRatherExplanation, is WouldYouRatherContent -> GameModes.WHO_WOULD_RATHER
        is EitherOrExplanation, is EitherOrContent -> GameModes.EITHER_OR
        is NeverHaveIEverExplanation, is NeverHaveIEverContent -> GameModes.NEVER_HAVE_I_EVER
        is DrinkingGameExplanation, is DrinkingGameContent -> GameModes.DRINKING_GAME
        is TaskExplanation, is TaskContent -> GameModes.TASKS // auch Aufgabenketten
        is TimedTaskExplanation, is TimedTaskContent -> GameModes.TIMED_TASKS
        is RuleExplanation, is RuleContent -> GameModes.RULES
        is BombExplanation, is BombContent -> GameModes.BOMB
        is EstimateExplanation, is EstimateQuestionContent -> GameModes.ESTIMATE
        is SecretVotingExplanation, is SecretVotingPassPhone -> GameModes.SECRET_VOTING
        is SecretPollExplanation, is SecretPollPassPhone -> GameModes.SECRET_POLLS
        is AnonymousQuestionExplanation -> GameModes.ANONYMOUS_QUESTIONS_INPUT
        is CustomTaskExplanation -> GameModes.CUSTOM_TASKS_INPUT
        else -> null // z. B. "Regel beendet"
    }

    /** Einmalige Erklärung vor dem ersten Inhalt eines Modus (nicht der Start der Eingabe-Runden). */
    private fun isExplanation(content: GameContent) = when (content) {
        is TruthOrDareExplanation, is WhoWouldRatherExplanation, is EitherOrExplanation,
        is NeverHaveIEverExplanation, is DrinkingGameExplanation, is TaskExplanation,
        is TimedTaskExplanation, is RuleExplanation, is BombExplanation, is EstimateExplanation,
        is SecretVotingExplanation, is SecretPollExplanation -> true
        else -> false
    }

    /** Spielt [rounds] Runden wie in der App: Erklärung bestätigen, bei Wahrheit oder Pflicht wählen. */
    private fun play(rounds: Int, firstRound: Int = 1): List<Entry> = (firstRound until firstRound + rounds).map { round ->
        val content = GameEngine.nextContent()
        assertNotNull("Runde $round: kein Inhalt", content)
        val shown = (content as? TruthOrDareExplanation)?.getNextContent?.invoke() ?: content!!
        if (shown is TruthOrDareChoice) {
            if (shown.canSelectTruth() && Math.random() < 0.5) shown.onTruthSelected() else shown.onDareSelected()
        }
        Entry(round, modeOf(content!!), isExplanation(content))
    }

    private fun protocol(entries: List<Entry>) =
        entries.joinToString("\n") { "Runde ${it.round}: ${it.mode ?: "-"}${if (it.explanation) " (Erklärung)" else ""}" }

    private fun firstAppearances(entries: List<Entry>): List<Entry> =
        entries.filter { it.mode != null }.distinctBy { it.mode }

    /** Jeder Modus hat genau beim ersten Auftritt seine Erklärung, danach nie wieder. */
    private fun assertExplainedOnceAtFirstAppearance(entries: List<Entry>) {
        val log = protocol(entries)
        for ((mode, appearances) in entries.filter { it.mode != null && it.mode !in inputModes }.groupBy { it.mode }) {
            assertTrue("$mode: erster Auftritt ohne Erklärung\n$log", appearances.first().explanation)
            assertTrue("$mode: Erklärung mehrfach\n$log", appearances.drop(1).none { it.explanation })
        }
    }

    @Test
    fun progressiveModeAddsModesOneByOneInRandomTieredOrder() {
        val startModes = mutableSetOf<String?>()
        val orders = mutableSetOf<List<String?>>()
        repeat(40) {
            GameEngine.reset()
            val entries = play(60)
            val log = protocol(entries)
            val first = firstAppearances(entries)

            // Start: Erklärung eines Modus aus Stufe 1
            assertTrue("Start ohne Erklärung\n$log", entries.first().explanation)
            assertEquals("Start nicht aus Stufe 1\n$log", 0, tierOf(entries.first().mode))
            startModes += entries.first().mode
            orders += first.map { it.mode }

            assertExplainedOnceAtFirstAppearance(entries)

            // Neue Modi kommen einzeln, mit mindestens UNLOCK_GAP_MIN Runden Abstand
            first.zipWithNext().forEach { (a, b) ->
                assertTrue("${b.mode} nur ${b.round - a.round} Runden nach ${a.mode}\n$log", b.round - a.round >= GameConfig.UNLOCK_GAP_MIN)
            }

            // Alle Modi sind dabei - Ziel Runde 25 (mit Mindestabstand 27), plus wenige Runden
            // Verzögerung durch "Regel beendet" und Kettenschritte
            assertEquals("nicht alle Modi freigeschaltet\n$log", allModes.toSet(), first.map { it.mode }.toSet())
            assertTrue("letzter neuer Modus erst in Runde ${first.last().round}\n$log", first.last().round <= 35)
        }
        assertTrue("Startmodus soll zufällig sein: $startModes", startModes.size >= 3)
        assertTrue("Reihenfolge soll zufällig sein", orders.size >= 35)
    }

    @Test
    fun withoutProgressiveModeAllModesAtOnceWithoutExplanations() {
        SettingsRepository.update(Settings(enableProgressiveMode = false))
        val startModes = mutableSetOf<String?>()
        repeat(40) {
            GameEngine.reset()
            val entries = play(60)
            val log = protocol(entries)
            startModes += entries.first().mode

            assertTrue("Erklärung trotz ausgeschaltetem langsamen Hinzufügen\n$log", entries.none { it.explanation })
            for (mode in inputModes) {
                val rounds = entries.filter { it.mode == mode }.map { it.round }
                rounds.firstOrNull()?.let { assertTrue("$mode schon in Runde $it\n$log", it >= GameConfig.INPUT_FIRST_ROUND) }
                rounds.zipWithNext().forEach { (a, b) -> assertTrue("$mode zu schnell wiederholt\n$log", b - a >= GameConfig.INPUT_COOLDOWN_ROUNDS) }
            }
            // Gleich zu Beginn kommen schon verschiedene Modi
            assertTrue("in den ersten 10 Runden zu wenige Modi\n$log", entries.take(10).mapNotNull { it.mode }.toSet().size >= 3)
        }
        assertTrue("Startmodus soll zufällig sein: $startModes", startModes.size >= 3)
    }

    @Test
    fun withoutTruthOrDareTheGameStillStarts() {
        SettingsRepository.update(Settings(enableTruthOrDare = false))
        repeat(20) {
            GameEngine.reset()
            val entries = play(40)
            assertEquals(protocol(entries), 0, tierOf(entries.first().mode))
            assertFalse(entries.any { it.mode == GameModes.TRUTH_OR_DARE })
        }
    }

    @Test
    fun modeEnabledMidGameComesLaterWithExplanation() {
        SettingsRepository.update(Settings(enableBomb = false))
        val before = play(30)
        assertFalse(protocol(before), before.any { it.mode == GameModes.BOMB })

        SettingsRepository.update(Settings())
        val after = play(30, firstRound = 31)
        val entries = before + after
        assertTrue(protocol(entries), after.any { it.mode == GameModes.BOMB })
        assertExplainedOnceAtFirstAppearance(entries)
    }

    @Test
    fun savedGameKeepsItsProgress() {
        val before = play(10)
        val saved = GameEngine.savedState.value!!

        GameEngine.reset()
        GameEngine.restoreState(saved)
        val entries = before + play(50, firstRound = 11)
        // Nach dem Laden geht es mit den fehlenden Modi weiter: schon erklärte Modi werden nicht
        // erneut erklärt, und neue Modi kommen weiter einzeln mit Mindestabstand
        assertExplainedOnceAtFirstAppearance(entries)
        assertEquals(protocol(entries), allModes.toSet(), firstAppearances(entries).map { it.mode }.toSet())
        firstAppearances(entries).zipWithNext().forEach { (a, b) ->
            assertTrue(protocol(entries), b.round - a.round >= GameConfig.UNLOCK_GAP_MIN)
        }
    }

    @Test
    fun savedGameFromOlderVersionIsContinued() {
        val before = play(10)
        val legacy = JSONObject(GameEngine.savedState.value!!).apply {
            remove("unlockQueue")
            remove("unlockedModes")
            remove("nextUnlockRound")
        }.toString()

        GameEngine.reset()
        GameEngine.restoreState(legacy)
        val entries = before + play(50, firstRound = 11)
        assertExplainedOnceAtFirstAppearance(entries)
        assertEquals(protocol(entries), allModes.toSet(), firstAppearances(entries).map { it.mode }.toSet())
    }
}
