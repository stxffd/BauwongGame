package de.stefandrexler.bauwonggame.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import de.stefandrexler.bauwonggame.model.Settings
import de.stefandrexler.bauwonggame.ui.components.ConfirmDeleteDialog
import de.stefandrexler.bauwonggame.ui.components.DeleteButton
import de.stefandrexler.bauwonggame.ui.theme.*

@Composable
fun SettingsScreen(
    settings: Settings,
    onSettingsChange: (Settings) -> Unit,
    onResetGame: () -> Unit
) {
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        ConfirmDeleteDialog(
            title = "Spielstand löschen?",
            message = "Alle bereits gezeigten Aufgaben werden wieder freigegeben, die Runde beginnt bei 1 und aktive Regeln sowie gesammelte anonyme Fragen und eigene Aufgaben werden verworfen. Spieler und Einstellungen bleiben erhalten.",
            onConfirm = {
                onResetGame()
                showResetDialog = false
                Toast.makeText(context, "Spielstand gelöscht", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showResetDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackground, DarkSurface)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp)
    ) {
        Text(
            text = "Einstellungen",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = WhoWouldStart,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 80.dp, bottom = 32.dp)
        )

        SettingsSection(title = "Kategorien") {
            SettingsSwitch(
                title = "Lustig",
                checked = settings.enableCategoryFunny,
                onCheckedChange = { onSettingsChange(settings.copy(enableCategoryFunny = it)) }
            )
            SettingsSwitch(
                title = "Intim",
                checked = settings.enableCategoryIntimate,
                onCheckedChange = { onSettingsChange(settings.copy(enableCategoryIntimate = it)) }
            )
            SettingsSwitch(
                title = "Nicht jugendfrei",
                checked = settings.enableCategoryAdult,
                onCheckedChange = { onSettingsChange(settings.copy(enableCategoryAdult = it)) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSection(title = "Spielmodi") {
            SettingsSwitch(
                title = "Wahrheit oder Pflicht",
                checked = settings.enableTruthOrDare,
                onCheckedChange = { onSettingsChange(settings.copy(enableTruthOrDare = it)) }
            )
            SettingsSwitch(
                title = "Wer würde eher",
                checked = settings.enableWhoWouldRather,
                onCheckedChange = { onSettingsChange(settings.copy(enableWhoWouldRather = it)) }
            )
            SettingsSwitch(
                title = "Ich hab noch nie",
                checked = settings.enableNeverHaveIEver,
                onCheckedChange = { onSettingsChange(settings.copy(enableNeverHaveIEver = it)) }
            )
            SettingsSwitch(
                title = "Trinkspiel",
                checked = settings.enableDrinkingGame,
                onCheckedChange = { onSettingsChange(settings.copy(enableDrinkingGame = it)) }
            )
            SettingsSwitch(
                title = "Aufgaben",
                checked = settings.enableTasks,
                onCheckedChange = { onSettingsChange(settings.copy(enableTasks = it)) }
            )
            SettingsSwitch(
                title = "Aufgaben auf Zeit",
                checked = settings.enableTimedTasks,
                onCheckedChange = { onSettingsChange(settings.copy(enableTimedTasks = it)) }
            )
            SettingsSwitch(
                title = "Regeln",
                checked = settings.enableRules,
                onCheckedChange = { onSettingsChange(settings.copy(enableRules = it)) }
            )
            SettingsSwitch(
                title = "Geheime Abstimmung",
                checked = settings.enableSecretVoting,
                onCheckedChange = { onSettingsChange(settings.copy(enableSecretVoting = it)) }
            )
            SettingsSwitch(
                title = "Geheime Umfrage",
                checked = settings.enableSecretPolls,
                onCheckedChange = { onSettingsChange(settings.copy(enableSecretPolls = it)) }
            )
            SettingsSwitch(
                title = "Würdest du lieber",
                checked = settings.enableEitherOr,
                onCheckedChange = { onSettingsChange(settings.copy(enableEitherOr = it)) }
            )
            SettingsSwitch(
                title = "Schätzfragen",
                checked = settings.enableEstimates,
                onCheckedChange = { onSettingsChange(settings.copy(enableEstimates = it)) }
            )
            SettingsSwitch(
                title = "Bombe",
                checked = settings.enableBomb,
                onCheckedChange = { onSettingsChange(settings.copy(enableBomb = it)) }
            )
            SettingsSwitch(
                title = "Anonyme Fragen",
                checked = settings.enableAnonymousQuestions,
                onCheckedChange = { onSettingsChange(settings.copy(enableAnonymousQuestions = it)) }
            )
            SettingsSwitch(
                title = "Eigene Aufgaben",
                checked = settings.enableCustomTasks,
                onCheckedChange = { onSettingsChange(settings.copy(enableCustomTasks = it)) }
            )
        }


        Spacer(modifier = Modifier.height(24.dp))

        SettingsSection(title = "Weitere Optionen") {
            SettingsSwitch(
                title = "Langsames Hinzufügen von Modi",
                subtitle = if (settings.enableProgressiveMode) {
                    "Die Modi kommen nach und nach in zufälliger Reihenfolge dazu, jeweils mit Erklärung"
                } else {
                    "Alle Modi sofort, ohne Erklärungen"
                },
                checked = settings.enableProgressiveMode,
                onCheckedChange = { onSettingsChange(settings.copy(enableProgressiveMode = it)) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsSection(title = "Daten") {
            DeleteButton(
                text = "SPIELSTAND LÖSCHEN",
                onClick = { showResetDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                fontSize = 18.sp,
                color = TextWhite
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WhoWouldStart,
                checkedTrackColor = WhoWouldStart.copy(alpha = 0.5f),
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = TextMuted.copy(alpha = 0.3f)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    BauwongGameTheme {
        SettingsScreen(
            settings = Settings(),
            onSettingsChange = { },
            onResetGame = { }
        )
    }
}

