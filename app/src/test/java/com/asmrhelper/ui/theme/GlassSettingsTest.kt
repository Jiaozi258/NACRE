package com.asmrhelper.ui.theme

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class GlassSettingsTest {
    private val data = mutableMapOf<String,Any?>()
    // Use only the primitive key/value operations exercised by the actual preference class.
    private val prefs:SharedPreferences = Proxy.newProxyInstance(javaClass.classLoader,
        arrayOf(SharedPreferences::class.java,SharedPreferences.Editor::class.java)) { proxy,method,args ->
        when(method.name) {
            "edit" -> proxy
            "getBoolean","getString","getInt" -> data[args[0]] ?: args[1]
            "putInt","putBoolean" -> { data[args[0] as String]=args[1];proxy }
            "apply" -> null
            else -> error(method.name)
        }
    } as SharedPreferences

    @Test fun existingInstallsKeepAndroidAndAllSixThemes() {
        ThemeStyle.entries.forEach { style ->
            data.clear()
            data["ui_style"]=style.name
            data["soft_music_base"]=false
            data["playback_bg_mode"]=3
            data["bg_color_index"]=6
            data["app_font_path"]="local.ttf"
            val before=data.toMap()
            val options=GlassPreferences(prefs)
            assertFalse(options.enabled)
            options.enable(true)
            options.font(true)
            options.scene(1)
            assertTrue(GlassPreferences(prefs).enabled)
            options.enable(false)
            assertEquals(before,data.filterKeys { it in before })
            val copy=GlassPreferences(prefs)
            assertTrue(copy.inter)
            assertEquals(1,copy.background)
            assertFalse(copy.enabled)
        }
    }

    @Test fun legacyFluidFallsBackToGlowAndThemeCanStillBeSelected() {
        data["ios_background"]=2
        data["soft_music_base"]=false
        val options=GlassPreferences(prefs)
        assertEquals(1,options.background)
        options.scene(0)
        assertEquals(0,GlassPreferences(prefs).background)
        options.scene(2)
        assertEquals(1,data["ios_background"])
        assertEquals(false,data["soft_music_base"])
    }

    @Test fun fourMaterialsRoundTripAndDragDoesNotWriteEachFrame() {
        val options=GlassPreferences(prefs)
        assertEquals(4,GlassSettings.presets.toSet().size)
        GlassSettings.presets.forEach { v ->
            val previous=data.toMap()
            options.adjust(v)
            assertEquals(previous,data)
            options.persist()
            assertEquals(v,GlassPreferences(prefs).material)
        }
    }

    @Test fun invalidValuesAreClampedBeforeDrawing() {
        data["glass_light"]=-30
        data["glass_blur"]=Int.MAX_VALUE
        data["glass_tint"]=250
        data["glass_bend"]=300
        data["ios_background"]=42
        val options=GlassPreferences(prefs)
        assertEquals(GlassSettings(0,200,200,250),options.material)
        assertEquals(1,options.background)
    }

    @Test fun motionBlurAndTouchCanBeDisabledSeparately() {
        val options=GlassPreferences(prefs)
        options.animate(false)
        assertTrue(options.feedback)
        options.haptics(false)
        assertTrue(options.blurBehind)
        options.blur(false)
        val copy=GlassPreferences(prefs)
        assertFalse(copy.motion || copy.blurBehind || copy.feedback)
    }
}
