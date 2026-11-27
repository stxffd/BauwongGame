package de.stefandrexler.bauwonggame.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.ui.theme.*
import kotlinx.coroutines.delay
import de.stefandrexler.bauwonggame.model.Person

@Composable
fun TruthOrDareChoiceCard(
    player: Person?,
    requestTruth: (Person?) -> Unit,
    requestDare: (Person?) -> Unit,
    canSelectTruth: Boolean = true,
    canSelectDare: Boolean = true,
    modifier: Modifier = Modifier
) {
    val playerName = player?.name ?: "Jemand"
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "WAHRHEIT ODER PFLICHT",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = playerName,
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "ist dran!",
            fontSize = 24.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(64.dp))

        // Wahrheit Button
        Button(
            onClick = { requestTruth(player) },
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(
                    if (canSelectTruth) {
                        Brush.horizontalGradient(listOf(TruthStart, TruthEnd))
                    } else {
                        Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray))
                    },
                    RoundedCornerShape(20.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(20.dp),
            enabled = canSelectTruth
        ) {
            Text(
                text = if (canSelectTruth) "WAHRHEIT" else "WAHRHEIT (Max. erreicht)",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pflicht Button
        Button(
            onClick = { requestDare(player) },
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(
                    if (canSelectDare) {
                        Brush.horizontalGradient(listOf(DareStart, DareEnd))
                    } else {
                        Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray))
                    },
                    RoundedCornerShape(20.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(20.dp),
            enabled = canSelectDare
        ) {
            Text(
                text = if (canSelectDare) "PFLICHT" else "PFLICHT (Max. erreicht)",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== WAHRHEIT KARTE ====================

@Composable
fun TruthCard(
    playerName: String,
    question: String,
    onNextClick: () -> Unit,
    onDrinkShots: () -> Unit,
    onRemoveClothing: () -> Unit,
    altShots: Int = 0,
    altRemoveCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val hasAlternatives = altShots > 0 || altRemoveCount > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "WAHRHEIT",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = playerName,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Frage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = question,
                fontSize = 22.sp,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Ersatzaufgaben - nur wenn vorhanden
        if (hasAlternatives) {
            Text(
                text = "Oder stattdessen:",
                fontSize = 14.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (altShots > 0) {
                    OutlinedButton(
                        onClick = onDrinkShots,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altShots Shot${if (altShots > 1) "s" else ""}", fontSize = 14.sp)
                    }
                }
                if (altRemoveCount > 0) {
                    OutlinedButton(
                        onClick = onRemoveClothing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altRemoveCount Kleidungsstück${if (altRemoveCount > 1) "e" else ""}", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Weiter Button
        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(TruthStart, TruthEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== PFLICHT KARTE ====================

@Composable
fun DareCard(
    playerName: String,
    challenge: String,
    onNextClick: () -> Unit,
    onDrinkShots: () -> Unit,
    onRemoveClothing: () -> Unit,
    altShots: Int = 0,
    altRemoveCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val hasAlternatives = altShots > 0 || altRemoveCount > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PFLICHT",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = playerName,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Aufgabe
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = challenge,
                fontSize = 22.sp,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Ersatzaufgaben - nur wenn vorhanden
        if (hasAlternatives) {
            Text(
                text = "Oder stattdessen:",
                fontSize = 14.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (altShots > 0) {
                    OutlinedButton(
                        onClick = onDrinkShots,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altShots Shot${if (altShots > 1) "s" else ""}", fontSize = 14.sp)
                    }
                }
                if (altRemoveCount > 0) {
                    OutlinedButton(
                        onClick = onRemoveClothing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altRemoveCount Kleidungsstück${if (altRemoveCount > 1) "e" else ""}", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Weiter Button
        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(DareStart, DareEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== PFLICHT AUF ZEIT KARTE ====================

@Composable
fun TimedDareCard(
    playerName: String,
    challenge: String,
    seconds: Int,
    onNextClick: () -> Unit,
    onDrinkShots: () -> Unit,
    onRemoveClothing: () -> Unit,
    altShots: Int = 0,
    altRemoveCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val hasAlternatives = altShots > 0 || altRemoveCount > 0
    var timeLeft by remember { mutableFloatStateOf(seconds.toFloat()) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, isPaused) {
        if (isRunning && !isFinished && !isPaused) {
            while (timeLeft > 0 && isRunning && !isPaused) {
                delay(100)
                timeLeft -= 0.1f
            }
            if (timeLeft <= 0) {
                isFinished = true
                isRunning = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PFLICHT AUF ZEIT",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = playerName,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Timer
        Text(
            text = if (isFinished) "ZEIT UM!" else String.format(java.util.Locale.US, "%.1f", timeLeft.coerceAtLeast(0f)),
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                isFinished -> ErrorRed
                timeLeft <= 5 -> ErrorRed
                isPaused -> TextMuted
                else -> TextWhite
            },
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Aufgabe
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = challenge,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 30.sp,
                modifier = Modifier.padding(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Kontroll-Buttons wenn Timer läuft oder pausiert
        if (isRunning || isPaused) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = { isPaused = !isPaused },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPaused) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                ) {
                    if (isPaused) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Fortsetzen",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Text(
                            text = "❚❚",
                            fontSize = 24.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                FilledIconButton(
                    onClick = {
                        timeLeft = seconds.toFloat()
                        isRunning = true
                        isPaused = false
                        isFinished = false
                    },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Neustart",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                FilledIconButton(
                    onClick = {
                        isRunning = false
                        isPaused = false
                        isFinished = true
                    },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ErrorRed
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stopp",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Ersatzaufgaben - nur wenn vorhanden UND Timer noch nicht gestartet
        if (hasAlternatives && !isRunning && !isFinished) {
            Text(
                text = "Oder stattdessen:",
                fontSize = 14.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (altShots > 0) {
                    OutlinedButton(
                        onClick = onDrinkShots,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altShots Shot${if (altShots > 1) "s" else ""}", fontSize = 14.sp)
                    }
                }
                if (altRemoveCount > 0) {
                    OutlinedButton(
                        onClick = onRemoveClothing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                    ) {
                        Text("$altRemoveCount Kleidungsstück${if (altRemoveCount > 1) "e" else ""}", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Haupt-Button
        Button(
            onClick = {
                when {
                    isFinished -> onNextClick()
                    !isRunning && !isPaused -> {
                        isRunning = true
                        isPaused = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(TaskStart, TaskEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp),
            enabled = !isRunning || isFinished
        ) {
            Text(
                text = when {
                    isFinished -> "WEITER"
                    isRunning && !isPaused -> "LÄUFT..."
                    isPaused -> "PAUSIERT"
                    else -> "START"
                },
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== WER WÜRDE EHER KARTE ====================

@Composable
fun WhoWouldRatherCard(
    question: String,
    loserShots: Int = 1,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "WER WÜRDE EHER?",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Die Gruppe entscheidet!",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Frage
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
                modifier = Modifier.padding(32.dp)
            ) {
                Text(
                    text = "Wer würde eher...",
                    fontSize = 18.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = question,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp
                )

                // Strafe für den Verlierer anzeigen
                if (loserShots > 0) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DrinkStart.copy(alpha = 0.3f))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Der Verlierer trinkt $loserShots ${if (loserShots == 1) "Schluck" else "Schlücke"}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))


        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(WhoWouldStart, WhoWouldEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== ICH HAB NOCH NIE KARTE ====================

@Composable
fun NeverHaveIEverCard(
    statement: String,
    shots: Int = 1,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drinkingInfo = "Wer es getan hat, trinkt $shots ${if (shots == 1) "Schluck" else "Schlücke"}!"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ICH HAB NOCH NIE",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Trinkregel anzeigen
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(NeverStart.copy(alpha = 0.3f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = drinkingInfo,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Statement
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
                modifier = Modifier.padding(32.dp)
            ) {
                Text(
                    text = "Ich hab noch nie...",
                    fontSize = 18.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = statement,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))


        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(NeverStart, NeverEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== TRINKSPIEL KARTE ====================

@Composable
fun DrinkingGameCard(
    instruction: String,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TRINKSPIEL",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Anweisung
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = instruction,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                modifier = Modifier.padding(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))


        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(DrinkStart, DrinkEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== AUFGABE KARTE ====================

@Composable
fun TaskCard(
    task: String,
    penaltyShots: Int = 0,
    penaltyRemove: Int = 0,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerName: String? = null
) {
    val hasPenalty = penaltyShots > 0 || penaltyRemove > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AUFGABE",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        PlayerTurnLabel(playerName)

        Spacer(modifier = Modifier.height(32.dp))

        // Aufgabe
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = task,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                modifier = Modifier.padding(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Strafe anzeigen, wenn vorhanden
        if (hasPenalty) {
            Text(
                text = "Strafe bei Verweigerung:",
                fontSize = 16.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (penaltyShots > 0) {
                    Text(
                        text = "$penaltyShots Shot${if (penaltyShots > 1) "s" else ""}",
                        fontSize = 18.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (penaltyShots > 0 && penaltyRemove > 0) {
                    Text(
                        text = " oder ",
                        fontSize = 16.sp,
                        color = TextMuted
                    )
                }
                if (penaltyRemove > 0) {
                    Text(
                        text = "$penaltyRemove Kleidungsstück${if (penaltyRemove > 1) "e" else ""} ausziehen",
                        fontSize = 18.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(CustomTaskStart, CustomTaskEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Zeigt unter dem Titel, wer bei einer Aufgabe dran ist. Ohne Namen (= alle) wird nichts angezeigt. */
@Composable
private fun PlayerTurnLabel(playerName: String?) {
    if (playerName == null) return
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "$playerName ist dran!",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = TextWhite,
        textAlign = TextAlign.Center
    )
}

// ==================== AUFGABE AUF ZEIT KARTE ====================

@Composable
fun TimedTaskCard(
    task: String,
    seconds: Int,
    penaltyShots: Int = 0,
    penaltyRemove: Int = 0,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerName: String? = null
) {
    val hasPenalty = penaltyShots > 0 || penaltyRemove > 0
    var timeLeft by remember { mutableFloatStateOf(seconds.toFloat()) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, isPaused) {
        if (isRunning && !isFinished && !isPaused) {
            while (timeLeft > 0 && isRunning && !isPaused) {
                delay(100)
                timeLeft -= 0.1f
            }
            if (timeLeft <= 0) {
                isFinished = true
                isRunning = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AUFGABE AUF ZEIT",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        PlayerTurnLabel(playerName)

        Spacer(modifier = Modifier.height(24.dp))

        // Timer
        Text(
            text = if (isFinished) "ZEIT UM!" else String.format(java.util.Locale.US, "%.1f", timeLeft.coerceAtLeast(0f)),
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                isFinished -> ErrorRed
                timeLeft <= 5 -> ErrorRed
                isPaused -> TextMuted
                else -> TextWhite
            },
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Aufgabe
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = task,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Kontroll-Buttons wenn Timer läuft oder pausiert
        if (isRunning || isPaused) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pause/Fortsetzen Button
                FilledIconButton(
                    onClick = { isPaused = !isPaused },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isPaused) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                ) {
                    if (isPaused) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Fortsetzen",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        // Pause symbol using two vertical bars
                        Text(
                            text = "❚❚",
                            fontSize = 24.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Neustart Button
                FilledIconButton(
                    onClick = {
                        timeLeft = seconds.toFloat()
                        isRunning = true
                        isPaused = false
                        isFinished = false
                    },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Neustart",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Abbrechen/Überspringen Button
                FilledIconButton(
                    onClick = {
                        isRunning = false
                        isPaused = false
                        isFinished = true
                    },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ErrorRed
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stopp",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Strafe anzeigen, wenn vorhanden und Timer noch nicht gestartet
        if (hasPenalty && !isRunning && !isFinished) {
            Text(
                text = "Strafe bei Verweigerung:",
                fontSize = 16.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (penaltyShots > 0) {
                    Text(
                        text = "$penaltyShots Shot${if (penaltyShots > 1) "s" else ""}",
                        fontSize = 18.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (penaltyShots > 0 && penaltyRemove > 0) {
                    Text(
                        text = " oder ",
                        fontSize = 16.sp,
                        color = TextMuted
                    )
                }
                if (penaltyRemove > 0) {
                    Text(
                        text = "$penaltyRemove Kleidungsstück${if (penaltyRemove > 1) "e" else ""} ausziehen",
                        fontSize = 18.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Haupt-Button
        Button(
            onClick = {
                when {
                    isFinished -> onNextClick()
                    !isRunning && !isPaused -> {
                        isRunning = true
                        isPaused = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(TaskStart, TaskEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp),
            enabled = !isRunning || isFinished
        ) {
            Text(
                text = when {
                    isFinished -> "WEITER"
                    isRunning && !isPaused -> "LÄUFT..."
                    isPaused -> "PAUSIERT"
                    else -> "START"
                },
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Überspringen-Button (immer sichtbar)
        if (!isFinished) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onNextClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aufgabe überspringen",
                    fontSize = 14.sp,
                    color = TextMuted
                )
            }
        }
    }
}

// ==================== EIGENE AUFGABEN EINGABE ====================

@Composable
fun CustomTaskInputCard(
    playerName: String,
    playerIndex: Int,
    totalPlayers: Int,
    onTaskSubmit: (String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var taskText by remember(playerName) { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (playerIndex == 0) {
            Text(
                text = "EIGENE AUFGABEN",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardBackground)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Jeder gibt eine Aufgabe für einen Spieler ein.\nDiese werden später zufällig als normale Pflichten verteilt - niemand weiß, wer was geschrieben hat!",
                    fontSize = 16.sp,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        } else {
            Spacer(modifier = Modifier.height(48.dp))
        }

        // Fortschritt
        Text(
            text = "Spieler ${playerIndex + 1} von $totalPlayers",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Spielername
        Text(
            text = playerName,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Eingabefeld
        OutlinedTextField(
            value = taskText,
            onValueChange = { taskText = it },
            label = { Text("Deine Aufgabe eingeben...") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = CustomTaskStart,
                unfocusedBorderColor = TextMuted,
                focusedLabelColor = CustomTaskStart,
                unfocusedLabelColor = TextMuted,
                cursorColor = CustomTaskStart,
                focusedContainerColor = CardBackground,
                unfocusedContainerColor = CardBackground
            ),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onTaskSubmit(taskText) },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(CustomTaskStart, CustomTaskEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (playerIndex == totalPlayers - 1) "FERTIG" else "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Überspringen Button
        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Überspringen",
                fontSize = 16.sp,
                color = TextMuted
            )
        }
    }
}

// ==================== ALTE GAMECARD FÜR KOMPATIBILITÄT ====================

@Composable
fun GameCard(
    title: String,
    content: String,
    colorStart: Color,
    colorEnd: Color,
    alternativeText: String? = null,
    onAlternativeClick: (() -> Unit)? = null,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = content,
                fontSize = 22.sp,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp,
                modifier = Modifier.padding(24.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (alternativeText != null && onAlternativeClick != null) {
                Button(
                    onClick = onAlternativeClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorStart.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = alternativeText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Button(
                onClick = onNextClick,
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
                    text = "WEITER",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ==================== ERKLÄRUNG KARTE ====================

@Composable
fun ExplanationCard(
    title: String,
    explanation: String,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    colorStart: Color = ExplanationStart,
    colorEnd: Color = ExplanationEnd
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Erklärung
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = explanation,
                fontSize = 20.sp,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 30.sp,
                modifier = Modifier.padding(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onNextClick,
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
                text = "VERSTANDEN",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== REGEL KARTE ====================

@Composable
fun RuleCard(
    rule: String,
    onNextClick: () -> Unit,
    onRemoveClothing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "REGEL",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Neue Regel aktiv!",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Regel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rule,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                modifier = Modifier.padding(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Diese Regel gilt für die nächsten Aufgaben!",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(RuleStart, RuleEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "VERSTANDEN",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== GEHEIME ABSTIMMUNG KARTE ====================

@Composable
fun SecretVotingCard(
    question: String,
    voterName: String,
    voterIndex: Int,
    totalVoters: Int,
    players: List<Person>,
    onVote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GEHEIME ABSTIMMUNG",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Spieler ${voterIndex + 1} von $totalVoters",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Spielername groß
        Text(
            text = voterName,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "stimmt geheim ab!",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Frage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = question,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Wähle eine Person:",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Spieler-Buttons - scrollbar falls viele Spieler
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            players.filter { it.name != voterName }.forEach { player ->
                Button(
                    onClick = { onVote(player.name) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardBackground
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = player.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ==================== ABSTIMMUNGS-ERGEBNIS KARTE ====================

@Composable
fun SecretVotingResultCard(
    question: String,
    results: Map<String, Int>,
    winners: List<String>,
    penaltyShots: Int,
    penaltyClothing: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedResults = results.entries.sortedByDescending { it.value }
    val isTie = winners.size > 1
    val winnerVotes = winners.firstOrNull()?.let { results[it] } ?: 0
    fun votesText(votes: Int) = "$votes ${if (votes == 1) "Stimme" else "Stimmen"}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ERGEBNIS",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Frage
        Text(
            text = question,
            fontSize = 18.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Gewinner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(DangerStart, DangerEnd)))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isTie) {
                    Text(
                        text = "GLEICHSTAND!",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = winners.joinToString(" & "),
                    fontSize = if (isTie) 28.sp else 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isTie) "je ${votesText(winnerVotes)}" else votesText(winnerVotes),
                    fontSize = 18.sp,
                    color = TextWhite.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Statistik
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sortedResults.forEach { (name, votes) ->
                    val isWinner = name in winners
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            fontSize = 16.sp,
                            color = if (isWinner) Color(0xFFFF6B6B) else TextWhite,
                            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = votesText(votes),
                            fontSize = 16.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Strafe anzeigen
        if (penaltyShots > 0 || penaltyClothing > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33FF6B6B))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isTie) "STRAFE FÜR ALLE ${winners.size}" else "STRAFE FÜR ${winners.joinToString()}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD3C5C5),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (penaltyShots > 0) {
                            Text(
                                text = "$penaltyShots Shot${if (penaltyShots > 1) "s" else ""}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                        if (penaltyShots > 0 && penaltyClothing > 0) {
                            Text(
                                text = "ODER",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                        }
                        if (penaltyClothing > 0) {
                            Text(
                                text = "$penaltyClothing Kleidungsstück${if (penaltyClothing > 1) "e" else ""}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(DangerStart, DangerEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== PREVIEWS ====================

// ==================== HANDY WEITERGEBEN KARTE ====================

@Composable
fun PassPhoneCard(
    title: String,
    playerName: String,
    playerIndex: Int,
    totalPlayers: Int,
    instruction: String,
    colorStart: Color,
    colorEnd: Color,
    onReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Spieler ${playerIndex + 1} von $totalPlayers",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "Gib das Handy an",
            fontSize = 20.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = playerName,
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = instruction,
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onReady,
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
                text = "ICH BIN BEREIT",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== ANONYME FRAGEN EINGABE KARTE ====================

@Composable
fun AnonymousQuestionInputCard(
    askerName: String,
    askerIndex: Int,
    totalAskers: Int,
    players: List<Person>,
    onSubmit: (targetName: String, question: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPlayer by remember(askerName) { mutableStateOf<String?>(null) }
    var questionText by remember(askerName) { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ANONYME FRAGE",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Spieler ${askerIndex + 1} von $totalAskers",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = askerName,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = "stellt eine anonyme Frage",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Spieler auswählen
        Text(
            text = "Wähle, wem du die Frage stellen willst:",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Horizontal scrollbare Liste mit Spieler-Buttons
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(players.filter { it.name != askerName }) { player ->
                val isSelected = selectedPlayer == player.name
                Button(
                    onClick = { selectedPlayer = player.name },
                    modifier = Modifier
                        .width(140.dp)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Color(0xFF9333EA) else CardBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = if (isSelected) null else BorderStroke(1.dp, TextMuted.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = player.name,
                        fontSize = 18.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Frage eingeben
        OutlinedTextField(
            value = questionText,
            onValueChange = { questionText = it },
            label = { Text("Deine anonyme Frage...") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = Color(0xFF9333EA),
                unfocusedBorderColor = TextMuted,
                focusedLabelColor = Color(0xFF9333EA),
                unfocusedLabelColor = TextMuted,
                cursorColor = Color(0xFF9333EA),
                focusedContainerColor = CardBackground,
                unfocusedContainerColor = CardBackground
            ),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (selectedPlayer != null && questionText.isNotBlank()) {
                    onSubmit(selectedPlayer!!, questionText)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(AccentStart, AccentEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp),
            enabled = selectedPlayer != null && questionText.isNotBlank()
        ) {
            Text(
                text = if (askerIndex == totalAskers - 1) "FERTIG" else "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Überspringen Button
        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Überspringen",
                fontSize = 16.sp,
                color = TextMuted
            )
        }
    }
}

// ==================== ANONYME FRAGE ANZEIGE KARTE ====================

@Composable
fun AnonymousQuestionDisplayCard(
    targetName: String,
    question: String,
    questionIndex: Int,
    totalQuestions: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ANONYME FRAGE",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Frage $questionIndex von $totalQuestions",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // An wen die Frage geht
        Text(
            text = "An:",
            fontSize = 16.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Text(
            text = targetName,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextWhite,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Die Frage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = question,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                modifier = Modifier.padding(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Diese Frage wurde anonym gestellt!",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(listOf(AccentStart, AccentEnd)),
                    RoundedCornerShape(16.dp)
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== ACTUAL PREVIEWS ====================

@Preview(showBackground = true, backgroundColor = 0xFF8B5CF6)
@Composable
fun TruthOrDareChoiceCardPreview() {
    BauwongGameTheme {
        TruthOrDareChoiceCard(
            player = Person("Max", Gender.MALE),
            requestTruth = { },
            requestDare = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF8B5CF6)
@Composable
fun TruthCardPreview() {
    BauwongGameTheme {
        TruthCard(
            playerName = "Max",
            question = "Beispielfrage",
            onNextClick = { },
            onDrinkShots = { },
            onRemoveClothing = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEC4899)
@Composable
fun DareCardPreview() {
    BauwongGameTheme {
        DareCard(
            playerName = "Anna",
            challenge = "Beispielaufgabe",
            onNextClick = { },
            onDrinkShots = { },
            onRemoveClothing = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF59E0B)
@Composable
fun TimedTaskCardPreview() {
    BauwongGameTheme {
        TimedTaskCard(
            task = "Beispielaufgabe auf Zeit",
            seconds = 20,
            onNextClick = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEC4899)
@Composable
fun CustomTaskInputCardPreview() {
    BauwongGameTheme {
        CustomTaskInputCard(
            playerName = "Max",
            playerIndex = 0,
            totalPlayers = 3,
            onTaskSubmit = { },
            onSkip = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF4CAF50)
@Composable
fun ExplanationCardPreview() {
    BauwongGameTheme {
        ExplanationCard(
            title = "Wie man spielt",
            explanation = "Jeder Spieler ist nacheinander an der Reihe. Wähle Wahrheit oder Pflicht. Bei Wahrheit beantworte die Frage ehrlich. Bei Pflicht führe die Aufgabe aus. Viel Spaß!",
            onNextClick = { }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF4CAF50)
@Composable
fun RuleCardPreview() {
    BauwongGameTheme {
        RuleCard(
            rule = "Beispielregel",
            onNextClick = { },
            onRemoveClothing = { }
        )
    }
}

// ==================== SECRET POLL COMPONENTS ====================

@Composable
fun SecretPollCard(
    question: String,
    voterIndex: Int,
    totalVoters: Int,
    onVote: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GEHEIME UMFRAGE",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Spieler ${voterIndex + 1} von $totalVoters",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Frage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = question,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Ja/Nein Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { onVote(false) },
                modifier = Modifier
                    .weight(1f)
                    .height(70.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFEF4444)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "NEIN",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Button(
                onClick = { onVote(true) },
                modifier = Modifier
                    .weight(1f)
                    .height(70.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10B981)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "JA",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Niemand kann deine Antwort sehen!",
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            fontStyle = FontStyle.Italic
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SecretPollResultCard(
    question: String,
    yesVotes: Int,
    noVotes: Int,
    totalVoters: Int,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val yesPercentage = if (totalVoters > 0) (yesVotes.toFloat() / totalVoters * 100).toInt() else 0
    val noPercentage = if (totalVoters > 0) (noVotes.toFloat() / totalVoters * 100).toInt() else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "UMFRAGE ERGEBNIS",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Frage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = question,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = TextWhite,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Statistik
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // JA Ergebnis
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF10B981))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JA",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$yesVotes Stimme${if (yesVotes != 1) "n" else ""}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = "$yesPercentage%",
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // NEIN Ergebnis
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEF4444))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEIN",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$noVotes Stimme${if (noVotes != 1) "n" else ""}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = "$noPercentage%",
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Weiter Button
        Button(
            onClick = onNextClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SecretPollStart
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "WEITER",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

