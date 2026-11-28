package de.stefandrexler.bauwonggame.config

import de.stefandrexler.bauwonggame.game.GameModes

/**
 * Zentrale Konfiguration für alle Spiel-Parameter
 */
object GameConfig {

    // ==================== Langsames Hinzufügen von Modi ====================
    // Ist die Einstellung an, kommen die Modi in grob gestufter, zufälliger Reihenfolge nach und
    // nach dazu. Jeder neue Modus wird in seiner Freischalt-Runde sicher gezeigt (mit Erklärung).

    /**
     * Stufen für die Reihenfolge: einfache Modi eher früh, aufwendige eher spät. Der Startmodus
     * kommt immer aus der ersten Stufe (sofern dort einer aktiviert ist). Aufgabenketten werden
     * zusammen mit den Aufgaben freigeschaltet.
     */
    val UNLOCK_TIERS: List<List<String>> = listOf(
        listOf(
            GameModes.TRUTH_OR_DARE, GameModes.WHO_WOULD_RATHER, GameModes.EITHER_OR,
            GameModes.NEVER_HAVE_I_EVER, GameModes.DRINKING_GAME
        ),
        listOf(GameModes.TASKS, GameModes.TIMED_TASKS, GameModes.RULES, GameModes.BOMB, GameModes.ESTIMATE),
        listOf(
            GameModes.SECRET_VOTING, GameModes.SECRET_POLLS,
            GameModes.ANONYMOUS_QUESTIONS_INPUT, GameModes.CUSTOM_TASKS_INPUT
        )
    )

    /** Wie stark sich benachbarte Stufen beim Mischen überlappen (0 = streng nacheinander) */
    const val UNLOCK_TIER_OVERLAP = 0.5

    /** Bis zu dieser Runde sollen alle aktivierten Modi freigeschaltet sein */
    const val UNLOCK_TARGET_ROUND = 25

    /** Mindestabstand in Runden zwischen zwei neuen Modi */
    const val UNLOCK_GAP_MIN = 2

    /** Höchstabstand in Runden zwischen zwei neuen Modi */
    const val UNLOCK_GAP_MAX = 5

    // ==================== Eingabe-Runden (Anonyme Fragen, Eigene Aufgaben) ====================

    /** Ab welcher Runde die erste Eingabe-Runde kommen kann, wenn alle Modi sofort aktiv sind */
    const val INPUT_FIRST_ROUND = 5

    /** Mindestanzahl Runden zwischen zwei Eingabe-Runden derselben Art */
    const val INPUT_COOLDOWN_ROUNDS = 22


    // ==================== Wahrscheinlichkeiten (0.0 - 1.0) ====================
    // Höherer Wert = häufiger ausgewählt
    // Die Werte sind relativ zueinander (werden normalisiert)

    /** Wahrscheinlichkeit für "Wahrheit oder Pflicht" */
    const val WEIGHT_TRUTH_OR_DARE = 0.7

    /** Wahrscheinlichkeit für "Wer würde eher" */
    const val WEIGHT_WHO_WOULD_RATHER = 0.4

    /** Wahrscheinlichkeit für "Ich hab noch nie" */
    const val WEIGHT_NEVER_HAVE_I_EVER = 0.4

    /** Wahrscheinlichkeit für "Trinkspiel" */
    const val WEIGHT_DRINKING_GAME = 0.3

    /** Wahrscheinlichkeit für "Aufgaben" */
    const val WEIGHT_TASKS = 0.3

    /** Wahrscheinlichkeit für "Zeitaufgaben" */
    const val WEIGHT_TIMED_TASKS = 0.12

    /** Wahrscheinlichkeit für den Start einer "Aufgabenkette" (Folgeschritte kommen automatisch) */
    const val WEIGHT_TASK_CHAINS = 0.2

    /** Wahrscheinlichkeit für "Regeln" */
    const val WEIGHT_RULES = 0.12

    /** Wahrscheinlichkeit für "Geheime Abstimmung" */
    const val WEIGHT_SECRET_VOTING = 0.15

    /** Wahrscheinlichkeit für "Geheime Umfrage" */
    const val WEIGHT_SECRET_POLLS = 0.15

    /** Wahrscheinlichkeit für "Würdest du lieber" */
    const val WEIGHT_EITHER_OR = 0.3

    /** Wahrscheinlichkeit für "Bombe" (sehr selten) */
    const val WEIGHT_BOMB = 0.08

    /** Wahrscheinlichkeit für "Schätzfrage" (sehr selten) */
    const val WEIGHT_ESTIMATE = 0.07

    /** Mindestanzahl Runden zwischen zwei Auftritten von Bombe bzw. Schätzfrage */
    const val RARE_MODE_COOLDOWN_ROUNDS = 15

    /** Wahrscheinlichkeit für "Anonyme Fragen Input" (wenn verfügbar) */
    const val WEIGHT_ANONYMOUS_QUESTIONS_INPUT = 0.06

    /** Wahrscheinlichkeit für "Eigene Aufgaben Input" (wenn verfügbar) */
    const val WEIGHT_CUSTOM_TASKS_INPUT = 0.06

    // ==================== Eigene-Tasks ====================

    /** Wahrscheinlichkeit dass eigene Aufgaben/Fragen statt App-Inhalte verwendet werden */
    const val WEIGHT_USER_CONTENT = 0.7

    // ==================== Regeln ====================

    /** Wie viele Runden eine Regel gilt, wenn im Inhalt keine (oder 0) Runden angegeben sind */
    const val DEFAULT_RULE_ROUNDS = 5

    // ==================== Bombe ====================

    /** Standard-Mindestzeit der Bombe in Sekunden, wenn im Inhalt keine angegeben ist */
    const val BOMB_MIN_SECONDS = 10

    /** Standard-Höchstzeit der Bombe in Sekunden, wenn im Inhalt keine angegeben ist */
    const val BOMB_MAX_SECONDS = 30

    /** Letzter Anteil der Zeit, in dem der Puls schneller wird (0.0 = nie beschleunigen) */
    const val BOMB_ACCELERATE_FRACTION = 0.25


    /** Wahrscheinlichkeit für "Zeitaufgaben" */
    const val DARE_TIMED_PROBABILITY = 0.3
}

