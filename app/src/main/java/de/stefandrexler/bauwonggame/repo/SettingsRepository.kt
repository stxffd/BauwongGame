package de.stefandrexler.bauwonggame.repo

import de.stefandrexler.bauwonggame.model.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Einstellungen. Änderungen werden von [AppStorage] automatisch gespeichert. */
object SettingsRepository {
    private val _settings = MutableStateFlow(Settings())
    val settingsFlow: StateFlow<Settings> = _settings.asStateFlow()

    val settings: Settings
        get() = _settings.value

    fun update(newSettings: Settings) {
        _settings.value = newSettings
    }
}
