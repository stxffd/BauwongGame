package de.stefandrexler.bauwonggame.ui.components

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.stefandrexler.bauwonggame.config.GameConfig
import de.stefandrexler.bauwonggame.game.EitherOrLoser
import de.stefandrexler.bauwonggame.game.penaltySentence
import de.stefandrexler.bauwonggame.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

// ==================== GEMEINSAME BAUSTEINE ====================

@Composable
private fun PenaltyChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DrinkStart.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = TextWhite,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GradientButton(
    text: String,
    colorStart: Color,
    colorEnd: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(
                Brush.horizontalGradient(listOf(colorStart, colorEnd)),
                RoundedCornerShape(16.dp)
            ),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ==================== WÜRDEST DU LIEBER ====================

@Composable
fun EitherOrCard(
    optionA: String,
    optionB: String,
    loser: EitherOrLoser,
    shots: Int,
    remove: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subject = if (loser == EitherOrLoser.MINORITY) "Die Minderheit" else "Die Mehrheit"
    val penalty = penaltySentence(subject, shots, remove)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "WÜRDEST DU LIEBER?",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Auf 3 zeigen alle gleichzeitig: Daumen hoch = A, Daumen runter = B",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        EitherOrOption(
            label = "A",
            text = optionA,
            colorStart = EitherOrAStart,
            colorEnd = EitherOrAEnd,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = "ODER",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        EitherOrOption(
            label = "B",
            text = optionB,
            colorStart = EitherOrBStart,
            colorEnd = EitherOrBEnd,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (penalty != null) {
            PenaltyChip(penalty)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bei Gleichstand passiert nichts.",
                fontSize = 13.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        GradientButton("WEITER", EitherOrStart, EitherOrEnd, onNextClick)
    }
}

@Composable
private fun EitherOrOption(
    label: String,
    text: String,
    colorStart: Color,
    colorEnd: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.horizontalGradient(listOf(colorStart, colorEnd))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 30.sp
            )
        }
    }
}

// ==================== SCHÄTZFRAGE ====================

@Composable
fun EstimateQuestionCard(
    question: String,
    shots: Int,
    remove: Int,
    onRevealClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val penalty = penaltySentence("Wer am weitesten daneben liegt,", shots, remove)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SCHÄTZFRAGE",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Alle schätzen, ohne sich abzusprechen!",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp)
            ) {
                Text(
                    text = question,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp
                )
                if (penalty != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    PenaltyChip(penalty)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        GradientButton("AUFLÖSEN", EstimateStart, EstimateEnd, onRevealClick)
    }
}

@Composable
fun EstimateAnswerCard(
    question: String,
    answer: String,
    shots: Int,
    remove: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val penalty = penaltySentence("Wer am weitesten daneben liegt,", shots, remove)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "DIE ANTWORT",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp)
            ) {
                Text(
                    text = question,
                    fontSize = 16.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = answer,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = 48.sp
                )
                if (penalty != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    PenaltyChip(penalty)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        GradientButton("WEITER", EstimateStart, EstimateEnd, onNextClick)
    }
}

// ==================== BOMBE ====================

private const val BOMB_READY = 0
private const val BOMB_TICKING = 1
private const val BOMB_EXPLODED = 2

@Composable
fun BombCard(
    task: String,
    minSeconds: Int,
    maxSeconds: Int,
    shots: Int,
    remove: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val penalty = penaltySentence("Wer das Handy hält,", shots, remove)

    // Zustand überlebt Drehen des Handys - die Bombe läuft dann einfach weiter
    var phase by rememberSaveable { mutableIntStateOf(BOMB_READY) }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var explodesAt by rememberSaveable { mutableLongStateOf(0L) }
    var pulse by remember { mutableStateOf(false) }

    // Während die Bombe tickt, darf der Bildschirm nicht ausgehen und Zurück ist gesperrt
    BackHandler(enabled = phase == BOMB_TICKING) { }
    DisposableEffect(phase) {
        view.keepScreenOn = phase == BOMB_TICKING
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(phase) {
        if (phase != BOMB_TICKING) return@LaunchedEffect
        val totalMs = (explodesAt - startedAt).coerceAtLeast(1L)
        while (true) {
            val now = SystemClock.elapsedRealtime()
            val remaining = explodesAt - now
            if (remaining <= 0) {
                vibrateExplosion(context)
                phase = BOMB_EXPLODED
                return@LaunchedEffect
            }
            vibrateTick(context)
            pulse = !pulse
            // Gleichmäßiger Puls, im letzten Anteil der Zeit schneller
            val fraction = remaining.toDouble() / totalMs
            val fast = GameConfig.BOMB_ACCELERATE_FRACTION > 0 && fraction < GameConfig.BOMB_ACCELERATE_FRACTION
            delay(minOf(if (fast) 300L else 800L, remaining))
        }
    }

    val flash = remember { Animatable(0f) }
    LaunchedEffect(phase) {
        if (phase == BOMB_EXPLODED) {
            flash.snapTo(0.8f)
            flash.animateTo(0f, tween(900))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BOMBE",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val bombScale by animateFloatAsState(
                targetValue = when {
                    phase == BOMB_EXPLODED -> 1.4f
                    phase == BOMB_TICKING && pulse -> 1.2f
                    else -> 1f
                },
                animationSpec = tween(250),
                label = "bombScale"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardBackground),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp)
                ) {
                    Text(
                        text = if (phase == BOMB_EXPLODED) "💥" else "💣",
                        fontSize = 96.sp,
                        modifier = Modifier.scale(bombScale)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    when (phase) {
                        BOMB_READY -> {
                            Text(
                                text = task,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextWhite,
                                textAlign = TextAlign.Center,
                                lineHeight = 34.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Wer das Handy hat, sagt etwas dazu und gibt es sofort weiter. Wen die Bombe erwischt, verliert!",
                                fontSize = 15.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        BOMB_TICKING -> {
                            Text(
                                text = "Weitergeben!",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = task,
                                fontSize = 18.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        else -> {
                            Text(
                                text = "BUMM!",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Wer das Handy hält, hat verloren!",
                                fontSize = 18.sp,
                                color = TextWhite,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (phase != BOMB_TICKING && penalty != null) {
                        Spacer(modifier = Modifier.height(20.dp))
                        PenaltyChip(penalty)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when (phase) {
                BOMB_READY -> GradientButton("BOMBE SCHARFSCHALTEN", BombStart, BombEnd) {
                    val lo = minSeconds.coerceAtLeast(1)
                    val hi = maxSeconds.coerceAtLeast(lo)
                    val seconds = lo + Random.nextDouble() * (hi - lo)
                    startedAt = SystemClock.elapsedRealtime()
                    explodesAt = startedAt + (seconds * 1000).toLong()
                    phase = BOMB_TICKING
                }
                BOMB_EXPLODED -> GradientButton("WEITER", BombStart, BombEnd, onNextClick)
                else -> Spacer(modifier = Modifier.height(64.dp)) // Kein Button, solange die Bombe tickt
            }
        }

        // Roter Blitz bei der Explosion (fängt keine Klicks ab)
        if (flash.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ErrorRed.copy(alpha = flash.value))
            )
        }
    }
}

// ==================== VIBRATION ====================

private fun vibrator(context: Context): Vibrator? {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    return vibrator?.takeIf { it.hasVibrator() }
}

private fun vibrateTick(context: Context) {
    vibrator(context)?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
}

private fun vibrateExplosion(context: Context) {
    vibrator(context)?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 100, 700), -1))
}

// ==================== PREVIEWS (nur neutrale Platzhalter) ====================

@Preview(showBackground = true)
@Composable
private fun EitherOrCardPreview() {
    BauwongGameTheme {
        Box(Modifier.background(Brush.verticalGradient(listOf(EitherOrStart, EitherOrEnd)))) {
            EitherOrCard(
                optionA = "Beispiel-Option A",
                optionB = "Beispiel-Option B",
                loser = EitherOrLoser.MINORITY,
                shots = 2,
                remove = 1,
                onNextClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EstimateAnswerCardPreview() {
    BauwongGameTheme {
        Box(Modifier.background(Brush.verticalGradient(listOf(EstimateStart, EstimateEnd)))) {
            EstimateAnswerCard(
                question = "Beispiel-Schätzfrage",
                answer = "42 Beispieleinheiten",
                shots = 2,
                remove = 0,
                onNextClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BombCardPreview() {
    BauwongGameTheme {
        Box(Modifier.background(Brush.verticalGradient(listOf(BombStart, BombEnd)))) {
            BombCard(
                task = "Beispiel-Aufgabe",
                minSeconds = 15,
                maxSeconds = 30,
                shots = 2,
                remove = 1,
                onNextClick = {}
            )
        }
    }
}
