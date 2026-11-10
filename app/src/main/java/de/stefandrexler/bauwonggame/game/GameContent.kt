package de.stefandrexler.bauwonggame.game

import de.stefandrexler.bauwonggame.model.Person

// Alle Spielinhalte als einfache sealed interface Hierarchie
sealed interface GameContent

// Choice - mit Funktionen um direkt Truth/Dare zu bekommen
data class TruthOrDareChoice(
    val person: Person?,
    val onTruthSelected: () -> GameContent,
    val onDareSelected: () -> GameContent,
    val canSelectTruth: () -> Boolean,
    val canSelectDare: () -> Boolean
) : GameContent

// Main content types
data class TruthContent(val person: Person?, val question: String, val altShots: Int = 0, val altRemoveCount: Int = 0) : GameContent
data class DareContent(val person: Person?, val challenge: String, val altShots: Int = 0, val altRemoveCount: Int = 0) : GameContent
data class TimedDareContent(val person: Person?, val challenge: String, val seconds: Int, val altShots: Int = 0, val altRemoveCount: Int = 0) : GameContent
data class WouldYouRatherContent(val question: String, val loserShots: Int = 1) : GameContent
data class NeverHaveIEverContent(val statement: String, val shots: Int = 1) : GameContent
data class DrinkingGameContent(val instruction: String, val shots: Int = 0) : GameContent
data class TaskContent(val task: String, val penaltyShots: Int = 0, val penaltyRemove: Int = 0) : GameContent
data class TimedTaskContent(val task: String, val seconds: Int, val penaltyShots: Int = 0, val penaltyRemove: Int = 0) : GameContent

// Custom Tasks - analog zu Anonymous Questions
data class CustomTaskExplanation(val onStart: () -> GameContent) : GameContent
data class CustomTaskPassPhone(
    val playerName: String,
    val playerIndex: Int,
    val totalPlayers: Int,
    val onReady: () -> GameContent
) : GameContent
data class CustomTaskInputPrompt(
    val playerName: String,
    val playerIndex: Int,
    val totalPlayers: Int,
    val onSubmit: (task: String) -> GameContent,
    val onSkip: () -> GameContent
) : GameContent
data class CustomTasksDone(val taskCount: Int) : GameContent

data class RuleContent(val rule: String, val rounds: Int = 0) : GameContent
data class RuleEndedContent(val rule: String) : GameContent

// Geheime Abstimmung - jeder Spieler stimmt geheim ab
data class SecretVotingExplanation(val getNextContent: () -> GameContent) : GameContent
data class SecretVotingPassPhone(
    val voterName: String,
    val voterIndex: Int,
    val totalVoters: Int,
    val onReady: () -> GameContent
) : GameContent
data class SecretVotingQuestion(
    val question: String,
    val players: List<Person>,
    val currentVoterIndex: Int,
    val votes: Map<String, String>, // voterId -> votedForId
    val onVote: (votedForName: String) -> GameContent,
    val penalty: SecretVotingPenalty
) : GameContent
data class SecretVotingResult(
    val question: String,
    val results: Map<String, Int>, // playerName -> voteCount
    val winner: String,
    val penalty: SecretVotingPenalty
) : GameContent

data class SecretVotingPenalty(val shots: Int = 0, val clothing: Int = 0)

// Geheime Umfrage (Ja/Nein) - jeder stimmt geheim mit Ja oder Nein ab
data class SecretPollExplanation(val getNextContent: () -> GameContent) : GameContent
data class SecretPollPassPhone(
    val voterName: String,
    val voterIndex: Int,
    val totalVoters: Int,
    val onReady: () -> GameContent
) : GameContent
data class SecretPollQuestion(
    val question: String,
    val currentVoterIndex: Int,
    val totalVoters: Int,
    val yesVotes: Int,
    val noVotes: Int,
    val onVote: (votedYes: Boolean) -> GameContent
) : GameContent
data class SecretPollResult(
    val question: String,
    val yesVotes: Int,
    val noVotes: Int,
    val totalVoters: Int
) : GameContent

// Anonyme Fragen - jeder stellt anonym eine Frage an einen anderen Spieler
data class AnonymousQuestionExplanation(val getNextContent: () -> GameContent) : GameContent
data class AnonymousQuestionPassPhone(
    val askerName: String,
    val askerIndex: Int,
    val totalAskers: Int,
    val onReady: () -> GameContent
) : GameContent
data class AnonymousQuestionInput(
    val askerName: String,
    val askerIndex: Int,
    val totalAskers: Int,
    val players: List<Person>,
    val onSubmit: (targetName: String, question: String) -> GameContent,
    val onSkip: () -> GameContent
) : GameContent
data class AnonymousQuestionsDone(val questionCount: Int) : GameContent
data class AnonymousQuestionDisplay(
    val targetName: String,
    val question: String,
    val questionIndex: Int,
    val totalQuestions: Int
) : GameContent

data class AnonymousQuestion(val targetName: String, val question: String)

// Explanation types - shown once before first use of each mode, with callback to actual content
data class WhoWouldRatherExplanation(val getNextContent: () -> GameContent) : GameContent
data class NeverHaveIEverExplanation(val getNextContent: () -> GameContent) : GameContent
data class DrinkingGameExplanation(val getNextContent: () -> GameContent) : GameContent
data class TaskExplanation(val getNextContent: () -> GameContent) : GameContent
data class TimedTaskExplanation(val getNextContent: () -> GameContent) : GameContent
data class RuleExplanation(val getNextContent: () -> GameContent) : GameContent

