package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals

class AvatarTest {
    @Test
    fun initialsComeFromTheFirstAndLastWords() {
        assertEquals("AR", initials("Alex Rivera"))
        assertEquals("MG", initials("María José García"))
        assertEquals("P", initials("prince"))
        assertEquals("ÉL", initials("  élodie   laurent "))
        assertEquals("JS", initials("(Jo) 42 Smith"))
        assertEquals("", initials("  42 "))
        assertEquals("", initials(""))
    }

    @Test
    fun aFullStackCountsTheRest() {
        assertEquals(3 to 0, stackSplit(3, 3))
        assertEquals(2 to 5, stackSplit(7, 3))
        assertEquals(1 to 4, stackSplit(5, 1))
        assertEquals(0 to 0, stackSplit(0, 3))
    }

    @Test
    fun theStackReadsAsOneSentence() {
        val names = listOf("Ana", "Ben", "Chloe", "Dev")
        assertEquals("Ana, Ben and 2 more", stackDescription(names, 2, 2))
        assertEquals("Ana, Ben and Chloe", stackDescription(names.take(3), 3, 0))
        assertEquals("Ana", stackDescription(names.take(1), 1, 0))
    }
}

class PlaceholderTest {
    @Test
    fun theLastLineOfAParagraphIsShorter() {
        assertEquals(1f, placeholderLineWidth(0, 1))
        assertEquals(1f, placeholderLineWidth(1, 3))
        assertEquals(0.6f, placeholderLineWidth(2, 3))
    }
}
