package com.asmrhelper.ui.studio

import com.asmrhelper.player.SoundPlan
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun layoutRestoresMissingToolsAndIgnoresDuplicates() {
        assertEquals(listOf(2 to false, 1 to true, 0 to true, 3 to true, 4 to false, 5 to false),
            layoutOrder("!2,1,2,999,err", true))
        assertEquals(listOf(5 to true, 4 to true), layoutOrder("5,4,!0,!1,!2,!3", true).filter { it.second })
        assertEquals((0..10).map { it to true }, layoutOrder("", false))
    }

    @Test fun sleepPointsAndClipsRoundTrip() {
        val mark = Mark("file:雨.wav:2000", "夜雨", "标记", 500, 1000, 123)
        val items = listOf(mark, mark.copy(label = "end", end = 500))
        assertEquals(items, marks(encodeMarks(items)))
        assertThrows(IllegalArgumentException::class.java) {
            marks(encodeMarks(listOf(mark.copy(end = 499))))
        }
    }

    @Test fun archiveAcceptsValidMixAndSleepData() {
        val sounds = JSONObject().put("draft", SoundPlan().encode()).put("scenes", JSONArray())
        val archive = JSONObject().put("nacre", 1).put("sounds", sounds).put("sleep", "[]")
        val result = parseArchive(archive.toString().toByteArray())
        assertEquals(SoundPlan(), SoundPlan.decode(result.getJSONObject("sounds").getString("draft")))
    }

    @Test fun archiveRejectsUnknownVersionInvalidTypesAndUnexpectedKeys() {
        listOf("""{"nacre":2,"sleep":"[]"}""", """{"nacre":1,"sounds":false}""",
            """{"nacre":1,"profiles":{"other":"x"}}""", """{"nacre":1,"sounds":{"other":"x"}}""",
            """{"nacre":1,"login":"secret"}""").forEach {
            assertThrows(IllegalArgumentException::class.java) { parseArchive(it.toByteArray()) }
        }
    }
}
