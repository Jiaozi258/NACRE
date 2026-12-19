package com.asmrhelper.domain.music

import com.asmrhelper.R
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceConfigTest {

    @Test
    fun presetsContainAllFivePlatforms() {
        assertEquals(listOf("netease", "qq", "kugou", "bilibili", "youtube"), SourcePresets.ALL.map { it.id })
    }

    @Test
    fun presetsHaveUniqueIds() {
        val ids = SourcePresets.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun presetDisplayNameResources() {
        assertEquals(R.string.source_netease, SourcePresets.NETEASE.displayNameRes)
        assertEquals(R.string.source_kugou, SourcePresets.KUGOU.displayNameRes)
        assertEquals(R.string.source_qq, SourcePresets.QQ.displayNameRes)
        assertEquals(R.string.source_bilibili, SourcePresets.BILIBILI.displayNameRes)
        assertEquals(R.string.source_youtube, SourcePresets.YOUTUBE.displayNameRes)
    }
}
