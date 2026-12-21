package com.asmrhelper.ui.play

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SleeveTest {
    @Test fun exactCatalogWithoutRemovedEditions() {
        val ids = CoverEdition.entries.map { it.id }
        assertEquals((1..100).filterNot { it == 69 || it == 89 }, ids)
        assertNull(CoverEdition.match("Justice","Hyperdrama"))
        assertNull(CoverEdition.match("Billie Eilish","HIT ME HARD AND SOFT"))
        assertNull(CoverEdition.match("American Football","American Football (LP2)"))
        assertNull(CoverEdition.match("Nirvana","Nevermind Live"))
        assertNull(CoverEdition.match("The Weeknd","Starboy (Remixes)"))
    }

    @Test fun chineseAndWesternMetadata() {
        assertEquals(CoverEdition.H3M,CoverEdition.match("陳奕迅","H3M（好好好卖）"))
        assertEquals(CoverEdition.U87,CoverEdition.match("Eason Chan","U 87"))
        assertEquals(CoverEdition.EMEI,CoverEdition.match("劉森","峨眉"))
        assertEquals(CoverEdition.DIVER,CoverEdition.match("萬能青年旅店","萬能青年旅店"))
        assertEquals(CoverEdition.ILLUSION,CoverEdition.match("Guns N' Roses","Use Your Illusion I (Explicit)"))
        assertEquals(CoverEdition.ILLUSION,CoverEdition.match("Guns N’ Roses","USE YOUR ILLUSION II"))
        assertEquals(CoverEdition.SPIRAL,CoverEdition.match("She Her Her Hers","Spiral - EP"))
        assertEquals(CoverEdition.STARBOY,CoverEdition.match("The Weeknd / Daft Punk","Starboy (Deluxe Edition)"))
        assertEquals(CoverEdition.TAPE,CoverEdition.match("伍佰 & China Blue","浪人情歌"))
    }

    @Test fun geometryHasDepthAndValidBounds() {
        val solids = CoverEdition.entries.filter { it.sculpted }
        assertEquals(listOf(12,15,19),solids.map { it.id })
        for (style in solids) {
            val mesh = SleeveMesh.create(style)
            val count = mesh.vertices.limit() / 6
            assertTrue(mesh.indices.limit() >= 6000)
            assertEquals(0,mesh.indices.limit()%3)
            assertTrue((0 until mesh.indices.limit()).all { mesh.indices.get(it).toInt() in 6 until count })
            val z = (6 until count).map { mesh.vertices.get(it*6+2) }
            assertTrue(z.max()-z.min() > .09f)
            assertTrue((0 until mesh.vertices.limit()).all { mesh.vertices.get(it).isFinite() })
            assertTrue(mesh.vertices.capacity()*4 + mesh.indices.capacity()*2 < 300*1024)
        }
    }

    @Test fun everyMaterialExistsOnce() {
        val base = File("src/main/assets/coverfx")
        val src = File(base,"materials.glsl").readText().replace("\r\n","\n")
        val bodies = src.split("// @").drop(1)
        val ids = bodies.map { it.substringBefore('\n').toInt() }
        val catalog = CoverEdition.entries.filter { !it.sculpted && it.id !in 23..25 }
        assertEquals(catalog.map { it.id },ids)
        assertEquals(92,bodies.map { it.substringAfter('\n').trim() }.distinct().size)
        for (e in catalog.filter { it.reactive }) {
            val body=bodies[ids.indexOf(e.id)]
            assertTrue(e.name,Regex("bass|mid|treble").containsMatchIn(body))
        }
    }

    @Test fun placeholdersAndWrongLayouts() {
        val red = IntArray(1600) { 0xffb22a2a.toInt() }
        assertTrue(CoverEdition.entries.none { SleeveCheck.matches(it,red) })
        for (y in 16..25) for(x in 16..22) red[y*40+x] = 0xff453a39.toInt()
        assertTrue(SleeveCheck.matches(CoverEdition.EMEI,red))
        assertFalse(SleeveCheck.matches(CoverEdition.DIVER,red))
        assertFalse(SleeveCheck.matches(CoverEdition.ILLUSION,red))
    }
}
