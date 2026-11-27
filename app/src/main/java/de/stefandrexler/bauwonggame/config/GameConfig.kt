package de.stefandrexler.bauwonggame.config

/**
 * Zentrale Konfiguration für alle Spiel-Parameter
 */
object GameConfig {

    // ==================== Runden-Aktivierung ====================

    /** Ab welcher Runde "Wer würde eher" verfügbar wird */
    const val ROUND_WHO_WOULD_RATHER = 3

    /** Ab welcher Runde "Ich hab noch nie" verfügbar wird */
    const val ROUND_NEVER_HAVE_I_EVER = 6

    /** Ab welcher Runde "Trinkspiele" verfügbar werden */
    const val ROUND_DRINKING_GAME = 9

    /** Ab welcher Runde "Aufgaben" verfügbar werden */
    const val ROUND_TASKS = 12

    /** Ab welcher Runde "Zeitaufgaben" verfügbar werden */
    const val ROUND_TIMED_TASKS = 12

    /** Ab welcher Runde "Aufgabenketten" verfügbar werden */
    const val ROUND_TASK_CHAINS = 12

    /** Ab welcher Runde "Regeln" verfügbar werden */
    const val ROUND_RULES = 15

    /** Ab welcher Runde "Geheime Abstimmung" verfügbar wird */
    const val ROUND_SECRET_VOTING = 18

    /** Ab welcher Runde "Geheime Umfrage" verfügbar wird */
    const val ROUND_SECRET_POLLS = 20

    /** Ab welcher Runde "Würdest du lieber" verfügbar wird */
    const val ROUND_EITHER_OR = 4

    /** Ab welcher Runde "Bombe" verfügbar wird */
    const val ROUND_BOMB = 15

    /** Ab welcher Runde "Schätzfrage" verfügbar wird */
    const val ROUND_ESTIMATE = 20

    /** Ab welcher Runde "Anonyme Fragen" eingeben aktiviert wird (nur einmalig) */
    const val ROUND_ANONYMOUS_QUESTIONS_INPUT = 22

    /** Ab welcher Runde "Eigene Aufgaben" eingeben aktiviert wird (nur einmalig) */
    const val ROUND_CUSTOM_TASKS_INPUT = 22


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

