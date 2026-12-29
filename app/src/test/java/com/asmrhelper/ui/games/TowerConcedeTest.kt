package com.asmrhelper.ui.games

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class TowerConcedeTest {
    @Test fun concessionIsFinalEvenWithAnUnusedRevive() {
        val run = Tower().apply { start(1); grant(3); concede() }
        val restored = Tower(JSONObject(run.data.toString()))
        assertEquals("lost", restored.phase)
        assertEquals(0, restored.hp)
        assertEquals(0, restored.n("revived"))
        val snapshot = restored.data.toString()
        restored.concede()
        assertEquals(snapshot, restored.data.toString())
    }

    @Test fun noConcessionOutsideCombat() {
        val run = Tower()
        run.concede()
        assertEquals("start", run.phase)
        run.start(0)
        run.change("route")
        val hp = run.hp
        run.concede()
        assertEquals(hp, run.hp)
        assertEquals("route", run.phase)
    }
}
