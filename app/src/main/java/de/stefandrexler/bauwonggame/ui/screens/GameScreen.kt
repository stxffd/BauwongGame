package de.stefandrexler.bauwonggame.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import android.widget.Toast
import de.stefandrexler.bauwonggame.game.*
import de.stefandrexler.bauwonggame.ui.components.*
import de.stefandrexler.bauwonggame.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun GameScreen(navController: NavController) {
    val context = LocalContext.current

    // Beim Zurückkehren ins Spiel (oder nach dem Drehen) die zuletzt angezeigte Karte fortsetzen
    var currentContent by remember { mutableStateOf(GameEngine.currentContent) }
    var isVisible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        GameEngine.init(context)

        // Set callback for category exhaustion notifications
        GameEngine.onCategoryExhausted = { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }

        if (currentContent == null) {
            val firstContent = GameEngine.nextContent()
            if (firstContent == null) {
                navController.popBackStack()
            } else {
                currentContent = firstContent
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Clear callback when leaving screen
            GameEngine.onCategoryExhausted = null
        }
    }

    BackHandler {
        navController.popBackStack()
    }

    fun loadNext() {
        val newContent = GameEngine.nextContent()
        if (newContent == null) {
            // Keine Inhalte verfügbar (Toast wurde bereits angezeigt) - zurück zum Hauptmenü
            navController.popBackStack()
            return
        }
        currentContent = newContent
    }

    // Folgekarten innerhalb eines Ablaufs (z. B. nächste Stimme bei geheimer Abstimmung)
    fun showContent(content: GameContent) {
        GameEngine.currentContent = content
        currentContent = content
    }

    fun nextWithAnimation() {
        isVisible = false
    }

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            delay(300)
            loadNext()
            isVisible = true
        }
    }

    val colors = getColorsForContent(currentContent)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.first, colors.second))),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = tween(300)) + slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(300)
            ),
            exit = fadeOut(animationSpec = tween(300)) + slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = tween(300)
            )
        ) {
            currentContent?.let { content ->
                RenderContent(
                    content = content,
                    onNext = {
                        nextWithAnimation()
                    },
                    onContentChange = { newContent ->
                        showContent(newContent)
                    }
                )
            }
        }
    }
}

@Composable
private fun RenderContent(
    content: GameContent,
    onNext: () -> Unit, //for getting next content from GameEngine
    onContentChange: (GameContent) -> Unit //for updating content within the current content
) {
    when (content) {
        is TruthOrDareExplanation -> {
            ExplanationCard(
                title = "Wahrheit oder Pflicht",
                explanation = "Wer an der Reihe ist, wählt Wahrheit oder Pflicht. Bei Wahrheit beantwortest du die Frage ehrlich, bei Pflicht führst du die Aufgabe aus. Niemand darf öfter als dreimal hintereinander dasselbe wählen!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = Purple500,
                colorEnd = Purple700
            )
        }

        is TruthOrDareChoice -> {
            TruthOrDareChoiceCard(
                player = content.person,
                requestTruth = { onContentChange(content.onTruthSelected()) },
                requestDare = { onContentChange(content.onDareSelected()) },
                canSelectTruth = content.canSelectTruth(),
                canSelectDare = content.canSelectDare()
            )
        }

        is TruthContent -> {
            TruthCard(
                playerName = content.person?.name ?: "Jemand",
                question = content.question,
                onNextClick = onNext,
                onDrinkShots = onNext,
                onRemoveClothing = onNext,
                altShots = content.altShots,
                altRemoveCount = content.altRemoveCount
            )
        }

        is DareContent -> {
            DareCard(
                playerName = content.person?.name ?: "Jemand",
                challenge = content.challenge,
                onNextClick = onNext,
                onDrinkShots = onNext,
                onRemoveClothing = onNext,
                altShots = content.altShots,
                altRemoveCount = content.altRemoveCount
            )
        }

        is TimedDareContent -> {
            TimedDareCard(
                playerName = content.person?.name ?: "Jemand",
                challenge = content.challenge,
                seconds = content.seconds,
                onNextClick = onNext,
                onDrinkShots = onNext,
                onRemoveClothing = onNext,
                altShots = content.altShots,
                altRemoveCount = content.altRemoveCount
            )
        }

        is WhoWouldRatherExplanation -> {
            ExplanationCard(
                title = "Wer würde eher",
                explanation = "In dieser Runde wird eine 'Wer würde eher...'-Frage gestellt. Alle Spieler zeigen gleichzeitig auf die Person, auf die die Frage am besten zutrifft!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = WhoWouldStart,
                colorEnd = WhoWouldEnd
            )
        }

        is WouldYouRatherContent -> {
            WhoWouldRatherCard(
                question = content.question,
                loserShots = content.loserShots,
                onNextClick = onNext
            )
        }

        is NeverHaveIEverExplanation -> {
            ExplanationCard(
                title = "Ich hab noch nie",
                explanation = "Wer die genannte Sache schon mal gemacht hat, muss trinken!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = NeverStart,
                colorEnd = NeverEnd
            )
        }

        is NeverHaveIEverContent -> {
            NeverHaveIEverCard(
                statement = content.statement,
                shots = content.shots,
                onNextClick = onNext
            )
        }

        is DrinkingGameExplanation -> {
            ExplanationCard(
                title = "Trinkspiel",
                explanation = "Führt die angezeigte Trinkaufgabe gemeinsam aus!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = DrinkStart,
                colorEnd = DrinkEnd
            )
        }

        is DrinkingGameContent -> {
            DrinkingGameCard(
                instruction = content.instruction,
                onNextClick = onNext
            )
        }

        is TaskExplanation -> {
            ExplanationCard(
                title = "Aufgaben",
                explanation = "Führt die angezeigte Aufgabe aus!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = CustomTaskStart,
                colorEnd = CustomTaskEnd
            )
        }

        is TaskContent -> {
            TaskCard(
                task = content.task,
                penaltyShots = content.penaltyShots,
                penaltyRemove = content.penaltyRemove,
                onNextClick = onNext,
                playerName = content.playerName
            )
        }

        is TimedTaskExplanation -> {
            ExplanationCard(
                title = "Aufgabe auf Zeit",
                explanation = "Diese Aufgabe muss innerhalb der vorgegebenen Zeit erfüllt werden. Der Timer startet wenn du auf START klickst!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = TaskStart,
                colorEnd = TaskEnd
            )
        }

        is TimedTaskContent -> {
            TimedTaskCard(
                task = content.task,
                seconds = content.seconds,
                penaltyShots = content.penaltyShots,
                penaltyRemove = content.penaltyRemove,
                onNextClick = onNext,
                playerName = content.playerName
            )
        }

        is EitherOrExplanation -> {
            ExplanationCard(
                title = "Würdest du lieber?",
                explanation = "Es werden zwei Möglichkeiten angezeigt. Auf 3 zeigen alle gleichzeitig, was sie lieber wählen: Daumen hoch für A, Daumen runter für B. Je nach Karte trinkt die Mehrheit oder die Minderheit!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = EitherOrStart,
                colorEnd = EitherOrEnd
            )
        }

        is EitherOrContent -> {
            EitherOrCard(
                optionA = content.optionA,
                optionB = content.optionB,
                loser = content.loser,
                shots = content.shots,
                remove = content.remove,
                onNextClick = onNext
            )
        }

        is EstimateExplanation -> {
            ExplanationCard(
                title = "Schätzfrage",
                explanation = "Es wird eine Schätzfrage gestellt. Jeder schätzt, ohne sich abzusprechen. Danach wird die Antwort aufgedeckt - wer am weitesten daneben liegt, bekommt die Strafe!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = EstimateStart,
                colorEnd = EstimateEnd
            )
        }

        is EstimateQuestionContent -> {
            EstimateQuestionCard(
                question = content.question,
                shots = content.shots,
                remove = content.remove,
                onRevealClick = { onContentChange(content.onReveal()) }
            )
        }

        is EstimateAnswerContent -> {
            EstimateAnswerCard(
                question = content.question,
                answer = content.answer,
                shots = content.shots,
                remove = content.remove,
                onNextClick = onNext
            )
        }

        is BombExplanation -> {
            ExplanationCard(
                title = "Bombe",
                explanation = "Eine Bombe mit verdecktem Timer! Wer das Handy hat, sagt etwas zur Aufgabe und gibt es sofort weiter. Niemand weiß, wann die Bombe hochgeht - wer das Handy dann hält, bekommt die Strafe!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = BombStart,
                colorEnd = BombEnd
            )
        }

        is BombContent -> {
            BombCard(
                task = content.task,
                minSeconds = content.minSeconds,
                maxSeconds = content.maxSeconds,
                shots = content.shots,
                remove = content.remove,
                onNextClick = onNext
            )
        }

        is RuleExplanation -> {
            ExplanationCard(
                title = "Neue Regel",
                explanation = "Diese Regel gilt ab jetzt für mehrere Runden. Wer die Regel bricht, muss trinken!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = RuleStart,
                colorEnd = RuleEnd
            )
        }

        is RuleContent -> {
            RuleCard(
                rule = content.rule,
                onNextClick = onNext,
                onRemoveClothing = onNext
            )
        }

        is RuleEndedContent -> {
            ExplanationCard(
                title = "Regel beendet",
                explanation = "Die Regel \"${content.rule}\" gilt nicht mehr!",
                onNextClick = onNext,
                colorStart = RuleStart,
                colorEnd = RuleEnd
            )
        }

        is SecretVotingExplanation -> {
            ExplanationCard(
                title = "Geheime Abstimmung",
                explanation = "Jetzt stimmt jeder Spieler geheim ab! Gebt das Handy nacheinander weiter - niemand darf die Abstimmung der anderen sehen. Am Ende wird das Ergebnis enthüllt und der Verlierer erhält eine Strafe!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = DangerStart,
                colorEnd = DangerEnd
            )
        }

        is SecretPollExplanation -> {
            ExplanationCard(
                title = "Geheime Umfrage",
                explanation = "Jetzt stimmt jeder Spieler geheim mit Ja oder Nein ab! Gebt das Handy nacheinander weiter - niemand darf die Abstimmung der anderen sehen. Am Ende wird eine Statistik angezeigt!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = SecretPollStart,
                colorEnd = SecretPollEnd
            )
        }

        is SecretVotingPassPhone -> {
            PassPhoneCard(
                title = "Geheime Abstimmung",
                playerName = content.voterName,
                playerIndex = content.voterIndex,
                totalPlayers = content.totalVoters,
                instruction = "Niemand darf zusehen!\nDrücke erst auf 'Bereit' wenn nur du das Handy siehst.",
                colorStart = DangerStart,
                colorEnd = DangerEnd,
                onReady = { onContentChange(content.onReady()) }
            )
        }

        is SecretPollPassPhone -> {
            PassPhoneCard(
                title = "Geheime Umfrage",
                playerName = content.voterName,
                playerIndex = content.voterIndex,
                totalPlayers = content.totalVoters,
                instruction = "Niemand darf zusehen!\nDrücke erst auf 'Bereit' wenn nur du das Handy siehst.",
                colorStart = SecretPollStart,
                colorEnd = SecretPollEnd,
                onReady = { onContentChange(content.onReady()) }
            )
        }

        is SecretVotingQuestion -> {
            val currentVoter = content.players[content.currentVoterIndex]
            SecretVotingCard(
                question = content.question,
                voterName = currentVoter.name,
                voterIndex = content.currentVoterIndex,
                totalVoters = content.players.size,
                players = content.players,
                onVote = { votedForName ->
                    onContentChange(content.onVote(votedForName))
                }
            )
        }

        is SecretPollQuestion -> {
            SecretPollCard(
                question = content.question,
                voterIndex = content.currentVoterIndex,
                totalVoters = content.totalVoters,
                onVote = { votedYes ->
                    onContentChange(content.onVote(votedYes))
                }
            )
        }

        is SecretVotingResult -> {
            SecretVotingResultCard(
                question = content.question,
                results = content.results,
                winners = content.winners,
                penaltyShots = content.penalty.shots,
                penaltyClothing = content.penalty.clothing,
                onNextClick = onNext
            )
        }

        is SecretPollResult -> {
            SecretPollResultCard(
                question = content.question,
                yesVotes = content.yesVotes,
                noVotes = content.noVotes,
                totalVoters = content.totalVoters,
                onNextClick = onNext
            )
        }

        is AnonymousQuestionExplanation -> {
            ExplanationCard(
                title = "Anonyme Fragen",
                explanation = "Jetzt kann jeder Spieler einem anderen Spieler eine anonyme Frage stellen. Gebt das Handy nacheinander weiter. Die Fragen werden später zufällig während des Spiels angezeigt - niemand weiß, wer die Frage gestellt hat!",
                onNextClick = { onContentChange(content.getNextContent()) },
                colorStart = AccentStart,
                colorEnd = AccentEnd
            )
        }

        is AnonymousQuestionPassPhone -> {
            PassPhoneCard(
                title = "Anonyme Frage",
                playerName = content.askerName,
                playerIndex = content.askerIndex,
                totalPlayers = content.totalAskers,
                instruction = "Du kannst jetzt eine anonyme Frage an jemanden stellen.\nDrücke erst auf 'Bereit' wenn nur du das Handy siehst.",
                colorStart = AccentStart,
                colorEnd = AccentEnd,
                onReady = { onContentChange(content.onReady()) }
            )
        }

        is AnonymousQuestionInput -> {
            AnonymousQuestionInputCard(
                askerName = content.askerName,
                askerIndex = content.askerIndex,
                totalAskers = content.totalAskers,
                players = content.players,
                onSubmit = { targetName, question ->
                    onContentChange(content.onSubmit(targetName, question))
                },
                onSkip = { onContentChange(content.onSkip()) }
            )
        }

        is AnonymousQuestionsDone -> {
            ExplanationCard(
                title = "Fertig!",
                explanation = "${content.questionCount} anonyme Fragen wurden gesammelt. Sie werden während des Spiels zufällig angezeigt!",
                onNextClick = onNext,
                colorStart = AccentStart,
                colorEnd = AccentEnd
            )
        }

        is AnonymousQuestionDisplay -> {
            AnonymousQuestionDisplayCard(
                targetName = content.targetName,
                question = content.question,
                questionIndex = content.questionIndex,
                totalQuestions = content.totalQuestions,
                onNextClick = onNext
            )
        }

        is CustomTaskExplanation -> {
            ExplanationCard(
                title = "Eigene Aufgaben",
                explanation = "Jetzt kann jeder Spieler eine eigene Aufgabe eingeben. Diese werden später zufällig an andere Spieler verteilt - niemand weiß, wer was geschrieben hat!",
                onNextClick = { onContentChange(content.onStart()) },
                colorStart = CustomTaskStart,
                colorEnd = CustomTaskEnd
            )
        }

        is CustomTaskPassPhone -> {
            PassPhoneCard(
                title = "Eigene Aufgabe",
                playerName = content.playerName,
                playerIndex = content.playerIndex,
                totalPlayers = content.totalPlayers,
                instruction = "Du kannst jetzt eine Aufgabe für die anderen erstellen.\nDrücke erst auf 'Bereit' wenn nur du das Handy siehst.",
                colorStart = CustomTaskStart,
                colorEnd = CustomTaskEnd,
                onReady = { onContentChange(content.onReady()) }
            )
        }

        is CustomTaskInputPrompt -> {
            CustomTaskInputCard(
                playerName = content.playerName,
                playerIndex = content.playerIndex,
                totalPlayers = content.totalPlayers,
                onTaskSubmit = { task -> onContentChange(content.onSubmit(task)) },
                onSkip = { onContentChange(content.onSkip()) }
            )
        }

        is CustomTasksDone -> {
            ExplanationCard(
                title = "Fertig!",
                explanation = "${content.taskCount} eigene Aufgaben wurden gesammelt. Sie werden während des Spiels zufällig verteilt!",
                onNextClick = onNext
            )
        }
    }
}

private fun getColorsForContent(content: GameContent?): Pair<Color, Color> {
    val explanationColors = Pair(ExplanationStart, ExplanationEnd)
    return when (content) {
        is TruthOrDareExplanation -> explanationColors
        is TruthOrDareChoice -> Pair(Purple500, Purple700)
        is TruthContent -> Pair(TruthStart, TruthEnd)
        is DareContent -> Pair(DareStart, DareEnd)
        is TimedDareContent -> Pair(DareStart, DareEnd)
        is WhoWouldRatherExplanation -> explanationColors
        is WouldYouRatherContent -> Pair(WhoWouldStart, WhoWouldEnd)
        is NeverHaveIEverExplanation -> explanationColors
        is NeverHaveIEverContent -> Pair(NeverStart, NeverEnd)
        is DrinkingGameExplanation -> explanationColors
        is DrinkingGameContent -> Pair(DrinkStart, DrinkEnd)
        is TaskExplanation -> explanationColors
        is TaskContent -> Pair(TaskStart, TaskEnd)
        is TimedTaskExplanation -> explanationColors
        is TimedTaskContent -> Pair(TaskStart, TaskEnd)
        is EitherOrExplanation -> explanationColors
        is EitherOrContent -> Pair(EitherOrStart, EitherOrEnd)
        is EstimateExplanation -> explanationColors
        is EstimateQuestionContent -> Pair(EstimateStart, EstimateEnd)
        is EstimateAnswerContent -> Pair(EstimateStart, EstimateEnd)
        is BombExplanation -> explanationColors
        is BombContent -> Pair(BombStart, BombEnd)
        is RuleExplanation -> explanationColors
        is RuleContent -> Pair(RuleStart, RuleEnd)
        is RuleEndedContent -> Pair(RuleStart, RuleEnd)
        is SecretVotingExplanation -> explanationColors
        is SecretVotingPassPhone -> Pair(DangerStart, DangerEnd)
        is SecretVotingQuestion -> Pair(DangerStart, DangerEnd)
        is SecretVotingResult -> Pair(DangerStart, DangerEnd)
        is SecretPollExplanation -> explanationColors
        is SecretPollPassPhone -> Pair(SecretPollStart, SecretPollEnd)
        is SecretPollQuestion -> Pair(SecretPollStart, SecretPollEnd)
        is SecretPollResult -> Pair(SecretPollStart, SecretPollEnd)
        is AnonymousQuestionExplanation -> explanationColors
        is AnonymousQuestionPassPhone -> Pair(AccentStart, AccentEnd)
        is AnonymousQuestionInput -> Pair(AccentStart, AccentEnd)
        is AnonymousQuestionsDone -> Pair(AccentStart, AccentEnd)
        is AnonymousQuestionDisplay -> Pair(AccentStart, AccentEnd)
        is CustomTaskExplanation -> explanationColors
        is CustomTaskPassPhone -> Pair(CustomTaskStart, CustomTaskEnd)
        is CustomTaskInputPrompt -> Pair(CustomTaskStart, CustomTaskEnd)
        is CustomTasksDone -> Pair(CustomTaskStart, CustomTaskEnd)
        else -> Pair(DarkBackground, DarkSurface)
    }
}
