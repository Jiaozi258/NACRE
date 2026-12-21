package com.asmrhelper.ui.play

import org.junit.Assert.*
import org.junit.Test

class CoverEditionTest {
    @Test fun catalogMatchesNamesAndExistingReissues() {
        for (record in CoverEdition.entries) {
            assertEquals(record, CoverEdition.match(record.artist, record.album))
        }
        assertEquals(CoverEdition.PRISM, CoverEdition.match(" Pink   Floyd ", "THE DARK SIDE OF THE MOON (2015 Remastered)"))
        assertEquals(CoverEdition.PRISM, CoverEdition.match("Pink Floyd", "The Dark Side of the Moon (Explicit)"))
        assertEquals(CoverEdition.PRISM, CoverEdition.match("Pink Floyd", "月之暗面"))
        assertEquals(CoverEdition.FOIL, CoverEdition.match("Daft Punk / Pharrell Williams", "Random Access Memories"))
        assertEquals(CoverEdition.BLOOM, CoverEdition.match("Coldplay & Beyoncé", "A Head Full of Dreams"))
    }

    @Test fun sameTitleAndUnrelatedReleasesStayStatic() {
        assertNull(CoverEdition.match("Pink Floyd Tribute", CoverEdition.PRISM.album))
        assertNull(CoverEdition.match("Coldplay", "A Head Full of Dreams Live"))
        assertNull(CoverEdition.match("Daft Punk", ""))
        assertNull(CoverEdition.match("", CoverEdition.BLOOM.album))
    }

    @Test fun noLightOnPlaceholders() {
        for (value in listOf(0, 0xff000000.toInt(), 0xff777777.toInt(), -1)) {
            val pixels = IntArray(CoverExposure.SIDE * CoverExposure.SIDE) { value }
            for (edition in CoverEdition.entries) assertNull(CoverExposure.develop(edition, pixels))
        }
    }

    @Test fun foilFindsSeparateGlintsAndPreservesDarkCorners() {
        val n = CoverExposure.SIDE
        val pixels = IntArray(n*n) {
            val x = it % n
            val y = it / n
            when {
                y in 95..220 && x in 77..149 -> 0xffbbddff.toInt()
                y in 95..220 && x in 200..236 -> 0xffffaa22.toInt()
                else -> 0xff000000.toInt()
            }
        }
        assertNull(CoverExposure.develop(CoverEdition.PRISM, pixels))
        assertNull(CoverExposure.develop(CoverEdition.BLOOM, pixels))
        val film = requireNotNull(CoverExposure.develop(CoverEdition.FOIL, pixels))
        assertEquals(2, film.points.size)
        assertTrue(film.points[0].x < .5f && film.points[1].x > .5f)
        assertEquals(0, film.pixels.first())
        assertEquals(0, film.pixels.last())
        assertTrue((film.pixels[155*n + 90] ushr 24) > 100)
    }
}
