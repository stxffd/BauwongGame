package de.stefandrexler.bauwonggame

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import de.stefandrexler.bauwonggame.game.GameEngine
import de.stefandrexler.bauwonggame.repo.PeopleRepository
import de.stefandrexler.bauwonggame.repo.SettingsRepository
import de.stefandrexler.bauwonggame.ui.screens.*
import de.stefandrexler.bauwonggame.ui.theme.BauwongGameTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            var settings by remember { mutableStateOf(SettingsRepository.settings) }
            SettingsScreen(
                settings = settings,
                onSettingsChange = { newSettings ->
                    settings = newSettings
                    SettingsRepository.update(newSettings)
                }
            )
        }

        composable("people") {
            var people by remember { mutableStateOf(PeopleRepository.getAll()) }
            PeopleScreen(
                people = people,
                onAddPerson = { name, gender ->
                    PeopleRepository.add(de.stefandrexler.bauwonggame.model.Person(name, gender))
                    people = PeopleRepository.getAll()
                },
                onEditPerson = { old, name, gender ->
                    PeopleRepository.update(old, de.stefandrexler.bauwonggame.model.Person(name, gender))
                    people = PeopleRepository.getAll()
                },
                onDeletePerson = { person ->
                    PeopleRepository.remove(person)
                    people = PeopleRepository.getAll()
                },
                onMovePerson = { fromIndex, toIndex ->
                    PeopleRepository.move(fromIndex, toIndex)
                    people = PeopleRepository.getAll()
                }
            )
        }
    }
}
