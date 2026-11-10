package de.stefandrexler.bauwonggame.repo

import de.stefandrexler.bauwonggame.model.Settings

object SettingsRepository {
    var settings = Settings()
        private set

    fun update(newSettings: Settings) {
        settings = newSettings
    }
}
