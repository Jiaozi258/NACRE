package com.asmrhelper.player

import androidx.annotation.StringRes
import com.asmrhelper.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 混响预设（正常模式均衡器用，独立于沉浸模式场景效果）。
 */
enum class V3ReverbPreset(@StringRes val labelRes: Int) {
    NONE(R.string.v3_reverb_none),
    STUDIO(R.string.v3_reverb_studio),       // 录音室：紧凑短促
    CHAMBER(R.string.v3_reverb_chamber),     // 室内：亲密小房间
    HALL(R.string.v3_reverb_hall),           // 音乐厅：中型大厅
    CATHEDRAL(R.string.v3_reverb_cathedral), // 大教堂：超长宏大
    PLATE(R.string.v3_reverb_plate),         // 板式：明亮稠密
}

/** The dedicated room overrides any room from the current scene. */
@Singleton
class V3ReverbController @Inject constructor(private val tone: ToneAudioProcessor) {
    private val selected = MutableStateFlow(V3ReverbPreset.NONE)
    val currentPreset: StateFlow<V3ReverbPreset> = selected.asStateFlow()

    fun apply(preset: V3ReverbPreset) {
        tone.setReverb(preset)
        selected.value = preset
    }
}
