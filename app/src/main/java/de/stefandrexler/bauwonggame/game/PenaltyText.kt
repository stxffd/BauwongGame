package de.stefandrexler.bauwonggame.game

/**
 * Baut aus Schlücken und Kleidungsstücken den Strafetext, z. B. "2 Schlücke trinken".
 * Sind beide angegeben, darf die betroffene Person wählen ("... oder ..."). Ohne Strafe: null.
 */
fun penaltyPhrase(shots: Int, remove: Int): String? {
    val drink = when {
        shots <= 0 -> null
        shots == 1 -> "1 Schluck trinken"
        else -> "$shots Schlücke trinken"
    }
    val undress = when {
        remove <= 0 -> null
        remove == 1 -> "1 Kleidungsstück ausziehen"
        else -> "$remove Kleidungsstücke ausziehen"
    }
    return listOfNotNull(drink, undress).takeIf { it.isNotEmpty() }?.joinToString(" oder ")
}

/** Satz für eine Strafe, z. B. "Die Minderheit muss 2 Schlücke trinken". Ohne Strafe: null. */
fun penaltySentence(subject: String, shots: Int, remove: Int): String? =
    penaltyPhrase(shots, remove)?.let { "$subject muss $it" }
