package com.asmrhelper.ui.studio

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

internal enum class AwakePage(val bit: Int) {
    MUSIC(1), LYRICS(2), PURE(4), ASMR(8), IMMERSIVE(16);

    fun enabled(mask: Int) = mask and bit != 0
    fun update(mask: Int, on: Boolean) = if (on) mask or bit else mask and bit.inv()
}

// Older masks have no independent immersive bit. A saved off choice must survive restarts.
internal fun restoreAwake(mask: Int, independent: Boolean): Int =
    if (independent) mask else AwakePage.IMMERSIVE.update(mask, AwakePage.MUSIC.enabled(mask))

internal val LocalDialogAwake = staticCompositionLocalOf { false }

@Composable
internal fun KeepScreenOn(enabled: Boolean) {
    if (!enabled) return
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(view, lifecycle) {
        val previous = view.keepScreenOn
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> view.keepScreenOn = true
                Lifecycle.Event.ON_STOP -> view.keepScreenOn = previous
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            view.keepScreenOn = previous
        }
    }
}
