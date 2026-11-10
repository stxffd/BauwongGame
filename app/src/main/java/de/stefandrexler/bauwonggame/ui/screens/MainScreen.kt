package de.stefandrexler.bauwonggame.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import de.stefandrexler.bauwonggame.game.GameEngine
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.ui.theme.*

@Composable
fun MainScreen(
    onStartGame: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
    onPeople: () -> Unit
) {
    val context = LocalContext.current
    val hasActiveGame = GameEngine.hasActiveGame()

    // Check player count before starting
    val checkAndStartGame: () -> Unit = {
        val playerCount = PeopleRepository.getAll().size
        if (playerCount < 2) {
            Toast.makeText(
                context,
                "Mindestens 2 Spieler erforderlich! Bitte füge weitere Spieler hinzu.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            onStartGame()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackground, DarkSecondary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            // Titel mit Glow-Effekt
            Text(
                text = "Truth",
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Pink500,
                textAlign = TextAlign.Center
            )
            Text(
                text = "or",
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Dare",
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple500,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(64.dp))

            // Spiel fortsetzen oder starten
            if (hasActiveGame) {
                MainMenuButton(
                    text = "SPIEL FORTSETZEN",
                    colorStart = Purple500,
                    colorEnd = Pink500,
                    isPrimary = true,
                    onClick = checkAndStartGame
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Neues Spiel starten
                MainMenuButton(
                    text = "NEUES SPIEL",
                    colorStart = Color(0xFF6B7280),
                    colorEnd = Color(0xFF4B5563),
                    isPrimary = false,
                    onClick = onNewGame
                )
            } else {
                MainMenuButton(
                    text = "SPIEL STARTEN",
                    colorStart = Purple500,
                    colorEnd = Pink500,
                    isPrimary = true,
                    onClick = checkAndStartGame
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Personen Button
            MainMenuButton(
                text = "PERSONEN",
                colorStart = NeverStart,
                colorEnd = NeverEnd,
                isPrimary = false,
                onClick = onPeople
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Einstellungen Button
            MainMenuButton(
                text = "EINSTELLUNGEN",
                colorStart = WhoWouldStart,
                colorEnd = WhoWouldEnd,
                isPrimary = false,
                onClick = onSettings
            )
        }
    }
}

@Composable
private fun MainMenuButton(
    text: String,
    colorStart: Color,
    colorEnd: Color,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    val height = if (isPrimary) 72.dp else 60.dp
    val fontSize = if (isPrimary) 22.sp else 18.sp
    val cornerRadius = if (isPrimary) 36.dp else 30.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .shadow(
                elevation = if (isPrimary) 16.dp else 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = colorStart.copy(alpha = 0.4f),
                spotColor = colorStart.copy(alpha = 0.4f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.horizontalGradient(listOf(colorStart, colorEnd))
            )
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(cornerRadius),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    BauwongGameTheme {
        MainScreen(
            onStartGame = { },
            onNewGame = { },
            onSettings = { },
            onPeople = { }
        )
    }
}

