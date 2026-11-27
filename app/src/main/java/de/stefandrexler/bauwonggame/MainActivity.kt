package de.stefandrexler.bauwonggame

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import de.stefandrexler.bauwonggame.game.GameEngine
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.repo.AppStorage
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.repo.SettingsRepository
import de.stefandrexler.bauwonggame.ui.screens.*
import de.stefandrexler.bauwonggame.ui.theme.BauwongGameTheme
import de.stefandrexler.bauwonggame.ui.theme.DarkBackground

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Spielinhalte laden, danach den gespeicherten Stand (Spieler, Einstellungen, Spielstand)
        GameEngine.init(applicationContext)
        AppStorage.init(applicationContext)

        // Bildschirm während des Spiels aktiv halten
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge()

        setContent {
            BauwongGameTheme {
                BauwongGameApp()
            }
        }
    }
}

@Composable
fun BauwongGameApp() {
    // Erst anzeigen, wenn der gespeicherte Stand geladen ist (dauert nur einen Moment)
    val loaded by AppStorage.loaded.collectAsState()
    if (!loaded) {
        Box(modifier = Modifier.fillMaxSize().background(DarkBackground))
    } else {
        AppNavHost()
    }
}

@Composable
private fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main"
    ) {
        composable("main") {
            MainScreen(
                onStartGame = {
                    navController.navigate("game")
                },
                onNewGame = {
                    GameEngine.reset()
                    navController.navigate("game")
                },
                onSettings = {
                    navController.navigate("settings")
                },
                onPeople = {
                    navController.navigate("people")
                }
            )
        }

        composable("game") {
            GameScreen(navController = navController)
        }

        composable("settings") {
            val settings by SettingsRepository.settingsFlow.collectAsState()
            SettingsScreen(
                settings = settings,
                onSettingsChange = { newSettings -> SettingsRepository.update(newSettings) },
                onResetGame = { GameEngine.reset() }
            )
        }

        composable("people") {
            val people by PeopleRepository.people.collectAsState()
            PeopleScreen(
                people = people,
                onAddPerson = { name, gender -> PeopleRepository.add(Person(name, gender)) },
                onEditPerson = { old, name, gender -> PeopleRepository.update(old, Person(name, gender)) },
                onDeletePerson = { person -> PeopleRepository.remove(person) },
                onMovePerson = { fromIndex, toIndex -> PeopleRepository.move(fromIndex, toIndex) },
                onDeleteAll = { PeopleRepository.replaceAll(emptyList()) }
            )
        }
    }
}
