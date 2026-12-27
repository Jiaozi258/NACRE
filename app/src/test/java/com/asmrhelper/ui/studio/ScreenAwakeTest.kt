package com.asmrhelper.ui.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenAwakeTest {
    @Test fun allSwitchesAreIndependent() {
        for (mask in 0..31) for (toggle in AwakePage.entries) for (on in listOf(true, false)) {
            val result = toggle.update(mask, on)
            for (page in AwakePage.entries) {
                assertEquals(if (page == toggle) on else page.enabled(mask), page.enabled(result))
            }
        }
    }
    @Test fun legacySettingsInheritMusicOnlyOnce() {
        for (old in 0..15) {
            val mask = restoreAwake(old,false)
            assertEquals(AwakePage.MUSIC.enabled(old),AwakePage.IMMERSIVE.enabled(mask))
            assertEquals(old,mask and 15)
            val off = AwakePage.IMMERSIVE.update(mask,false)
            assertEquals(off,restoreAwake(off,true))
        }
    }
}
