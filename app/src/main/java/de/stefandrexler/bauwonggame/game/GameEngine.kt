package de.stefandrexler.bauwonggame.game

import android.content.Context
import de.stefandrexler.bauwonggame.R
import de.stefandrexler.bauwonggame.config.GameConfig
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.repo.SettingsRepository
import org.xmlpull.v1.XmlPullParser

/**
 * Central game logic: loads structured content (from res/xml and legacy arrays), provides
 * selection algorithms and returns GameContent instances. UI code should only call the
 * public methods of this object (init/reset/nextContent/pickTruthForPerson/pickDareForPerson).
 */
object GameEngine {
    private lateinit var appContext: Context

    // Callback für Toast-Benachrichtigungen bei erschöpften Kategorien
    var onCategoryExhausted: ((String) -> Unit)? = null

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
    private val recentPlayers = mutableListOf<Person>()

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

    fun init(context: Context) {
        appContext = context.applicationContext
        loadStructuredContent()
    }

    /** Load structured content from res/xml/game_content_structured.xml. If parsing fails or
     * lists remain empty, fall back to legacy string-array resources. */
    private fun loadStructuredContent() {

        val parser = appContext.resources.getXml(R.xml.game_content_structured)
        var eventType = parser.eventType
        var lastContainerTag: String? = null

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name
                    when (tag) {
                        "truths", "dares", "whoWould", "nevers", "drinkingGames", "timedTasks", "timedDares", "groupTasks", "rules", "secretVoting", "secretPolls" -> {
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
        recentPlayers.clear()
        shownExplanations.clear()
        pendingAnonymousQuestions.clear()
        pendingCustomTasks.clear()
        currentRule = null
        ruleRoundsRemaining = 0
        currentRound = 0
        lastAnonymousQuestionsInputRound = 0
        lastCustomTasksInputRound = 0
    }

    private fun getNextPlayer(): Person? {
        val allPlayers = PeopleRepository.getAll()

        if (allPlayers.isEmpty()) {
            return null
        }
        if (allPlayers.size == 1) {
            return allPlayers[0]
        }

        val available = allPlayers.filterNot { recentPlayers.contains(it) }

        val player = if (available.isNotEmpty()) {
            available.random()
        } else {
            recentPlayers.clear()
            allPlayers.random()
        }

        recentPlayers.add(player)
        val maxRecent = (allPlayers.size * GameConfig.MIN_RECENT_PLAYERS_RATIO)
            .toInt()
        
        if (recentPlayers.size > maxRecent) {
            recentPlayers.removeAt(0)
        }

        return player
    }

    /**
     * Ersetzt Platzhalter in Texten:
     * - %s = beliebiger Spieler (außer excludePlayer)
     * - %m = männlicher Spieler
     * - %w = weibliche Spieler
     * - %a = Spieler des anderen Geschlechts (relativ zu excludePlayer)
     *
     * Bei mehreren gleichen Platzhaltern werden verschiedene Personen ausgewählt.
     */
    private fun replacePlaceholders(text: String, excludePlayer: Person? = null): String {
        val allPlayers = PeopleRepository.getAll()
        val availablePlayers = allPlayers.filter { it != excludePlayer }.toMutableList()
        val malePlayers = availablePlayers.filter { it.gender == Gender.MALE }.toMutableList()
        val femalePlayers = availablePlayers.filter { it.gender == Gender.FEMALE }.toMutableList()

        // Spieler des anderen Geschlechts (relativ zum aktuellen Spieler)
        val oppositeGenderPlayers = when (excludePlayer?.gender) {
            Gender.MALE -> femalePlayers.toMutableList()
            Gender.FEMALE -> malePlayers.toMutableList()
            else -> availablePlayers.toMutableList() // Bei DIVERSE oder null: beliebiger Spieler
        }

        // Bereits verwendete Spieler tracken um Duplikate zu vermeiden
        val usedPlayers = mutableSetOf<Person>()

        var result = text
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

    private fun getWhoWouldQuestion(): StructuredWhoWould? {
        val eligibleIndices = structuredWhoWould.indices
            .filter { idx ->
                !usedWhoWould.contains(idx) && isCategoryMatch(structuredWhoWould[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedWhoWould.add(idx)
        return structuredWhoWould[idx]
    }

    private fun getNeverStatement(): StructuredNever? {
        val eligibleIndices = structuredNevers.indices
            .filter { idx ->
                !usedNevers.contains(idx) && isCategoryMatch(structuredNevers[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedNevers.add(idx)
        return structuredNevers[idx]
    }

    private fun getDrinkInstruction(): Pair<String, Int>? {
        val eligibleIndices = structuredDrinking.indices
            .filter { idx ->
                !usedDrinks.contains(idx) && isCategoryMatch(structuredDrinking[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedDrinks.add(idx)
        val d = structuredDrinking[idx]
        return d.text to d.shots
    }

    private fun getTimedTask(): Tuple4<String, Int, Int, Int>? {
        val eligibleIndices = structuredTimed.indices
            .filter { idx ->
                !usedTimedTasks.contains(idx) && isCategoryMatch(structuredTimed[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedTimedTasks.add(idx)
        val t = structuredTimed[idx]
        val processedText = replacePlaceholders(t.text)
        return Tuple4(processedText, t.seconds, t.penaltyShots, t.penaltyRemove)
    }

    // Helper data class für 4-Tupel
    private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun getRule(): Pair<String, Int>? {
        val eligibleIndices = structuredRules.indices
            .filter { idx ->
                !usedRules.contains(idx) && isCategoryMatch(structuredRules[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedRules.add(idx)
        val r = structuredRules[idx]
        val processedText = replacePlaceholders(r.text, null)
        return processedText to r.rounds
    }

    private fun getSecretVotingQuestion(): StructuredSecretVote? {
        val eligibleIndices = structuredSecretVoting.indices
            .filter { idx ->
                !usedSecretVoting.contains(idx) && isCategoryMatch(structuredSecretVoting[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedSecretVoting.add(idx)
        return structuredSecretVoting[idx]
    }

    private fun getSecretPollQuestion(): String? {
        val eligibleIndices = structuredSecretPolls.indices
            .filter { idx ->
                !usedSecretPolls.contains(idx) && isCategoryMatch(structuredSecretPolls[idx].category)
            }

        if (eligibleIndices.isEmpty()) return null

        val idx = eligibleIndices.random()
        usedSecretPolls.add(idx)
        return structuredSecretPolls[idx].question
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

                            val maxVotes = results.values.maxOrNull() ?: 0
                            val winners = results.filter { it.value == maxVotes }.keys.toList()
                            val winner = winners.random()

                            SecretVotingResult(
                                question = question,
                                results = results,
                                winner = winner,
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


    private fun getTask(): Triple<String, Int, Int>? {
        val allTasks = mutableListOf<StructuredTask>()

        try {
            val players = PeopleRepository.getAll()

            structuredGroupTasks.forEach { template ->
                // Kategorie-Filter anwenden
                if (!isCategoryMatch(template.category)) return@forEach

                var result = template.text
                var count = 0
                while (result.contains("%s") && count < 10) {
                    val player = if (players.isNotEmpty()) players.random().name else "JEMAND"
                    result = result.replaceFirst("%s", player)
                    count++
                }
                allTasks.add(StructuredTask(result, template.penaltyShots, template.penaltyRemove, template.category))
            }
        } catch (_: Exception) { }

        if (allTasks.isEmpty()) return null

        val idx = pickUnusedIndex(allTasks.size, usedTasks)
        if (idx < 0) return null

        val task = allTasks[idx]
        return Triple(task.text, task.penaltyShots, task.penaltyRemove)
    }

    fun nextContent(): GameContent? {
        currentRound++
        val roundCounter = currentRound

        // Prüfe ob mindestens 2 Spieler vorhanden sind
        val players = PeopleRepository.getAll()
        if (players.size < 2) {
            onCategoryExhausted?.invoke("Mindestens 2 Spieler erforderlich! Bitte füge weitere Spieler hinzu.")
            return null
        }

        // Prüfe ob eine aktive Regel beendet werden soll
        if (currentRule != null && ruleRoundsRemaining > 0) {
            ruleRoundsRemaining--

            if (ruleRoundsRemaining == 0) {
                val endedRule = currentRule!!
                currentRule = null
                return RuleEndedContent(endedRule)
            }
        }

        val pool = mutableListOf<Pair<GameContent, Double>>()
        val settings = SettingsRepository.settings


        // Anonyme Fragen Input - kommt nach ROUND_ANONYMOUS_QUESTIONS_INPUT Runden seit letztem Mal
        val roundsSinceLastAnonymousInput = roundCounter - lastAnonymousQuestionsInputRound
        if (settings.enableAnonymousQuestions &&
            roundCounter >= GameConfig.ROUND_ANONYMOUS_QUESTIONS_INPUT &&
            roundsSinceLastAnonymousInput >= GameConfig.ROUND_ANONYMOUS_QUESTIONS_INPUT &&
            players.size >= 2) {
            pool.add(AnonymousQuestionExplanation(
                getNextContent = { createAnonymousQuestionFlow(players) }
            ) to GameConfig.WEIGHT_ANONYMOUS_QUESTIONS_INPUT)
        }

        // Custom Task Input - kommt nach ROUND_CUSTOM_TASKS_INPUT Runden seit letztem Mal
        val roundsSinceLastCustomInput = roundCounter - lastCustomTasksInputRound
        if (settings.enableCustomTasks &&
            roundCounter >= GameConfig.ROUND_CUSTOM_TASKS_INPUT &&
            roundsSinceLastCustomInput >= GameConfig.ROUND_CUSTOM_TASKS_INPUT &&
            players.isNotEmpty()) {
            pool.add(CustomTaskExplanation(
                onStart = { createCustomTaskPrompt(players, 0) }
            ) to GameConfig.WEIGHT_CUSTOM_TASKS_INPUT)
        }

        // Wahrheit oder Pflicht - immer verfügbar
        if (settings.enableTruthOrDare) {
            val player = getNextPlayer()
            pool.add(TruthOrDareChoice(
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
            ) to GameConfig.WEIGHT_TRUTH_OR_DARE)
        }

        // Wer würde eher
        if (settings.enableWhoWouldRather && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_WHO_WOULD_RATHER)) {
            val whoWould = getWhoWouldQuestion()
            if (whoWould != null) {
                if (!shownExplanations.contains("WhoWouldRather")) {
                    pool.add(WhoWouldRatherExplanation(
                        getNextContent = { WouldYouRatherContent(whoWould.text, whoWould.loserShots) }
                    ) to GameConfig.WEIGHT_WHO_WOULD_RATHER)
                } else {
                    pool.add(WouldYouRatherContent(whoWould.text, whoWould.loserShots) to GameConfig.WEIGHT_WHO_WOULD_RATHER)
                }
            }
        }

        // Ich hab noch nie
        if (settings.enableNeverHaveIEver && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_NEVER_HAVE_I_EVER)) {
            val never = getNeverStatement()
            if (never != null) {
                if (!shownExplanations.contains("NeverHaveIEver")) {
                    pool.add(NeverHaveIEverExplanation(
                        getNextContent = { NeverHaveIEverContent(never.text, never.shots) }
                    ) to GameConfig.WEIGHT_NEVER_HAVE_I_EVER)
                } else {
                    pool.add(NeverHaveIEverContent(never.text, never.shots) to GameConfig.WEIGHT_NEVER_HAVE_I_EVER)
                }
            }
        }

        // Trinkspiel
        if (settings.enableDrinkingGame && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_DRINKING_GAME)) {
            val drink = getDrinkInstruction()
            if (drink != null) {
                if (!shownExplanations.contains("DrinkingGame")) {
                    pool.add(DrinkingGameExplanation(
                        getNextContent = { DrinkingGameContent(drink.first, drink.second) }
                    ) to GameConfig.WEIGHT_DRINKING_GAME)
                } else {
                    pool.add(DrinkingGameContent(drink.first, drink.second) to GameConfig.WEIGHT_DRINKING_GAME)
                }
            }
        }

        // Aufgaben
        if (settings.enableTasks && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_TASKS)) {
            val task = getTask()
            if (task != null) {
                if (!shownExplanations.contains("Task")) {
                    pool.add(TaskExplanation(
                        getNextContent = { TaskContent(task.first, task.second, task.third) }
                    ) to GameConfig.WEIGHT_TASKS)
                } else {
                    pool.add(TaskContent(task.first, task.second, task.third) to GameConfig.WEIGHT_TASKS)
                }
            }
        }

        // Aufgaben auf Zeit
        if (settings.enableTimedTasks && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_TIMED_TASKS)) {
            val timed = getTimedTask()
            if (timed != null) {
                if (!shownExplanations.contains("TimedTask")) {
                    pool.add(TimedTaskExplanation(
                        getNextContent = { TimedTaskContent(timed.first, timed.second, timed.third, timed.fourth) }
                    ) to GameConfig.WEIGHT_TIMED_TASKS)
                } else {
                    pool.add(TimedTaskContent(timed.first, timed.second, timed.third, timed.fourth) to GameConfig.WEIGHT_TIMED_TASKS)
                }
            }
        }

        // Regeln
        if (settings.enableRules && structuredRules.isNotEmpty() && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_RULES)) {
            val rule = getRule()
            if (rule != null) {
                if (!shownExplanations.contains("Rule")) {
                    pool.add(RuleExplanation(
                        getNextContent = { RuleContent(rule.first, rule.second) }
                    ) to GameConfig.WEIGHT_RULES)
                } else {
                    pool.add(RuleContent(rule.first, rule.second) to GameConfig.WEIGHT_RULES)
                }
            }
        }

        // Geheime Abstimmung - nur wenn mindestens 3 Spieler
        if (settings.enableSecretVoting && structuredSecretVoting.isNotEmpty() && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_SECRET_VOTING) && players.size >= 3) {
            val vote = getSecretVotingQuestion()
            if (vote != null) {
                val penalty = SecretVotingPenalty(vote.penaltyShots, vote.penaltyRemove)
                if (!shownExplanations.contains("SecretVoting")) {
                    pool.add(SecretVotingExplanation(
                        getNextContent = { createSecretVotingFlow(vote.question, players, penalty) }
                    ) to GameConfig.WEIGHT_SECRET_VOTING)
                } else {
                    pool.add(createSecretVotingFlow(vote.question, players, penalty) to GameConfig.WEIGHT_SECRET_VOTING)
                }
            }
        }

        // Geheime Umfrage (Ja/Nein) - jeder stimmt geheim ab
        if (settings.enableSecretPolls && structuredSecretPolls.isNotEmpty() && (!settings.enableProgressiveMode || roundCounter >= GameConfig.ROUND_SECRET_POLLS) && players.size >= 2) {
            val pollQuestion = getSecretPollQuestion()
            if (pollQuestion != null) {
                if (!shownExplanations.contains("SecretPoll")) {
                    pool.add(SecretPollExplanation(
                        getNextContent = { createSecretPollFlow(pollQuestion, players.size) }
                    ) to GameConfig.WEIGHT_SECRET_POLLS)
                } else {
                    pool.add(createSecretPollFlow(pollQuestion, players.size) to GameConfig.WEIGHT_SECRET_POLLS)
                }
            }
        }

        if (pool.isEmpty()) {
            onCategoryExhausted?.invoke("Keine Spielinhalte verfügbar! Bitte aktiviere mindestens einen Spielmodus und eine Kategorie in den Einstellungen.")
            // Return null - UI should handle this gracefully
            return null
        }

        val content = weightedRandomSelect(pool)

        val contentType = content::class.simpleName ?: "Unknown"
        contentDetails(content)

        // Markiere Explanation als "shown" und tracke Input-Runden
        when (content) {
            is WhoWouldRatherExplanation -> {
                shownExplanations.add("WhoWouldRather")
            }
            is NeverHaveIEverExplanation -> {
                shownExplanations.add("NeverHaveIEver")
            }
            is DrinkingGameExplanation -> {
                shownExplanations.add("DrinkingGame")
            }
            is TaskExplanation -> {
                shownExplanations.add("Task")
            }
            is TimedTaskExplanation -> {
                shownExplanations.add("TimedTask")
            }
            is RuleExplanation -> {
                shownExplanations.add("Rule")
            }
            is SecretVotingExplanation -> {
                shownExplanations.add("SecretVoting")
            }
            is SecretPollExplanation -> {
                shownExplanations.add("SecretPoll")
            }
            is AnonymousQuestionExplanation -> {
                lastAnonymousQuestionsInputRound = currentRound
            }
            is CustomTaskExplanation -> {
                lastCustomTasksInputRound = currentRound
            }
            else -> {}
        }

        return content
    }

    private fun contentDetails(content: GameContent) {
        when (content) {
            is RuleContent -> {
                currentRule = content.rule
                ruleRoundsRemaining = content.rounds
            }
            else -> {}
        }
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
