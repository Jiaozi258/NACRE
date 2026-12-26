package com.asmrhelper.ui.games

import org.junit.Assert.assertEquals
import org.junit.Test

class TownArtTest {
    @Test fun portraitsAreAddressedByResidentAndExpression() {
        val paths = residents.indices.flatMap { id ->
            assertEquals("portraits/${id}_normal", portraitPath(id, "unknown"))
            listOf("normal", "happy", "sad").map { mood ->
                portraitPath(id, mood).also { assertEquals("portraits/${id}_$mood", it) }
            }
        }
        assertEquals(27, paths.toSet().size)
    }

    @Test fun regularAndEliteShareTheirRegionArtButBossesUseSeparateFrames() {
        assertEquals(foes.size, bosses.size)
        assertEquals((0..9).map { "tower/$it" },
            foes.indices.map { enemyPath(it, false) } + bosses.indices.map { enemyPath(it, true) })
    }
}
