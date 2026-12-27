package com.asmrhelper.player

import org.junit.Assert.*
import org.junit.Test

class WallpaperPolicyTest {
    @Test fun homeNeverReceivesPlayingCover() {
        assertFalse(canPaintAlbum(false,false,false,true,true,true))
        assertFalse(canPaintAlbum(false,false,true,false,true,true))
        assertTrue(canPaintAlbum(false,false,true,true,true,true))
        assertTrue(canPaintAlbum(false,true,true,false,true,true))
    }
    @Test fun switchesOverrideBothPreviewAndRealLockScreen() {
        for (preview in listOf(true,false)) {
            assertFalse(canPaintAlbum(preview,true,true,true,false,true))
            assertFalse(canPaintAlbum(preview,true,true,true,true,false))
        }
    }
}
