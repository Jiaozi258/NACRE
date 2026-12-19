package com.asmrhelper.ui.studio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

internal enum class AwakePage(val bit: Int) {
    MUSIC(1), LYRICS(2), PURE(4), ASMR(8);

    fun enabled(mask: Int) = mask and bit != 0
    fun update(mask: Int, on: Boolean) = if (on) mask or bit else mask and bit.inv()
}

// The player and Pure mode live in separate windows. Only the foreground page owns its view.
@Composable
internal fun KeepScreenOn(enabled: Boolean) {
    if (!enabled) return
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
}
