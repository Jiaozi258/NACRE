package com.asmrhelper.player

import android.content.Context
import androidx.annotation.StringRes
import com.asmrhelper.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** 均衡器预设 */
data class EqPreset(
    val name: String,
    val values: List<Float>, // 10 个频段的 dB 值
    @StringRes val nameRes: Int = 0,
    val preampDb: Float = 0f
)

@Singleton
class EqualizerController @Inject constructor(
    private val tone: ToneAudioProcessor,
    @ApplicationContext private val context: Context
) {
    val bandFrequencies = eqCentersHz

    private val _bandLevels = MutableStateFlow(List(10) { 0f })
    val bandLevels: StateFlow<List<Float>> = _bandLevels.asStateFlow()

    val isEnabled: StateFlow<Boolean> = tone.ready

    private val _currentPreset = MutableStateFlow(context.getString(R.string.eq_custom))
    val currentPreset: StateFlow<String> = _currentPreset.asStateFlow()

    private val prefs = context.getSharedPreferences("asmr_eq", Context.MODE_PRIVATE)

    companion object {
        /** 内置预设 */
        val PRESETS = listOf(
            EqPreset("default", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), R.string.eq_preset_default),
            EqPreset("bright", listOf(-2f, -1f, 0f, 1f, 2f, 3f, 4f, 5f, 5f, 6f), R.string.eq_preset_bright),
            EqPreset("bass", listOf(6f, 6f, 5f, 4f, 2f, 1f, 0f, 0f, 0f, 0f), R.string.eq_preset_bass),
            EqPreset("crisp", listOf(0f, 0f, 1f, 2f, 3f, 4f, 3f, 2f, 1f, 0f), R.string.eq_preset_crisp),
            EqPreset("dull", listOf(3f, 3f, 2f, 1f, 0f, -1f, -2f, -3f, -4f, -5f), R.string.eq_preset_dull),
            EqPreset("vocal", listOf(0f, 0f, 0f, 1f, 2f, 3f, 4f, 3f, 2f, 1f), R.string.eq_preset_vocal),
        )
    }

    private var preampDb = 0f

    fun setBandLevel(band: Int, levelDb: Float) {
        if (band !in bandFrequencies.indices || !levelDb.isFinite()) return
        val clamped = levelDb.coerceIn(-10f, 10f)
        _bandLevels.update { levels ->
            levels.toMutableList().also {
                if (band in it.indices) it[band] = clamped
            }
        }
        _currentPreset.value = context.getString(R.string.eq_custom)
        tone.setGains(_bandLevels.value, preampDb)
    }

    /** 应用预设 */
    fun applyPreset(preset: EqPreset) {
        if (preset.values.size != bandFrequencies.size || preset.values.any { !it.isFinite() }) return
        _bandLevels.value = preset.values.map { it.coerceIn(-10f, 10f) }
        _currentPreset.value = preset.name
        preampDb = preset.preampDb
        tone.setGains(_bandLevels.value, preampDb)
    }

    /** 保存当前设置为自定义预设 */
    fun saveCustomPreset(name: String) {
        val values = _bandLevels.value
        val arr = org.json.JSONArray()
        values.forEach { arr.put(it.toDouble()) }
        prefs.edit()
            .putFloat("custom_preamp", preampDb)
            .putString("custom_preset_name", name)
            .putString("custom_preset_values", arr.toString())
            .apply()
        _currentPreset.value = name
    }

    /** 加载自定义预设 */
    fun loadCustomPreset(): EqPreset? {
        val name = prefs.getString("custom_preset_name", null) ?: return null
        val valuesJson = prefs.getString("custom_preset_values", null) ?: return null
        return try {
            val arr = org.json.JSONArray(valuesJson)
            val values = (0 until arr.length()).map { arr.getDouble(it).toFloat().coerceIn(-10f, 10f) }
            EqPreset(name, values, preampDb = prefs.getFloat("custom_preamp", 0f)).takeIf { values.size == bandFrequencies.size && values.all(Float::isFinite) }
        } catch (_: Exception) { null }
    }

    fun reset() {
        applyPreset(PRESETS.first()) // 默认（全 0）
    }
}
