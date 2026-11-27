package de.stefandrexler.bauwonggame.model

data class Settings(
    val enableTruthOrDare: Boolean = true,
    val enableWhoWouldRather: Boolean = true,
    val enableNeverHaveIEver: Boolean = true,
    val enableDrinkingGame: Boolean = true,
    val enableTasks: Boolean = true,
    val enableTimedTasks: Boolean = true,
    val enableRules: Boolean = true,
    val enableSecretVoting: Boolean = true,
    val enableSecretPolls: Boolean = true,
    val enableEitherOr: Boolean = true,
    val enableEstimates: Boolean = true,
    val enableBomb: Boolean = true,
    val enableAnonymousQuestions: Boolean = true,
    val enableCustomTasks: Boolean = true,
    val enableCategoryFunny: Boolean = true,
    val enableCategoryIntimate: Boolean = true,
    val enableCategoryAdult: Boolean = true,
    val enableProgressiveMode: Boolean = true // Langsames Hinzufügen von Spielmodi
)

