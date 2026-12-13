package com.asmrhelper.player

import android.media.audiofx.Virtualizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.abs

enum class SpatialMode {
    OFF,
    D3,
    SWEEP,
    CIRCLE,
    WIDE
}

@Singleton
class SpatialAudioController @Inject constructor(
    private val balanceProcessor: StereoBalanceAudioProcessor
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var virtualizer: Virtualizer? = null
    private var animJob: Job? = null
    private var fadeJob: Job? = null

    /** 当前已应用强度，用于关闭时渐变归零，避免高增益直接禁用造成爆音。 */
    @Volatile private var lastStrength: Short = 0

    /** 环绕动画速度倍率（0.5~3.0） */
    private val _speed = MutableStateFlow(1f)
    val speed = _speed.asStateFlow()
    private var pan = 0f
    private var sessionId = 0

    /** 左右平衡 (-1=全左, 0=居中, 1=全右) —— 由 StereoBalanceAudioProcessor 真实作用于 L/R 增益 */
    private val _balance = MutableStateFlow(0f)
    val balanceValue: StateFlow<Float> = _balance.asStateFlow()

    @Volatile var currentMode: SpatialMode = SpatialMode.OFF
        private set

    fun attach(audioSessionId: Int) {
        if (sessionId == audioSessionId) return
        release()
        if (audioSessionId <= 0) return
        sessionId = audioSessionId
        try {
            val v = Virtualizer(0, audioSessionId)
            virtualizer = v
            applyStrength(v, 0)
            v.enabled = true
        } catch (_: Exception) {
            // 部分设备不支持 Virtualizer，仍可用 PCM 处理器实现声像移动。
            runCatching { virtualizer?.release() }
            virtualizer = null
        }
        setMode(currentMode)
    }

    fun setMode(mode: SpatialMode) {
        currentMode = mode
        animJob?.cancel()
        fadeJob?.cancel()
        setPan(0f)
        if (sessionId == 0) return

        val target = when (mode) {
            SpatialMode.OFF -> 0
            SpatialMode.D3 -> 300
            SpatialMode.WIDE -> 800
            SpatialMode.SWEEP, SpatialMode.CIRCLE -> 400
        }
        // 关闭时保留效果器，播放停止或会话更换后再释放。
        virtualizer?.let { v -> fadeJob = scope.launch { fadeStrengthTo(v, target) } }
        if (mode == SpatialMode.SWEEP || mode == SpatialMode.CIRCLE) {
            startPanAnimation(mode == SpatialMode.CIRCLE)
        }
    }

    /** 应用强度并记录当前值，供关闭时渐变归零。 */
    private fun applyStrength(v: Virtualizer, strength: Int) {
        val s = strength.coerceIn(0, 1000).toShort()
        lastStrength = s
        try { v.setStrength(s) } catch (_: Exception) { }
    }

    /** 平滑地把强度渐变到目标值，全程保持 effect 启用，避免 enable/disable 突变爆音。 */
    private suspend fun fadeStrengthTo(v: Virtualizer, target: Int) {
        val start = lastStrength.toInt()
        val end = target.coerceIn(0, 1000)
        val steps = 10
        repeat(steps) { i ->
            val s = (start + (end - start) * (i + 1) / steps).coerceIn(0, 1000)
            applyStrength(v, s)
            delay(16L)
        }
    }

    /** 设置左右平衡 (-1.0 = 全左, 0 = 居中, 1 = 全右)。
     *  由注入主播放器的 StereoBalanceAudioProcessor 真实作用于左右声道增益。 */
    fun setBalance(value: Float) {
        _balance.value = value.coerceIn(-1f, 1f)
        setPan(pan)
    }

    private fun setPan(value: Float) {
        pan = value
        balanceProcessor.setBalance(panBalance(_balance.value, pan))
    }

    /** 设置声源距离（Virtualizer 强度 0~1000） */
    fun setDistance(strength: Int) {
        virtualizer?.let { applyStrength(it, strength) }
    }

    /** 设置环绕速度倍率 */
    fun setSurroundSpeed(speed: Float) {
        _speed.value = speed.coerceIn(0.5f, 3f)
    }

    private fun startPanAnimation(circular: Boolean) {
        animJob = scope.launch {
            var phase = 0.0
            while (true) {
                setPan(sin(phase).toFloat() * 0.85f)
                if (circular && fadeJob?.isActive != true) {
                    virtualizer?.let { applyStrength(it, (650 - 250 * cos(phase)).toInt()) }
                }
                phase += 0.05 * _speed.value
                delay(30L)
            }
        }
    }

    fun release() {
        animJob?.cancel()
        animJob = null
        fadeJob?.cancel()
        fadeJob = null
        sessionId = 0
        setPan(0f)
        // 不再 cancel scope：这是单例，scope 必须跨 attach/release 周期存活，
        // 否则后续 startPanAnimation 的 scope.launch 会落到已取消的 scope 上，
        // 导致扫掠/环绕动画静默失效。
        virtualizer?.let {
            runCatching { it.setStrength(0.toShort()) }
            runCatching { it.enabled = false }
            runCatching { it.release() }
        }
        virtualizer = null
        lastStrength = 0
        // 保留 currentMode，使重新 attach 时能恢复用户已选的模式
    }
}

/** 自动移动只使用手动平衡剩余的余量，停止时准确回到用户设置。 */
internal fun panBalance(balance: Float, pan: Float): Float =
    (balance + pan * (1f - abs(balance))).coerceIn(-1f, 1f)
