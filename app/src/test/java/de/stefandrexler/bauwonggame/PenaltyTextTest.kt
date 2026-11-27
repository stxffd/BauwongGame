package de.stefandrexler.bauwonggame

import de.stefandrexler.bauwonggame.game.penaltyPhrase
import de.stefandrexler.bauwonggame.game.penaltySentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PenaltyTextTest {

    @Test
    fun noPenaltyGivesNull() {
        assertNull(penaltyPhrase(0, 0))
        assertNull(penaltySentence("Wer", 0, 0))
    }

    @Test
    fun singularAndPlural() {
        assertEquals("1 Schluck trinken", penaltyPhrase(1, 0))
        assertEquals("3 Schlücke trinken", penaltyPhrase(3, 0))
        assertEquals("1 Kleidungsstück ausziehen", penaltyPhrase(0, 1))
        assertEquals("2 Kleidungsstücke ausziehen", penaltyPhrase(0, 2))
    }

    @Test
    fun bothGivesChoice() {
        assertEquals("2 Schlücke trinken oder 1 Kleidungsstück ausziehen", penaltyPhrase(2, 1))
    }

    @Test
    fun sentenceContainsSubject() {
        assertEquals("Die Minderheit muss 1 Schluck trinken", penaltySentence("Die Minderheit", 1, 0))
    }
}
