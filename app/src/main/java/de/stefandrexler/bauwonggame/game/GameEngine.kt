package de.stefandrexler.bauwonggame.game

import android.content.Context
import de.stefandrexler.bauwonggame.R
import de.stefandrexler.bauwonggame.config.GameConfig
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.model.Settings
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.repo.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

/**
 * Central game logic: loads structured content (from res/xml and legacy arrays), provides
 * selection algorithms and returns GameContent instances. UI code should only call the
 * public methods of this object (init/reset/nextContent/pickTruthForPerson/pickDareForPerson).
 */
object GameEngine {
    private lateinit var appContext: Context
    private var contentLoaded = false

    // Kennung der geladenen Inhalte - ändern sich die Inhalte, passen gespeicherte Indizes nicht mehr
    private var contentFingerprint = 0

    // Callback für Toast-Benachrichtigungen bei erschöpften Kategorien
    var onCategoryExhausted: ((String) -> Unit)? = null

    private val _savedState = MutableStateFlow<String?>(null)

    /** Serialisierter Spielstand nach jeder Änderung; wird von AppStorage dauerhaft gespeichert. */
    val savedState: StateFlow<String?> = _savedState.asStateFlow()

    /**
     * Die zuletzt angezeigte Karte. Beim Zurückkehren ins Spiel (z. B. "Spiel fortsetzen" oder nach
     * dem Drehen des Handys) wird sie erneut angezeigt, statt eine neue Runde zu ziehen.
     * Jede neue Karte ist zugleich der Zeitpunkt, an dem der Spielstand gespeichert wird.
     * (Die Karte selbst wird nicht gespeichert - nach einem App-Neustart kommt eine neue.)
     */
    var currentContent: GameContent? = null
        set(value) {
            field = value
            publishState()
        }

    // usage tracking to avoid repeats until exhaustion
    private val usedTruths = mutableSetOf<Int>()
    private val usedDares = mutableSetOf<Int>()
    private val usedWhoWould = mutableSetOf<Int>()
    private val usedNevers = mutableSetOf<Int>()
    private val usedDrinks = mutableSetOf<Int>()
    private val usedTasks = mutableSetOf<Int>()
    private val usedTimedTasks = mutableSetOf<Int>()
    private val usedTimedDares = mutableSetOf<Int>()
    private val usedRules = mutableSetOf<Int>()
    private val usedSecretVoting = mutableSetOf<Int>()
    private val usedSecretPolls = mutableSetOf<Int>()
    private val usedEitherOr = mutableSetOf<Int>()
    private val usedEstimates = mutableSetOf<Int>()
    private val usedBombs = mutableSetOf<Int>()
    private val usedChains = mutableSetOf<Int>()

    // Für das Speichern: Name -> Menge der benutzten Indizes
    private val usedSets: Map<String, MutableSet<Int>> = mapOf(
        "truths" to usedTruths,
        "dares" to usedDares,
        "whoWould" to usedWhoWould,
        "nevers" to usedNevers,
        "drinks" to usedDrinks,
        "tasks" to usedTasks,
        "timedTasks" to usedTimedTasks,
        "timedDares" to usedTimedDares,
        "rules" to usedRules,
        "secretVoting" to usedSecretVoting,
        "secretPolls" to usedSecretPolls,
        "eitherOr" to usedEitherOr,
        "estimates" to usedEstimates,
        "bombs" to usedBombs,
        "chains" to usedChains,
    )

    // Noch ausstehende Schritte einer laufenden Aufgabenkette (Texte sind bereits aufgelöst)
    private data class PendingChainStep(
        val text: String,
        val seconds: Int,
        val penaltyShots: Int,
        val penaltyRemove: Int,
        val dueRound: Int,
        val playerName: String? = null
    )
    private val pendingChainSteps = mutableListOf<PendingChainStep>()

    // Runde des letzten Auftritts der seltenen Modi (für die Abklingzeit)
    private var lastBombRound = Int.MIN_VALUE / 2
    private var lastEstimateRound = Int.MIN_VALUE / 2

    // Zuletzt ausgeloster Modus - derselbe Modus kommt nicht zweimal direkt hintereinander
    private var lastMode: String? = null

    // Fairer Spielerwechsel: jeder ist einmal dran, bevor jemand zum zweiten Mal drankommt
    private val playersThisCycle = mutableSetOf<Person>()
    private var lastPlayer: Person? = null

    // Anonyme Fragen die während des Spiels gestellt werden
    private val pendingAnonymousQuestions = mutableListOf<AnonymousQuestion>()

    // Custom Tasks die während des Spiels angezeigt werden
    private val pendingCustomTasks = mutableListOf<String>()

    // Tracking für wiederkehrende Input-Runden
    private var lastAnonymousQuestionsInputRound = 0
    private var lastCustomTasksInputRound = 0

    // Speichert den aktuellen Spielstand
    private var currentRound = 0

    fun hasActiveGame(): Boolean = currentRound > 0
    private val shownExplanations = mutableSetOf<String>()

    // Langsames Hinzufügen von Modi: noch nicht freigeschaltete Modi in der Reihenfolge, in der sie
    // dazukommen, die bereits freigeschalteten und die Runde, ab der der nächste neue Modus kommt.
    // Die Liste enthält auch deaktivierte Modi, damit sie nach dem Einschalten an ihrer Stelle kommen.
    private val unlockQueue: MutableList<String> = newUnlockQueue().toMutableList()
    private val unlockedModes = mutableSetOf<String>()
    private var nextUnlockRound = 1

    // rule tracking
    private var currentRule: String? = null
    private var ruleRoundsRemaining = 0

    // Truth/Dare choice tracking (max 3 in a row)
    private val playerTruthDareStreak = mutableMapOf<String, TruthDareStreak>()

    data class TruthDareStreak(
        var consecutiveTruths: Int = 0,
        var consecutiveDares: Int = 0
    )

    fun canSelectTruth(player: Person?): Boolean {
        if (player == null) return true
        val streak = playerTruthDareStreak.getOrPut(player.name) { TruthDareStreak() }
        return streak.consecutiveTruths < 3
    }

    fun canSelectDare(player: Person?): Boolean {
        if (player == null) return true
        val streak = playerTruthDareStreak.getOrPut(player.name) { TruthDareStreak() }
        return streak.consecutiveDares < 3
    }

    private fun recordTruthChoice(player: Person?) {
        if (player == null) return
        val streak = playerTruthDareStreak.getOrPut(player.name) { TruthDareStreak() }
        streak.consecutiveTruths++
        streak.consecutiveDares = 0
    }

    private fun recordDareChoice(player: Person?) {
        if (player == null) return
        val streak = playerTruthDareStreak.getOrPut(player.name) { TruthDareStreak() }
        streak.consecutiveDares++
        streak.consecutiveTruths = 0
    }

    // structured content caches
    private val structuredTruths = mutableListOf<StructuredTruth>()
    private val structuredDares = mutableListOf<StructuredDare>()
    private val structuredWhoWould = mutableListOf<StructuredWhoWould>()
    private val structuredNevers = mutableListOf<StructuredNever>()
    private val structuredDrinking = mutableListOf<StructuredDrink>()
    private val structuredTimed = mutableListOf<StructuredTimed>()
    private val structuredGroupTasks = mutableListOf<StructuredTask>()
    private val structuredTimedDares = mutableListOf<StructuredTimedDare>()
    private val structuredRules = mutableListOf<StructuredRule>()
    private val structuredSecretVoting = mutableListOf<StructuredSecretVote>()
    private val structuredSecretPolls = mutableListOf<StructuredSecretPoll>()
    private val structuredEitherOr = mutableListOf<StructuredEitherOr>()
    private val structuredEstimates = mutableListOf<StructuredEstimate>()
    private val structuredBombs = mutableListOf<StructuredBomb>()
    private val structuredChains = mutableListOf<StructuredChain>()

    // gender: null = alle, "m" = nur männlich, "w" = nur weiblich
    // category: 0 = funny (lustig), 1 = intimate (intim), 2 = adult (nicht jugendfrei)
    data class StructuredTruth(val text: String, val altShots: Int = 0, val altRemoveCount: Int = 0, val gender: String? = null, val category: Int? = null)
    data class StructuredDare(val text: String, val altShots: Int = 0, val altRemoveCount: Int = 0, val gender: String? = null, val category: Int? = null)
    data class StructuredWhoWould(val text: String, val loserShots: Int = 1, val category: Int? = null)
    data class StructuredNever(val text: String, val shots: Int = 1, val category: Int? = null)
    data class StructuredDrink(val text: String, val shots: Int = 0, val category: Int? = null)
    data class StructuredTimed(val text: String, val seconds: Int = 15, val penaltyShots: Int = 0, val penaltyRemove: Int = 0, val category: Int? = null)
    data class StructuredTimedDare(val text: String, val seconds: Int = 15, val altShots: Int = 0, val altRemoveCount: Int = 0, val gender: String? = null, val category: Int? = null)
    data class StructuredTask(val text: String, val penaltyShots: Int = 0, val penaltyRemove: Int = 0, val category: Int? = null)
    data class StructuredRule(val text: String, val rounds: Int = 0, val category: Int? = null)
    data class StructuredSecretVote(val question: String, val penaltyShots: Int = 0, val penaltyRemove: Int = 0, val category: Int? = null)
    data class StructuredSecretPoll(val question: String, val category: Int? = null)
    data class StructuredEitherOr(val optionA: String, val optionB: String, val loser: EitherOrLoser = EitherOrLoser.MINORITY, val shots: Int = 0, val remove: Int = 0, val category: Int? = null)
    data class StructuredEstimate(val question: String, val answer: String, val unit: String = "", val shots: Int = 0, val remove: Int = 0, val category: Int? = null)
    data class StructuredBomb(val task: String, val minSeconds: Int, val maxSeconds: Int, val shots: Int = 0, val remove: Int = 0, val category: Int? = null)

    /** Ein Schritt einer Aufgabenkette. seconds > 0 = Aufgabe auf Zeit; delay = Runden dazwischen (0 = direkt danach). */
    data class StructuredChainStep(val text: String, val seconds: Int = 0, val penaltyShots: Int = 0, val penaltyRemove: Int = 0, val delay: Int = 0)
    data class StructuredChain(val steps: List<StructuredChainStep>, val category: Int? = null)

    fun init(context: Context) {
        // Nur einmal laden - sonst würden die Inhalte bei jedem Betreten des Spiels erneut angehängt
        if (contentLoaded) return
        appContext = context.applicationContext
        loadStructuredContent()
        contentFingerprint = listOf(
            structuredTruths, structuredDares, structuredWhoWould, structuredNevers, structuredDrinking,
            structuredTimed, structuredGroupTasks, structuredTimedDares, structuredRules,
            structuredSecretVoting, structuredSecretPolls, structuredEitherOr, structuredEstimates, structuredBombs,
            structuredChains
        ).toString().hashCode()
        contentLoaded = true
    }

    /** Load structured content from res/xml/game_content_structured.xml. If parsing fails or
     * lists remain empty, fall back to legacy string-array resources. */
    private fun loadStructuredContent() {

        val parser = appContext.resources.getXml(R.xml.game_content_structured)
        var eventType = parser.eventType
        var lastContainerTag: String? = null

        // Aufgabenkette, die gerade eingelesen wird
        var chainSteps: MutableList<StructuredChainStep>? = null
        var chainCategory: Int? = null

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.END_TAG -> {
                    if (parser.name == "chain") {
                        chainSteps?.takeIf { it.isNotEmpty() }?.let { structuredChains.add(StructuredChain(it.toList(), chainCategory)) }
                        chainSteps = null
                    }
                }
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    when (tag) {
                        "chain" -> {
                            chainCategory = parser.getAttributeValue(null, "category")?.toIntOrNull()
                            chainSteps = mutableListOf()
                        }
                        "step" -> {
                            val seconds = parser.getAttributeValue(null, "seconds")?.toIntOrNull() ?: 0
                            val penaltyShots = parser.getAttributeValue(null, "penaltyShots")?.toIntOrNull() ?: 0
                            val penaltyRemove = parser.getAttributeValue(null, "penaltyRemove")?.toIntOrNull() ?: 0
                            val delay = parser.getAttributeValue(null, "delay")?.toIntOrNull() ?: 0
                            val text = parser.nextText().trim()
                            if (text.isNotEmpty()) {
                                chainSteps?.add(StructuredChainStep(text, seconds, penaltyShots, penaltyRemove, delay.coerceAtLeast(0)))
                            }
                        }
                        "truths", "dares", "whoWould", "nevers", "drinkingGames", "timedTasks", "timedDares", "groupTasks", "rules", "secretVoting", "secretPolls", "wouldYouRather", "estimates", "bombs" -> {
                            lastContainerTag = tag
                        }
                        "question" -> {
                            val altShots = parser.getAttributeValue(null, "altShots")?.toIntOrNull() ?: 0
                            val altRemove = parser.getAttributeValue(null, "altRemove")?.toIntOrNull() ?: 0
                            val gender = parser.getAttributeValue(null, "gender") // null, "m" oder "w"
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull() // 0, 1, 2
                            val text = parser.nextText().trim()
                            structuredTruths.add(StructuredTruth(text, altShots, altRemove, gender, category))
                        }
                        "dare" -> {
                            val altShots = parser.getAttributeValue(null, "altShots")?.toIntOrNull() ?: 0
                            val altRemove = parser.getAttributeValue(null, "altRemove")?.toIntOrNull() ?: 0
                            val gender = parser.getAttributeValue(null, "gender") // null, "m" oder "w"
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull() // 0, 1, 2
                            val text = parser.nextText().trim()
                            structuredDares.add(StructuredDare(text, altShots, altRemove, gender, category))
                        }
                        "timedDare" -> {
                            val seconds = parser.getAttributeValue(null, "seconds")?.toIntOrNull() ?: 30
                            val altShots = parser.getAttributeValue(null, "altShots")?.toIntOrNull() ?: 0
                            val altRemove = parser.getAttributeValue(null, "altRemove")?.toIntOrNull() ?: 0
                            val gender = parser.getAttributeValue(null, "gender") // null, "m" oder "w"
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull() // 0, 1, 2
                            val text = parser.nextText().trim()
                            structuredTimedDares.add(StructuredTimedDare(text, seconds, altShots, altRemove, gender, category))
                        }
                        "item" -> {
                            when (lastContainerTag) {
                                "whoWould" -> {
                                    val loserShots = parser.getAttributeValue(null, "loserShots")?.toIntOrNull() ?: 1
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    structuredWhoWould.add(StructuredWhoWould(text, loserShots, category))
                                }
                                "nevers" -> {
                                    val shots = parser.getAttributeValue(null, "shots")?.toIntOrNull() ?: 1
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    structuredNevers.add(StructuredNever(text, shots, category))
                                }
                                "drinkingGames" -> {
                                    val shots = parser.getAttributeValue(null, "shots")?.toIntOrNull() ?: 0
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    structuredDrinking.add(StructuredDrink(text, shots, category))
                                }
                                "groupTasks" -> {
                                    val penaltyShots = parser.getAttributeValue(null, "penaltyShots")?.toIntOrNull() ?: 0
                                    val penaltyRemove = parser.getAttributeValue(null, "penaltyRemove")?.toIntOrNull() ?: 0
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    structuredGroupTasks.add(StructuredTask(text, penaltyShots, penaltyRemove, category))
                                }
                                "wouldYouRather" -> {
                                    val optionA = parser.getAttributeValue(null, "optionA")?.trim().orEmpty()
                                    val optionB = parser.getAttributeValue(null, "optionB")?.trim().orEmpty()
                                    val loser = if (parser.getAttributeValue(null, "loser").equals("majority", ignoreCase = true)) {
                                        EitherOrLoser.MAJORITY
                                    } else {
                                        EitherOrLoser.MINORITY
                                    }
                                    val shots = parser.getAttributeValue(null, "shots")?.toIntOrNull() ?: 0
                                    val remove = parser.getAttributeValue(null, "remove")?.toIntOrNull() ?: 0
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    parser.nextText() // Element ist leer - Inhalt steht in den Attributen
                                    if (optionA.isNotEmpty() && optionB.isNotEmpty()) {
                                        structuredEitherOr.add(StructuredEitherOr(optionA, optionB, loser, shots, remove, category))
                                    }
                                }
                                "estimates" -> {
                                    val answer = parser.getAttributeValue(null, "answer")?.trim().orEmpty()
                                    val unit = parser.getAttributeValue(null, "unit")?.trim().orEmpty()
                                    val shots = parser.getAttributeValue(null, "shots")?.toIntOrNull() ?: 0
                                    val remove = parser.getAttributeValue(null, "remove")?.toIntOrNull() ?: 0
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    if (text.isNotEmpty() && answer.isNotEmpty()) {
                                        structuredEstimates.add(StructuredEstimate(text, answer, unit, shots, remove, category))
                                    }
                                }
                                "bombs" -> {
                                    val minSeconds = parser.getAttributeValue(null, "minSeconds")?.toIntOrNull() ?: GameConfig.BOMB_MIN_SECONDS
                                    val maxSeconds = parser.getAttributeValue(null, "maxSeconds")?.toIntOrNull() ?: GameConfig.BOMB_MAX_SECONDS
                                    val shots = parser.getAttributeValue(null, "shots")?.toIntOrNull() ?: 0
                                    val remove = parser.getAttributeValue(null, "remove")?.toIntOrNull() ?: 0
                                    val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                                    val text = parser.nextText().trim()
                                    if (text.isNotEmpty()) {
                                        structuredBombs.add(StructuredBomb(text, minSeconds, maxSeconds, shots, remove, category))
                                    }
                                }
                            }
                        }
                        "timed" -> {
                            val seconds = parser.getAttributeValue(null, "seconds")?.toIntOrNull() ?: 15
                            val penaltyShots = parser.getAttributeValue(null, "penaltyShots")?.toIntOrNull() ?: 0
                            val penaltyRemove = parser.getAttributeValue(null, "penaltyRemove")?.toIntOrNull() ?: 0
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                            val text = parser.nextText().trim()
                            structuredTimed.add(StructuredTimed(text, seconds, penaltyShots, penaltyRemove, category))
                        }
                        "rule" -> {
                            val rounds = parser.getAttributeValue(null, "rounds")?.toIntOrNull() ?: 0
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                            val text = parser.nextText().trim()
                            structuredRules.add(StructuredRule(text, rounds, category))
                        }
                        "vote" -> {
                            val penaltyShots = parser.getAttributeValue(null, "penaltyShots")?.toIntOrNull() ?: 0
                            val penaltyRemove = parser.getAttributeValue(null, "penaltyRemove")?.toIntOrNull() ?: 0
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                            val text = parser.nextText().trim()
                            structuredSecretVoting.add(StructuredSecretVote(text, penaltyShots, penaltyRemove, category))
                        }
                        "poll" -> {
                            val category = parser.getAttributeValue(null, "category")?.toIntOrNull()
                            val text = parser.nextText().trim()
                            structuredSecretPolls.add(StructuredSecretPoll(text, category))
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        parser.close()

    }

    fun reset() {
        usedTruths.clear()
        usedDares.clear()
        usedWhoWould.clear()
        usedNevers.clear()
        usedDrinks.clear()
        usedTasks.clear()
        usedTimedTasks.clear()
        usedTimedDares.clear()
        usedRules.clear()
        usedSecretVoting.clear()
        usedSecretPolls.clear()
        usedEitherOr.clear()
        usedEstimates.clear()
        usedBombs.clear()
        usedChains.clear()
        pendingChainSteps.clear()
        lastBombRound = Int.MIN_VALUE / 2
        lastEstimateRound = Int.MIN_VALUE / 2
        lastMode = null
        playersThisCycle.clear()
        lastPlayer = null
        playerTruthDareStreak.clear()
        shownExplanations.clear()
        pendingAnonymousQuestions.clear()
        pendingCustomTasks.clear()
        currentRule = null
        ruleRoundsRemaining = 0
        currentRound = 0
        lastAnonymousQuestionsInputRound = 0
        lastCustomTasksInputRound = 0
        unlockQueue.clear()
        unlockQueue.addAll(newUnlockQueue())
        unlockedModes.clear()
        nextUnlockRound = 1
        currentContent = null // zuletzt: speichert den zurückgesetzten Stand
    }

    // ==================== Spielstand speichern / laden ====================

    private fun publishState() {
        _savedState.value = exportState()
    }

    private fun exportState(): String = JSONObject().apply {
        put("fingerprint", contentFingerprint)
        put("round", currentRound)
        put("used", JSONObject().apply { usedSets.forEach { (key, set) -> put(key, JSONArray(set.toList())) } })
        put("lastBombRound", lastBombRound)
        put("lastEstimateRound", lastEstimateRound)
        lastMode?.let { put("lastMode", it) }
        put("playersThisCycle", JSONArray().apply { playersThisCycle.forEach { put(personToJson(it)) } })
        lastPlayer?.let { put("lastPlayer", personToJson(it)) }
        put("streaks", JSONObject().apply {
            playerTruthDareStreak.forEach { (name, s) -> put(name, JSONArray(listOf(s.consecutiveTruths, s.consecutiveDares))) }
        })
        put("explanations", JSONArray(shownExplanations.toList()))
        put("anonymousQuestions", JSONArray().apply {
            pendingAnonymousQuestions.forEach { put(JSONObject().put("target", it.targetName).put("question", it.question)) }
        })
        put("customTasks", JSONArray(pendingCustomTasks.toList()))
        put("lastAnonymousInputRound", lastAnonymousQuestionsInputRound)
        put("lastCustomInputRound", lastCustomTasksInputRound)
        put("unlockQueue", JSONArray(unlockQueue.toList()))
        put("unlockedModes", JSONArray(unlockedModes.toList()))
        put("nextUnlockRound", nextUnlockRound)
        currentRule?.let { put("rule", it) }
        put("ruleRoundsRemaining", ruleRoundsRemaining)
        put("chainSteps", JSONArray().apply {
            pendingChainSteps.forEach {
                put(JSONObject()
                    .put("text", it.text)
                    .put("seconds", it.seconds)
                    .put("shots", it.penaltyShots)
                    .put("remove", it.penaltyRemove)
                    .put("due", it.dueRound)
                    .apply { it.playerName?.let { name -> put("player", name) } })
            }
        })
    }.toString()

    /**
     * Stellt einen mit [savedState] gespeicherten Spielstand wieder her. [init] muss vorher
     * aufgerufen worden sein. Haben sich die Inhalte seitdem geändert, werden nur die
     * "bereits gezeigt"-Listen verworfen, der Rest bleibt erhalten.
     */
    fun restoreState(json: String) {
        try {
            val o = JSONObject(json)
            currentRound = o.optInt("round")

            usedSets.values.forEach { it.clear() }
            if (o.optInt("fingerprint") == contentFingerprint) {
                val used = o.optJSONObject("used")
                usedSets.forEach { (key, set) ->
                    used?.optJSONArray(key)?.let { arr -> for (i in 0 until arr.length()) set.add(arr.getInt(i)) }
                }
            }

            lastBombRound = o.optInt("lastBombRound", Int.MIN_VALUE / 2)
            lastEstimateRound = o.optInt("lastEstimateRound", Int.MIN_VALUE / 2)
            lastMode = if (o.has("lastMode")) o.getString("lastMode") else null

            playersThisCycle.clear()
            o.optJSONArray("playersThisCycle")?.let { arr ->
                for (i in 0 until arr.length()) playersThisCycle.add(personFromJson(arr.getJSONObject(i)))
            }
            lastPlayer = o.optJSONObject("lastPlayer")?.let { personFromJson(it) }

            playerTruthDareStreak.clear()
            o.optJSONObject("streaks")?.let { streaks ->
                streaks.keys().forEach { name ->
                    val arr = streaks.getJSONArray(name)
                    playerTruthDareStreak[name] = TruthDareStreak(arr.getInt(0), arr.getInt(1))
                }
            }

            shownExplanations.clear()
            o.optJSONArray("explanations")?.let { arr ->
                for (i in 0 until arr.length()) shownExplanations.add(arr.getString(i))
            }

            pendingAnonymousQuestions.clear()
            o.optJSONArray("anonymousQuestions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val q = arr.getJSONObject(i)
                    pendingAnonymousQuestions.add(AnonymousQuestion(q.getString("target"), q.getString("question")))
                }
            }

            pendingCustomTasks.clear()
            o.optJSONArray("customTasks")?.let { arr ->
                for (i in 0 until arr.length()) pendingCustomTasks.add(arr.getString(i))
            }

            lastAnonymousQuestionsInputRound = o.optInt("lastAnonymousInputRound")
            lastCustomTasksInputRound = o.optInt("lastCustomInputRound")
            currentRule = if (o.has("rule")) o.getString("rule") else null
            ruleRoundsRemaining = o.optInt("ruleRoundsRemaining")

            pendingChainSteps.clear()
            o.optJSONArray("chainSteps")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    pendingChainSteps.add(PendingChainStep(
                        text = s.getString("text"),
                        seconds = s.optInt("seconds"),
                        penaltyShots = s.optInt("shots"),
                        penaltyRemove = s.optInt("remove"),
                        dueRound = s.optInt("due"),
                        playerName = if (s.has("player")) s.getString("player") else null
                    ))
                }
            }

            restoreUnlockState(o)
        } catch (_: JSONException) {
            // Gespeicherter Stand unlesbar - mit einem frischen Spiel beginnen
            reset()
        }
    }

    /**
     * Stellt den Stand des langsamen Hinzufügens wieder her. Muss nach den übrigen Werten laufen,
     * weil Spielstände älterer Versionen daraus abgeleitet werden: Wahrheit oder Pflicht und alle
     * Modi, deren Erklärung schon gezeigt wurde, gelten dann als freigeschaltet.
     */
    private fun restoreUnlockState(o: JSONObject) {
        unlockQueue.clear()
        unlockedModes.clear()
        val queue = o.optJSONArray("unlockQueue")
        if (queue != null) {
            for (i in 0 until queue.length()) unlockQueue.add(queue.getString(i))
            o.optJSONArray("unlockedModes")?.let { arr ->
                for (i in 0 until arr.length()) unlockedModes.add(arr.getString(i))
            }
            nextUnlockRound = o.optInt("nextUnlockRound", currentRound + 1)
        } else {
            if (currentRound > 0) unlockedModes.add(GameModes.TRUTH_OR_DARE)
            shownExplanations.mapNotNullTo(unlockedModes) { LEGACY_EXPLANATION_MODES[it] }
            if (lastAnonymousQuestionsInputRound > 0) unlockedModes.add(GameModes.ANONYMOUS_QUESTIONS_INPUT)
            if (lastCustomTasksInputRound > 0) unlockedModes.add(GameModes.CUSTOM_TASKS_INPUT)
            nextUnlockRound = currentRound + 1
        }
        // Modi, die in keiner der beiden Listen stehen (alter Spielstand oder neuer Modus), hinten anhängen
        unlockQueue.addAll(newUnlockQueue(exclude = unlockQueue.toSet() + unlockedModes))
    }

    /** Erklärungs-Kennung -> Modus, nur für Spielstände älterer Versionen (siehe [restoreUnlockState]) */
    private val LEGACY_EXPLANATION_MODES = mapOf(
        "WhoWouldRather" to GameModes.WHO_WOULD_RATHER,
        "EitherOr" to GameModes.EITHER_OR,
        "NeverHaveIEver" to GameModes.NEVER_HAVE_I_EVER,
        "DrinkingGame" to GameModes.DRINKING_GAME,
        "Task" to GameModes.TASKS,
        "TimedTask" to GameModes.TIMED_TASKS,
        "Rule" to GameModes.RULES,
        "Bomb" to GameModes.BOMB,
        "Estimate" to GameModes.ESTIMATE,
        "SecretVoting" to GameModes.SECRET_VOTING,
        "SecretPoll" to GameModes.SECRET_POLLS,
    )

    /** Neue grob gestufte, zufällige Reihenfolge aller Modi außer [exclude]. */
    private fun newUnlockQueue(exclude: Set<String> = emptySet()): List<String> =
        UnlockPlanner.shuffleTiered(
            GameConfig.UNLOCK_TIERS.map { tier -> tier.filterNot { it in exclude } },
            GameConfig.UNLOCK_TIER_OVERLAP
        )

    private fun personToJson(person: Person): JSONObject =
        JSONObject().put("name", person.name).put("gender", person.gender.name)

    private fun personFromJson(obj: JSONObject): Person =
        Person(
            name = obj.getString("name"),
            gender = Gender.entries.firstOrNull { it.name == obj.optString("gender") } ?: Gender.MALE
        )

    /**
     * Wählt den nächsten Spieler für Wahrheit oder Pflicht: Jeder kommt einmal (in zufälliger
     * Reihenfolge) dran, bevor ein neuer Durchgang beginnt. Auch über die Grenze zweier Durchgänge
     * hinweg kommt niemand zweimal direkt hintereinander dran. Mitten im Spiel hinzugefügte
     * Spieler kommen noch im laufenden Durchgang an die Reihe.
     */
    private fun getNextPlayer(): Person? {
        val allPlayers = PeopleRepository.getAll()
        if (allPlayers.isEmpty()) return null

        val candidates = allPlayers.filterNot { it in playersThisCycle }.ifEmpty {
            playersThisCycle.clear()
            allPlayers
        }
        val player = candidates.filterNot { it == lastPlayer }.ifEmpty { candidates }.random()

        playersThisCycle.add(player)
        lastPlayer = player
        return player
    }

    /** Platzhalter für die feste Hauptperson bzw. den festen Partner (siehe [replacePlaceholders]). */
    private const val FIXED_PLAYER = "%p"
    private const val FIXED_PARTNER = "%q"

    private fun usesFixedPlayers(text: String) = FIXED_PLAYER in text || FIXED_PARTNER in text

    /**
     * Lost die feste Hauptperson (%p) und - falls [needPartner] - einen festen Partner (%q) aus.
     * Der Partner ist nach Möglichkeit vom anderen Geschlecht als die Hauptperson.
     */
    private fun pickFixedPlayers(needPartner: Boolean, exclude: Person? = null): Pair<Person?, Person?> {
        val all = PeopleRepository.getAll()
        val main = all.filter { it != exclude }.ifEmpty { all }.randomOrNull() ?: return null to null
        if (!needPartner) return main to null
        val others = all.filter { it != main && it != exclude }.ifEmpty { all.filter { it != main } }
        val opposite = others.filter {
            (main.gender == Gender.MALE && it.gender == Gender.FEMALE) ||
                (main.gender == Gender.FEMALE && it.gender == Gender.MALE)
        }
        return main to opposite.ifEmpty { others }.randomOrNull()
    }

    /**
     * Ersetzt Platzhalter in Texten:
     * - %p = feste Person: alle Vorkommen bekommen denselben Namen (in Aufgabenketten über alle
     *   Schritte hinweg, siehe [fixedPlayer])
     * - %q = fester Partner von %p, nach Möglichkeit anderen Geschlechts
     * - %s = beliebiger Spieler (außer excludePlayer, %p und %q)
     * - %m = männlicher Spieler
     * - %w = weibliche Spieler
     * - %a = Spieler des anderen Geschlechts (relativ zu excludePlayer, sonst zu %p)
     *
     * Bei mehreren gleichen Platzhaltern (außer %p/%q) werden verschiedene Personen ausgewählt.
     */
    private fun replacePlaceholders(
        text: String,
        excludePlayer: Person? = null,
        fixedPlayer: Person? = null,
        fixedPartner: Person? = null
    ): String {
        // Feste Personen: vorgegeben (z. B. pro Aufgabenkette) oder für diesen Text ausgelost
        var main = fixedPlayer
        var partner = fixedPartner
        if (main == null && usesFixedPlayers(text)) {
            val picked = pickFixedPlayers(FIXED_PARTNER in text, excludePlayer)
            main = picked.first
            partner = partner ?: picked.second
        } else if (partner == null && FIXED_PARTNER in text) {
            partner = pickFixedPlayers(true, excludePlayer).second
        }

        val allPlayers = PeopleRepository.getAll()
        val availablePlayers = allPlayers
            .filter { it != excludePlayer && it != main && it != partner }
            .ifEmpty { allPlayers.filter { it != excludePlayer } }
            .toMutableList()
        val malePlayers = availablePlayers.filter { it.gender == Gender.MALE }.toMutableList()
        val femalePlayers = availablePlayers.filter { it.gender == Gender.FEMALE }.toMutableList()

        // Spieler des anderen Geschlechts (relativ zum aktuellen Spieler bzw. zu %p)
        val reference = excludePlayer ?: main
        val oppositeGenderPlayers = when (reference?.gender) {
            Gender.MALE -> femalePlayers.toMutableList()
            Gender.FEMALE -> malePlayers.toMutableList()
            else -> availablePlayers.toMutableList() // Bei DIVERSE oder null: beliebiger Spieler
        }

        // Bereits verwendete Spieler tracken um Duplikate zu vermeiden
        val usedPlayers = mutableSetOf<Person>()

        var result = text
        main?.let { result = result.replace(FIXED_PLAYER, it.name) }
        partner?.let { result = result.replace(FIXED_PARTNER, it.name) }
        var count = 0

        // Hilfsfunktion um einen Spieler aus einer Liste zu wählen und zu entfernen
        fun pickAndRemove(list: MutableList<Person>, fallbackList: MutableList<Person>): Person? {
            // Erst aus der spezifischen Liste wählen (ohne bereits verwendete)
            val available = list.filter { it !in usedPlayers }
            if (available.isNotEmpty()) {
                val player = available.random()
                usedPlayers.add(player)
                return player
            }
            // Fallback auf andere Liste (ohne bereits verwendete)
            val fallbackAvailable = fallbackList.filter { it !in usedPlayers }
            if (fallbackAvailable.isNotEmpty()) {
                val player = fallbackAvailable.random()
                usedPlayers.add(player)
                return player
            }
            // Wenn alle verwendet, erlaube Wiederholungen
            if (list.isNotEmpty()) {
                return list.random()
            }
            if (fallbackList.isNotEmpty()) {
                return fallbackList.random()
            }
            return null
        }

        // Ersetze %a mit Spieler des anderen Geschlechts
        while (result.contains("%a") && count < 10) {
            val player = pickAndRemove(oppositeGenderPlayers, availablePlayers)
            if (player != null) {
                result = result.replaceFirst("%a", player.name)
            } else {
                break
            }
            count++
        }

        // Ersetze %m mit männlichen Spielern
        while (result.contains("%m") && count < 10) {
            val player = pickAndRemove(malePlayers, availablePlayers)
            if (player != null) {
                result = result.replaceFirst("%m", player.name)
            } else {
                break
            }
            count++
        }

        // Ersetze %w mit weiblichen Spielern
        while (result.contains("%w") && count < 10) {
            val player = pickAndRemove(femalePlayers, availablePlayers)
            if (player != null) {
                result = result.replaceFirst("%w", player.name)
            } else {
                break
            }
            count++
        }

        // Ersetze %s mit beliebigem Spieler
        while (result.contains("%s") && count < 10) {
            val player = pickAndRemove(availablePlayers, availablePlayers)
            if (player != null) {
                result = result.replaceFirst("%s", player.name)
            } else {
                break
            }
            count++
        }

        return result
    }

    /**
     * Wählt zufällig ein Element aus einer Liste basierend auf Gewichtungen.
     * Höhere Gewichtung = höhere Wahrscheinlichkeit ausgewählt zu werden.
     */
    private fun <T> weightedRandomSelect(items: List<Pair<T, Double>>): T {
        if (items.isEmpty()) throw IllegalArgumentException("Items list cannot be empty")
        if (items.size == 1) return items.first().first

        val totalWeight = items.sumOf { it.second }
        var random = Math.random() * totalWeight

        for ((item, weight) in items) {
            random -= weight
            if (random <= 0) return item
        }

        return items.last().first
    }

    private fun pickUnusedIndex(size: Int, usedSet: MutableSet<Int>): Int {
        if (size == 0) return -1
        if (usedSet.size >= size) usedSet.clear()
        var idx: Int
        do { idx = (0 until size).random() } while (usedSet.contains(idx) && usedSet.size < size)
        usedSet.add(idx)
        return idx
    }

    /**
     * Prüft ob ein Inhalt für das Geschlecht des Spielers passend ist.
     * gender = null -> für alle
     * gender = "m" -> nur für männliche Spieler
     * gender = "w" -> nur für weibliche Spieler
     */
    private fun isGenderMatch(contentGender: String?, playerGender: Gender?): Boolean {
        if (contentGender == null) return true // Für alle
        return when (contentGender) {
            "m" -> playerGender == Gender.MALE
            "w" -> playerGender == Gender.FEMALE
            else -> true
        }
    }

    /**
     * Prüft ob ein Inhalt mit den aktivierten Kategorien übereinstimmt.
     * category = null -> immer erlaubt (keine Kategorie zugewiesen)
     * category = 0 -> nur wenn enableCategoryFunny = true
     * category = 1 -> nur wenn enableCategoryIntimate = true
     * category = 2 -> nur wenn enableCategoryAdult = true
     */
    private fun isCategoryMatch(category: Int?): Boolean {
        if (category == null) return true // Keine Kategorie -> immer erlaubt
        val settings = SettingsRepository.settings
        return when (category) {
            0 -> settings.enableCategoryFunny
            1 -> settings.enableCategoryIntimate
            2 -> settings.enableCategoryAdult
            else -> true // Unbekannte Kategorie -> erlaubt
        }
    }

    // Public API for UI: pick a truth/dare for a given player (ensures tracking and non-repetition)
    private fun pickTruthForPerson(person: Person?): TruthContent {

        // Prüfe ob eine anonyme Frage für diesen Spieler vorhanden ist
        val randomValue = Math.random()

        if (person != null && pendingAnonymousQuestions.isNotEmpty() && randomValue < GameConfig.WEIGHT_USER_CONTENT) {
            // Suche nach einer Frage die an diesen Spieler gerichtet ist
            val questionIndex = pendingAnonymousQuestions.indexOfFirst {
                it.targetName.equals(person.name, ignoreCase = true)
            }
            if (questionIndex >= 0) {
                val question = pendingAnonymousQuestions.removeAt(questionIndex)
                return TruthContent(person, question.question, 0, 0)
            } else {
            }
        }

        // Falls keine anonyme Frage verwendet wird, normale Logik

        // Filtere nach Geschlecht des Spielers und Kategorie
        val eligibleIndices = structuredTruths.indices
            .filter { idx ->
                !usedTruths.contains(idx) &&
                isGenderMatch(structuredTruths[idx].gender, person?.gender) &&
                isCategoryMatch(structuredTruths[idx].category)
            }

        // Falls alle passenden benutzt wurden, setze zurück und filtere erneut
        val availableIndices = eligibleIndices.ifEmpty {
            usedTruths.clear()
            structuredTruths.indices
                .filter { idx ->
                    isGenderMatch(structuredTruths[idx].gender, person?.gender) &&
                            isCategoryMatch(structuredTruths[idx].category)
                }
        }

        // Falls keine passenden vorhanden, nimm beliebige
        val idx: Int
        val t: StructuredTruth

        if (availableIndices.isNotEmpty()) {
            idx = availableIndices.random()
            t = structuredTruths[idx]
        } else if (structuredTruths.isNotEmpty()) {
            idx = pickUnusedIndex(structuredTruths.size, usedTruths)
            t = structuredTruths[idx]
        } else {
            idx = -1
            t = StructuredTruth("", 0, 0)
        }

        if (idx >= 0) usedTruths.add(idx)
        val processedText = replacePlaceholders(t.text, person)
        // Streak tracking
        recordTruthChoice(person)
        return TruthContent(person, processedText, t.altShots, t.altRemoveCount)
    }

    private fun pickDareForPerson(person: Person?): DareContent {

        // Prüfe ob ein custom task vorhanden ist
        val randomValue = Math.random()

        if (pendingCustomTasks.isNotEmpty() && randomValue < GameConfig.WEIGHT_USER_CONTENT) {
            val task = pendingCustomTasks.removeAt(0)
            return DareContent(person, task, 0, 0)
        }

        // Filtere nach Geschlecht des Spielers und Kategorie
        val eligibleIndices = structuredDares.indices
            .filter { idx ->
                !usedDares.contains(idx) &&
                isGenderMatch(structuredDares[idx].gender, person?.gender) &&
                isCategoryMatch(structuredDares[idx].category)
            }

        // Falls alle passenden benutzt wurden, setze zurück und filtere erneut
        val availableIndices = eligibleIndices.ifEmpty {
            usedDares.clear()
            structuredDares.indices
                .filter { idx ->
                    isGenderMatch(structuredDares[idx].gender, person?.gender) &&
                            isCategoryMatch(structuredDares[idx].category)
                }
        }

        // Falls keine passenden vorhanden, nimm beliebige
        val idx: Int
        val d: StructuredDare

        if (availableIndices.isNotEmpty()) {
            idx = availableIndices.random()
            d = structuredDares[idx]
        } else if (structuredDares.isNotEmpty()) {
            idx = pickUnusedIndex(structuredDares.size, usedDares)
            d = structuredDares[idx]
        } else {
            idx = -1
            d = StructuredDare("", 0, 0)
        }

        if (idx >= 0) usedDares.add(idx)
        val processedText = replacePlaceholders(d.text, person)
        // Streak tracking
        recordDareChoice(person)
        return DareContent(person, processedText, d.altShots, d.altRemoveCount)
    }

    private fun pickTimedDareForPerson(person: Person?): TimedDareContent {

        // Filtere nach Geschlecht des Spielers und Kategorie
        val eligibleIndices = structuredTimedDares.indices
            .filter { idx ->
                !usedTimedDares.contains(idx) &&
                isGenderMatch(structuredTimedDares[idx].gender, person?.gender) &&
                isCategoryMatch(structuredTimedDares[idx].category)
            }

        // Falls alle passenden benutzt wurden, setze zurück und filtere erneut
        val availableIndices = eligibleIndices.ifEmpty {
            usedTimedDares.clear()
            structuredTimedDares.indices
                .filter { idx ->
                    isGenderMatch(structuredTimedDares[idx].gender, person?.gender) &&
                            isCategoryMatch(structuredTimedDares[idx].category)
                }
        }

        // Falls keine passenden vorhanden, nimm beliebige
        val idx: Int
        val td: StructuredTimedDare

        if (availableIndices.isNotEmpty()) {
            idx = availableIndices.random()
            td = structuredTimedDares[idx]
        } else if (structuredTimedDares.isNotEmpty()) {
            idx = pickUnusedIndex(structuredTimedDares.size, usedTimedDares)
            td = structuredTimedDares[idx]
        } else {
            idx = -1
            td = StructuredTimedDare("Mache etwas Lustiges!", 30, 0, 0)
        }

        if (idx >= 0) usedTimedDares.add(idx)
        val processedText = replacePlaceholders(td.text, person)
        // Streak tracking
        recordDareChoice(person)
        return TimedDareContent(person, processedText, td.seconds, td.altShots, td.altRemoveCount)
    }

    /**
     * Wählt einen passenden, noch nicht gezeigten Eintrag und markiert ihn als benutzt.
     * Wurden alle passenden Einträge schon gezeigt, beginnt der Durchlauf für diese von vorn.
     * Gibt null zurück, wenn es überhaupt keinen passenden Eintrag gibt.
     *
     * Darf erst aufgerufen werden, wenn der Inhalt auch wirklich angezeigt wird.
     */
    private fun <T> pickUnused(items: List<T>, used: MutableSet<Int>, matches: (T) -> Boolean): T? {
        val eligible = items.indices.filter { matches(items[it]) }
        if (eligible.isEmpty()) return null

        val unused = eligible.filterNot { it in used }.ifEmpty {
            used.removeAll(eligible.toSet())
            eligible
        }
        val idx = unused.random()
        used.add(idx)
        return items[idx]
    }

    /**
     * Zeigt vor dem ersten Inhalt eines Modus einmalig dessen Erklärung an - nur beim langsamen
     * Hinzufügen von Modi. Sind alle Modi sofort aktiv, gibt es keine Erklärungen.
     */
    private fun withExplanation(
        mode: String,
        content: GameContent,
        explanation: (getNextContent: () -> GameContent) -> GameContent
    ): GameContent =
        if (SettingsRepository.settings.enableProgressiveMode && shownExplanations.add(mode)) {
            explanation { content }
        } else {
            content
        }

    fun createSecretPollFlow(question: String, totalPlayers: Int): GameContent {
        return createSecretPollQuestion(question, 0, totalPlayers, 0, 0)
    }

    private fun createSecretPollQuestion(
        question: String,
        currentIndex: Int,
        totalVoters: Int,
        yesVotes: Int,
        noVotes: Int
    ): GameContent {
        val players = PeopleRepository.getAll()
        if (players.isEmpty() || currentIndex >= totalVoters) {
            // Alle haben abgestimmt - Ergebnis anzeigen
            return SecretPollResult(question, yesVotes, noVotes, totalVoters)
        }

        val currentVoter = players[currentIndex]

        // Zeige zuerst PassPhone, dann die eigentliche Abstimmung
        return SecretPollPassPhone(
            voterName = currentVoter.name,
            voterIndex = currentIndex,
            totalVoters = totalVoters,
            onReady = {
                SecretPollQuestion(
                    question = question,
                    currentVoterIndex = currentIndex,
                    totalVoters = totalVoters,
                    yesVotes = yesVotes,
                    noVotes = noVotes,
                    onVote = { votedYes ->

                        val newYesVotes = if (votedYes) yesVotes + 1 else yesVotes
                        val newNoVotes = if (!votedYes) noVotes + 1 else noVotes

                        createSecretPollQuestion(question, currentIndex + 1, totalVoters, newYesVotes, newNoVotes)
                    }
                )
            }
        )
    }

    fun createSecretVotingFlow(question: String, players: List<Person>, penalty: SecretVotingPenalty): GameContent {
        return createSecretVotingQuestion(question, players, 0, emptyMap(), penalty)
    }

    private fun createSecretVotingQuestion(
        question: String,
        players: List<Person>,
        currentIndex: Int,
        votes: Map<String, String>,
        penalty: SecretVotingPenalty
    ): GameContent {
        val currentVoter = players[currentIndex]

        // Zeige zuerst PassPhone, dann die eigentliche Abstimmung
        return SecretVotingPassPhone(
            voterName = currentVoter.name,
            voterIndex = currentIndex,
            totalVoters = players.size,
            onReady = {
                SecretVotingQuestion(
                    question = question,
                    players = players,
                    currentVoterIndex = currentIndex,
                    votes = votes,
                    penalty = penalty,
                    onVote = { votedForName ->

                        val newVotes = votes + (currentVoter.name to votedForName)

                        if (currentIndex < players.size - 1) {
                            // Nächster Spieler stimmt ab
                            createSecretVotingQuestion(question, players, currentIndex + 1, newVotes, penalty)
                        } else {
                            // Alle haben abgestimmt - Ergebnis berechnen
                            val results = mutableMapOf<String, Int>()
                            players.forEach { results[it.name] = 0 }
                            newVotes.values.forEach { votedFor ->
                                results[votedFor] = (results[votedFor] ?: 0) + 1
                            }

                            // Bei Gleichstand bekommen alle mit den meisten Stimmen die Strafe
                            val maxVotes = results.values.maxOrNull() ?: 0
                            val winners = results.filter { it.value == maxVotes }.keys.toList()

                            SecretVotingResult(
                                question = question,
                                results = results,
                                winners = winners,
                                penalty = penalty
                            )
                        }
                    }
                )
            }
        )
    }

    fun createAnonymousQuestionFlow(players: List<Person>): GameContent {
        return createAnonymousQuestionInput(players, 0)
    }

    private fun createAnonymousQuestionInput(
        players: List<Person>,
        currentIndex: Int
    ): GameContent {
        val currentAsker = players[currentIndex]

        return AnonymousQuestionPassPhone(
            askerName = currentAsker.name,
            askerIndex = currentIndex,
            totalAskers = players.size,
            onReady = {
                AnonymousQuestionInput(
                    askerName = currentAsker.name,
                    askerIndex = currentIndex,
                    totalAskers = players.size,
                    players = players,
                    onSubmit = { targetName, question ->
                        // Direkt in pendingAnonymousQuestions speichern
                        pendingAnonymousQuestions.add(AnonymousQuestion(targetName, question))
                        if (currentIndex < players.size - 1) {
                            createAnonymousQuestionInput(players, currentIndex + 1)
                        } else {
                            // Mischen nachdem alle eingegeben haben
                            pendingAnonymousQuestions.shuffle()
                            AnonymousQuestionsDone(pendingAnonymousQuestions.size)
                        }
                    },
                    onSkip = {
                        // Überspringen - keine Frage hinzufügen
                        if (currentIndex < players.size - 1) {
                            createAnonymousQuestionInput(players, currentIndex + 1)
                        } else {
                            pendingAnonymousQuestions.shuffle()
                            AnonymousQuestionsDone(pendingAnonymousQuestions.size)
                        }
                    }
                )
            }
        )
    }


    /**
     * Ein Spielmodus, der in dieser Runde gezogen werden kann. [unlockKey] ist der Eintrag, mit dem
     * der Modus beim langsamen Hinzufügen freigeschaltet wird (Aufgabenketten mit den Aufgaben).
     */
    private class Candidate(
        val mode: String,
        val weight: Double,
        val unlockKey: String = mode,
        val create: () -> GameContent?
    )

    /**
     * Lost gewichtet einen Modus aus [candidates] und erzeugt dessen Inhalt. Liefert ein Modus
     * keinen Inhalt, wird unter den übrigen neu gelost. Merkt sich den gezogenen Modus in [lastMode]
     * und als freigeschaltet - so geht es nach einem Wechsel auf langsames Hinzufügen mitten im
     * Spiel nur mit den Modi weiter, die noch nicht dran waren.
     */
    private fun drawContent(candidates: List<Candidate>): GameContent? {
        val remaining = candidates.toMutableList()
        while (remaining.isNotEmpty()) {
            val candidate = weightedRandomSelect(remaining.map { it to it.weight })
            val content = candidate.create()
            if (content != null) {
                lastMode = candidate.mode
                if (unlockedModes.add(candidate.unlockKey)) unlockQueue.remove(candidate.unlockKey)
                return content
            }
            remaining.remove(candidate)
        }
        return null
    }

    /**
     * Langsames Hinzufügen: Ist eine Freischalt-Runde erreicht (oder [force]), wird der nächste
     * mögliche Modus aus [unlockQueue] freigeschaltet und sofort gezeigt - beim ersten Auftritt mit
     * seiner Erklärung. Der Startmodus kommt aus der ersten Stufe, sofern dort einer möglich ist.
     * Ist gerade kein neuer Modus möglich, wird es in der nächsten Runde erneut versucht.
     */
    private fun unlockNextMode(candidates: List<Candidate>, playerCount: Int, force: Boolean): GameContent? {
        if (!force && currentRound < nextUnlockRound) return null

        val order = UnlockPlanner.unlockOrder(
            queue = unlockQueue,
            possible = candidates.map { it.unlockKey }.toSet(),
            preferred = if (unlockedModes.isEmpty()) GameConfig.UNLOCK_TIERS.first().toSet() else emptySet()
        )
        for (key in order) {
            val content = drawContent(candidates.filter { it.unlockKey == key }) ?: continue
            val settings = SettingsRepository.settings
            val remaining = unlockQueue.count { isModeEnabled(it, settings, playerCount) }
            nextUnlockRound = currentRound + UnlockPlanner.nextGap(
                currentRound = currentRound,
                remaining = remaining,
                targetRound = GameConfig.UNLOCK_TARGET_ROUND,
                minGap = GameConfig.UNLOCK_GAP_MIN,
                maxGap = GameConfig.UNLOCK_GAP_MAX
            )
            return content
        }
        return null
    }

    /** Ob ein Modus in den Einstellungen eingeschaltet ist (und mit [playerCount] Spielern spielbar). */
    private fun isModeEnabled(mode: String, settings: Settings, playerCount: Int): Boolean = when (mode) {
        GameModes.TRUTH_OR_DARE -> settings.enableTruthOrDare
        GameModes.WHO_WOULD_RATHER -> settings.enableWhoWouldRather
        GameModes.EITHER_OR -> settings.enableEitherOr
        GameModes.NEVER_HAVE_I_EVER -> settings.enableNeverHaveIEver
        GameModes.DRINKING_GAME -> settings.enableDrinkingGame
        GameModes.TASKS, GameModes.TASK_CHAINS -> settings.enableTasks
        GameModes.TIMED_TASKS -> settings.enableTimedTasks
        GameModes.RULES -> settings.enableRules
        GameModes.BOMB -> settings.enableBomb
        GameModes.ESTIMATE -> settings.enableEstimates
        GameModes.SECRET_VOTING -> settings.enableSecretVoting && playerCount >= 3
        GameModes.SECRET_POLLS -> settings.enableSecretPolls
        GameModes.ANONYMOUS_QUESTIONS_INPUT -> settings.enableAnonymousQuestions
        GameModes.CUSTOM_TASKS_INPUT -> settings.enableCustomTasks
        else -> false
    }

    fun nextContent(): GameContent? {
        // Prüfe ob mindestens 2 Spieler vorhanden sind
        val players = PeopleRepository.getAll()
        if (players.size < 2) {
            onCategoryExhausted?.invoke("Mindestens 2 Spieler erforderlich! Bitte füge weitere Spieler hinzu.")
            return null
        }

        currentRound++

        // Läuft die aktive Regel in dieser Runde aus?
        val activeRule = currentRule
        if (activeRule != null) {
            ruleRoundsRemaining--
            if (ruleRoundsRemaining <= 0) {
                currentRule = null
                return RuleEndedContent(activeRule).also { currentContent = it }
            }
        }

        // Steht der nächste Schritt einer laufenden Aufgabenkette an, kommt er vor allem anderen
        val chainStep = pendingChainSteps.firstOrNull()
        if (chainStep != null && currentRound >= chainStep.dueRound) {
            pendingChainSteps.removeAt(0)
            return chainStepContent(chainStep).also { currentContent = it }
        }

        // Beim langsamen Hinzufügen kommt in einer Freischalt-Runde zuerst der neue Modus.
        // Sonst erst den Modus auslosen, dann Inhalt (und ggf. Spieler) nur für diesen Modus ziehen.
        // Für Abwechslung kommt derselbe Modus nicht zweimal hintereinander - nur wenn kein
        // anderer Modus Inhalt liefert, darf der letzte Modus wiederholt werden. Liefert keiner
        // der freigeschalteten Modi Inhalt, wird sofort der nächste neue Modus freigeschaltet.
        val candidates = buildCandidates(players)
        val progressive = SettingsRepository.settings.enableProgressiveMode
        val pool = if (progressive) candidates.filter { it.unlockKey in unlockedModes } else candidates
        val content = (if (progressive) unlockNextMode(candidates, players.size, force = false) else null)
            ?: drawContent(pool.filter { it.mode != lastMode })
            ?: drawContent(pool.filter { it.mode == lastMode })
            ?: (if (progressive) unlockNextMode(candidates, players.size, force = true) else null)
        if (content != null) {
            currentContent = content
            return content
        }

        onCategoryExhausted?.invoke("Keine Spielinhalte verfügbar! Bitte aktiviere mindestens einen Spielmodus und eine Kategorie in den Einstellungen.")
        return null
    }

    /**
     * Sammelt alle Modi, die in dieser Runde möglich sind - auch die beim langsamen Hinzufügen noch
     * nicht freigeschalteten (das Filtern übernimmt [nextContent]). Die create-Funktionen ziehen den
     * Inhalt erst, wenn der Modus tatsächlich ausgewählt wurde - so wird nichts "verbraucht", was
     * nie angezeigt wird.
     */
    private fun buildCandidates(players: List<Person>): List<Candidate> {
        val settings = SettingsRepository.settings
        val round = currentRound

        // Eingabe-Runden: die erste beim langsamen Hinzufügen, sobald sie an der Reihe ist, sonst ab
        // INPUT_FIRST_ROUND; danach frühestens INPUT_COOLDOWN_ROUNDS Runden nach der letzten (0 = noch nie)
        fun inputDue(lastInputRound: Int) =
            if (lastInputRound == 0) {
                settings.enableProgressiveMode || round >= GameConfig.INPUT_FIRST_ROUND
            } else {
                round - lastInputRound >= GameConfig.INPUT_COOLDOWN_ROUNDS
            }

        val candidates = mutableListOf<Candidate>()

        // Anonyme Fragen eingeben (die Erklärung ist zugleich der Start - sie kommt immer)
        if (settings.enableAnonymousQuestions && inputDue(lastAnonymousQuestionsInputRound)) {
            candidates += Candidate(GameModes.ANONYMOUS_QUESTIONS_INPUT, GameConfig.WEIGHT_ANONYMOUS_QUESTIONS_INPUT) {
                lastAnonymousQuestionsInputRound = round
                AnonymousQuestionExplanation(getNextContent = { createAnonymousQuestionFlow(players) })
            }
        }

        // Eigene Aufgaben eingeben (die Erklärung ist zugleich der Start - sie kommt immer)
        if (settings.enableCustomTasks && inputDue(lastCustomTasksInputRound)) {
            candidates += Candidate(GameModes.CUSTOM_TASKS_INPUT, GameConfig.WEIGHT_CUSTOM_TASKS_INPUT) {
                lastCustomTasksInputRound = round
                CustomTaskExplanation(onStart = { createCustomTaskPrompt(players, 0) })
            }
        }

        // Wahrheit oder Pflicht - der Spieler wird erst bei Auswahl bestimmt
        if (settings.enableTruthOrDare) {
            candidates += Candidate(GameModes.TRUTH_OR_DARE, GameConfig.WEIGHT_TRUTH_OR_DARE) {
                val player = getNextPlayer()
                val choice = TruthOrDareChoice(
                    person = player,
                    onTruthSelected = { pickTruthForPerson(player) },
                    onDareSelected = {
                        // Zufällig zwischen normaler Pflicht und Pflicht auf Zeit wählen
                        if (structuredTimedDares.isNotEmpty() && Math.random() < GameConfig.DARE_TIMED_PROBABILITY) {
                            pickTimedDareForPerson(player)
                        } else {
                            pickDareForPerson(player)
                        }
                    },
                    canSelectTruth = { canSelectTruth(player) },
                    canSelectDare = { canSelectDare(player) }
                )
                withExplanation("TruthOrDare", choice, ::TruthOrDareExplanation)
            }
        }

        // Wer würde eher
        if (settings.enableWhoWouldRather) {
            candidates += Candidate(GameModes.WHO_WOULD_RATHER, GameConfig.WEIGHT_WHO_WOULD_RATHER) {
                pickUnused(structuredWhoWould, usedWhoWould) { isCategoryMatch(it.category) }?.let { item ->
                    withExplanation("WhoWouldRather", WouldYouRatherContent(item.text, item.loserShots), ::WhoWouldRatherExplanation)
                }
            }
        }

        // Würdest du lieber A oder B
        if (settings.enableEitherOr) {
            candidates += Candidate(GameModes.EITHER_OR, GameConfig.WEIGHT_EITHER_OR) {
                pickUnused(structuredEitherOr, usedEitherOr) { isCategoryMatch(it.category) }?.let { item ->
                    // %p/%q sollen in beiden Optionen dieselbe Person sein
                    val (main, partner) = if (usesFixedPlayers(item.optionA) || usesFixedPlayers(item.optionB)) {
                        pickFixedPlayers(FIXED_PARTNER in item.optionA || FIXED_PARTNER in item.optionB)
                    } else {
                        null to null
                    }
                    val content = EitherOrContent(
                        optionA = replacePlaceholders(item.optionA, fixedPlayer = main, fixedPartner = partner),
                        optionB = replacePlaceholders(item.optionB, fixedPlayer = main, fixedPartner = partner),
                        loser = item.loser,
                        shots = item.shots,
                        remove = item.remove
                    )
                    withExplanation("EitherOr", content, ::EitherOrExplanation)
                }
            }
        }

        // Bombe - sehr selten, mit Abklingzeit
        if (settings.enableBomb && round - lastBombRound >= GameConfig.RARE_MODE_COOLDOWN_ROUNDS) {
            candidates += Candidate(GameModes.BOMB, GameConfig.WEIGHT_BOMB) {
                pickUnused(structuredBombs, usedBombs) { isCategoryMatch(it.category) }?.let { item ->
                    lastBombRound = round
                    val minSeconds = item.minSeconds.coerceAtLeast(1)
                    val content = BombContent(
                        task = replacePlaceholders(item.task),
                        minSeconds = minSeconds,
                        maxSeconds = item.maxSeconds.coerceAtLeast(minSeconds),
                        shots = item.shots,
                        remove = item.remove
                    )
                    withExplanation("Bomb", content, ::BombExplanation)
                }
            }
        }

        // Schätzfrage - sehr selten, mit Abklingzeit
        if (settings.enableEstimates && round - lastEstimateRound >= GameConfig.RARE_MODE_COOLDOWN_ROUNDS) {
            candidates += Candidate(GameModes.ESTIMATE, GameConfig.WEIGHT_ESTIMATE) {
                pickUnused(structuredEstimates, usedEstimates) { isCategoryMatch(it.category) }?.let { item ->
                    lastEstimateRound = round
                    val answer = if (item.unit.isEmpty()) item.answer else "${item.answer} ${item.unit}"
                    val question = replacePlaceholders(item.question)
                    val content = EstimateQuestionContent(
                        question = question,
                        shots = item.shots,
                        remove = item.remove,
                        onReveal = { EstimateAnswerContent(question, answer, item.shots, item.remove) }
                    )
                    withExplanation("Estimate", content, ::EstimateExplanation)
                }
            }
        }

        // Ich hab noch nie
        if (settings.enableNeverHaveIEver) {
            candidates += Candidate(GameModes.NEVER_HAVE_I_EVER, GameConfig.WEIGHT_NEVER_HAVE_I_EVER) {
                pickUnused(structuredNevers, usedNevers) { isCategoryMatch(it.category) }?.let { item ->
                    withExplanation("NeverHaveIEver", NeverHaveIEverContent(item.text, item.shots), ::NeverHaveIEverExplanation)
                }
            }
        }

        // Trinkspiel
        if (settings.enableDrinkingGame) {
            candidates += Candidate(GameModes.DRINKING_GAME, GameConfig.WEIGHT_DRINKING_GAME) {
                pickUnused(structuredDrinking, usedDrinks) { isCategoryMatch(it.category) }?.let { item ->
                    withExplanation("DrinkingGame", DrinkingGameContent(item.text, item.shots), ::DrinkingGameExplanation)
                }
            }
        }

        // Aufgaben
        if (settings.enableTasks) {
            candidates += Candidate(GameModes.TASKS, GameConfig.WEIGHT_TASKS) {
                pickUnused(structuredGroupTasks, usedTasks) { isCategoryMatch(it.category) }?.let { item ->
                    val content = TaskContent(replacePlaceholders(item.text), item.penaltyShots, item.penaltyRemove)
                    withExplanation("Task", content, ::TaskExplanation)
                }
            }
        }

        // Aufgaben auf Zeit
        if (settings.enableTimedTasks) {
            candidates += Candidate(GameModes.TIMED_TASKS, GameConfig.WEIGHT_TIMED_TASKS) {
                pickUnused(structuredTimed, usedTimedTasks) { isCategoryMatch(it.category) }?.let { item ->
                    val content = TimedTaskContent(replacePlaceholders(item.text), item.seconds, item.penaltyShots, item.penaltyRemove)
                    withExplanation("TimedTask", content, ::TimedTaskExplanation)
                }
            }
        }

        // Aufgabenketten - nur wenn gerade keine andere Kette läuft; freigeschaltet mit den Aufgaben
        if (settings.enableTasks && pendingChainSteps.isEmpty()) {
            candidates += Candidate(GameModes.TASK_CHAINS, GameConfig.WEIGHT_TASK_CHAINS, unlockKey = GameModes.TASKS) {
                pickUnused(structuredChains, usedChains) { isCategoryMatch(it.category) }?.let { chain ->
                    val first = startChain(chain, round)
                    withExplanation("Task", chainStepContent(first), ::TaskExplanation)
                }
            }
        }

        // Regeln - nur wenn gerade keine andere Regel aktiv ist
        if (settings.enableRules && currentRule == null) {
            candidates += Candidate(GameModes.RULES, GameConfig.WEIGHT_RULES) {
                pickUnused(structuredRules, usedRules) { isCategoryMatch(it.category) }?.let { item ->
                    val text = replacePlaceholders(item.text)
                    val rounds = if (item.rounds > 0) item.rounds else GameConfig.DEFAULT_RULE_ROUNDS
                    // Regel sofort aktivieren - auch wenn vorher noch die Erklärung angezeigt wird
                    currentRule = text
                    ruleRoundsRemaining = rounds
                    withExplanation("Rule", RuleContent(text, rounds), ::RuleExplanation)
                }
            }
        }

        // Geheime Abstimmung - nur wenn mindestens 3 Spieler
        if (settings.enableSecretVoting && players.size >= 3) {
            candidates += Candidate(GameModes.SECRET_VOTING, GameConfig.WEIGHT_SECRET_VOTING) {
                pickUnused(structuredSecretVoting, usedSecretVoting) { isCategoryMatch(it.category) }?.let { vote ->
                    val penalty = SecretVotingPenalty(vote.penaltyShots, vote.penaltyRemove)
                    withExplanation("SecretVoting", createSecretVotingFlow(vote.question, players, penalty), ::SecretVotingExplanation)
                }
            }
        }

        // Geheime Umfrage (Ja/Nein) - jeder stimmt geheim ab
        if (settings.enableSecretPolls) {
            candidates += Candidate(GameModes.SECRET_POLLS, GameConfig.WEIGHT_SECRET_POLLS) {
                pickUnused(structuredSecretPolls, usedSecretPolls) { isCategoryMatch(it.category) }?.let { poll ->
                    withExplanation("SecretPoll", createSecretPollFlow(poll.question, players.size), ::SecretPollExplanation)
                }
            }
        }

        return candidates
    }

    /**
     * Startet eine Aufgabenkette: löst alle Texte auf, merkt sich die Folgeschritte samt der Runde,
     * in der sie fällig werden, und gibt den ersten Schritt zurück.
     */
    private fun startChain(chain: StructuredChain, round: Int): PendingChainStep {
        // %p und %q werden einmal pro Kette ausgelost und bleiben in allen Schritten gleich
        val (main, partner) = if (chain.steps.any { usesFixedPlayers(it.text) }) {
            pickFixedPlayers(chain.steps.any { FIXED_PARTNER in it.text })
        } else {
            null to null
        }
        var due = round
        val steps = chain.steps.mapIndexed { index, step ->
            if (index > 0) due += 1 + step.delay
            PendingChainStep(
                text = replacePlaceholders(step.text, fixedPlayer = main, fixedPartner = partner),
                seconds = step.seconds,
                penaltyShots = step.penaltyShots,
                penaltyRemove = step.penaltyRemove,
                dueRound = due,
                // Name oben auf der Karte, wenn der Schritt die feste Person betrifft
                playerName = main?.name?.takeIf { FIXED_PLAYER in step.text }
            )
        }
        pendingChainSteps.clear()
        pendingChainSteps.addAll(steps.drop(1))
        return steps.first()
    }

    private fun chainStepContent(step: PendingChainStep): GameContent =
        if (step.seconds > 0) {
            TimedTaskContent(step.text, step.seconds, step.penaltyShots, step.penaltyRemove, step.playerName)
        } else {
            TaskContent(step.text, step.penaltyShots, step.penaltyRemove, step.playerName)
        }

    private fun createCustomTaskPrompt(players: List<Person>, index: Int): GameContent {
        val currentPlayer = players[index]

        return CustomTaskPassPhone(
            playerName = currentPlayer.name,
            playerIndex = index,
            totalPlayers = players.size,
            onReady = {
                CustomTaskInputPrompt(
                    playerName = currentPlayer.name,
                    playerIndex = index,
                    totalPlayers = players.size,
                    onSubmit = { task ->
                        // Direkt in pendingCustomTasks speichern
                        if (task.isNotBlank()) {
                            pendingCustomTasks.add(task)
                        }

                        if (index < players.size - 1) {
                            createCustomTaskPrompt(players, index + 1)
                        } else {
                            // Mischen nachdem alle eingegeben haben
                            pendingCustomTasks.shuffle()
                            CustomTasksDone(pendingCustomTasks.size)
                        }
                    },
                    onSkip = {
                        // Nur diese Person überspringen, zur nächsten weitergehen

                        if (index < players.size - 1) {
                            createCustomTaskPrompt(players, index + 1)
                        } else {
                            // Mischen nachdem alle durch sind
                            pendingCustomTasks.shuffle()
                            CustomTasksDone(pendingCustomTasks.size)
                        }
                    }
                )
            }
        )
    }
}
