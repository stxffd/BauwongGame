package de.stefandrexler.bauwonggame.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import de.stefandrexler.bauwonggame.game.GameEngine
import de.stefandrexler.bauwonggame.model.Gender
import de.stefandrexler.bauwonggame.model.Person
import de.stefandrexler.bauwonggame.model.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bauwong")

/**
 * Speichert Spieler, Einstellungen und den Spielstand dauerhaft per DataStore.
 *
 * Beim App-Start wird der gespeicherte Stand einmal in [PeopleRepository],
 * [SettingsRepository] und [GameEngine] geladen. Danach wird jede Änderung automatisch geschrieben.
 */
object AppStorage {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    private val _loaded = MutableStateFlow(false)

    /** true, sobald der gespeicherte Stand geladen ist. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val KEY_PEOPLE = stringPreferencesKey("people")
    private val KEY_GAME_STATE = stringPreferencesKey("gameState")

    fun init(context: Context) {
        if (started) return
        started = true
        val store = context.applicationContext.dataStore

        scope.launch {
            val prefs = store.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
            PeopleRepository.replaceAll(decodePeople(prefs[KEY_PEOPLE]))
            SettingsRepository.update(readSettings(prefs))
            // Setzt voraus, dass GameEngine.init() bereits gelaufen ist (siehe MainActivity)
            prefs[KEY_GAME_STATE]?.let { GameEngine.restoreState(it) }

            // Ab jetzt jede Änderung speichern. drop(1) überspringt den gerade geladenen Stand;
            // UNDISPATCHED sorgt dafür, dass die Collector aktiv sind, bevor loaded = true wird.
            launch(start = CoroutineStart.UNDISPATCHED) {
                PeopleRepository.people.drop(1).collect { people ->
                    save(store) { it[KEY_PEOPLE] = encodePeople(people) }
                }
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                SettingsRepository.settingsFlow.drop(1).collect { settings ->
                    save(store) { prefs -> settingFields.forEach { prefs[it.key] = it.get(settings) } }
                }
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                // null = seit dem Start unverändert, nichts zu speichern
                GameEngine.savedState.filterNotNull().collect { state ->
                    save(store) { it[KEY_GAME_STATE] = state }
                }
            }

            _loaded.value = true
        }
    }

    private suspend fun save(store: DataStore<Preferences>, transform: (MutablePreferences) -> Unit) {
        try {
            store.edit { transform(it) }
        } catch (_: IOException) {
            // Speichern fehlgeschlagen - der Stand im Speicher bleibt erhalten,
            // die nächste Änderung versucht es erneut.
        }
    }

    // ==================== Spieler ====================

    private fun encodePeople(people: List<Person>): String =
        JSONArray().apply {
            people.forEach { put(JSONObject().put("name", it.name).put("gender", it.gender.name)) }
        }.toString()

    private fun decodePeople(json: String?): List<Person> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Person(
                    name = obj.getString("name"),
                    gender = Gender.entries.firstOrNull { it.name == obj.optString("gender") } ?: Gender.MALE
                )
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    // ==================== Einstellungen ====================

    private class SettingField(
        name: String,
        val get: (Settings) -> Boolean,
        val set: (Settings, Boolean) -> Settings
    ) {
        val key = booleanPreferencesKey(name)
    }

    private val settingFields = listOf(
        SettingField("enableTruthOrDare", { it.enableTruthOrDare }) { s, v -> s.copy(enableTruthOrDare = v) },
        SettingField("enableWhoWouldRather", { it.enableWhoWouldRather }) { s, v -> s.copy(enableWhoWouldRather = v) },
        SettingField("enableNeverHaveIEver", { it.enableNeverHaveIEver }) { s, v -> s.copy(enableNeverHaveIEver = v) },
        SettingField("enableDrinkingGame", { it.enableDrinkingGame }) { s, v -> s.copy(enableDrinkingGame = v) },
        SettingField("enableTasks", { it.enableTasks }) { s, v -> s.copy(enableTasks = v) },
        SettingField("enableTimedTasks", { it.enableTimedTasks }) { s, v -> s.copy(enableTimedTasks = v) },
        SettingField("enableRules", { it.enableRules }) { s, v -> s.copy(enableRules = v) },
        SettingField("enableSecretVoting", { it.enableSecretVoting }) { s, v -> s.copy(enableSecretVoting = v) },
        SettingField("enableSecretPolls", { it.enableSecretPolls }) { s, v -> s.copy(enableSecretPolls = v) },
        SettingField("enableEitherOr", { it.enableEitherOr }) { s, v -> s.copy(enableEitherOr = v) },
        SettingField("enableEstimates", { it.enableEstimates }) { s, v -> s.copy(enableEstimates = v) },
        SettingField("enableBomb", { it.enableBomb }) { s, v -> s.copy(enableBomb = v) },
        SettingField("enableAnonymousQuestions", { it.enableAnonymousQuestions }) { s, v -> s.copy(enableAnonymousQuestions = v) },
        SettingField("enableCustomTasks", { it.enableCustomTasks }) { s, v -> s.copy(enableCustomTasks = v) },
        SettingField("enableCategoryFunny", { it.enableCategoryFunny }) { s, v -> s.copy(enableCategoryFunny = v) },
        SettingField("enableCategoryIntimate", { it.enableCategoryIntimate }) { s, v -> s.copy(enableCategoryIntimate = v) },
        SettingField("enableCategoryAdult", { it.enableCategoryAdult }) { s, v -> s.copy(enableCategoryAdult = v) },
        SettingField("enableProgressiveMode", { it.enableProgressiveMode }) { s, v -> s.copy(enableProgressiveMode = v) },
    )

    /** Nicht gespeicherte Werte behalten ihren Standard aus [Settings]. */
    private fun readSettings(prefs: Preferences): Settings =
        settingFields.fold(Settings()) { settings, field ->
            prefs[field.key]?.let { field.set(settings, it) } ?: settings
        }
}
