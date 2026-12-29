package com.asmrhelper.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.asmrhelper.ui.theme.Ios
import com.asmrhelper.ui.theme.LowMotion

/** Save scroll positions rather than keeping hidden screens composed. */
@Composable
internal fun <T> IosPageStack(
    target: T, depth: (T) -> Int, previous: T = target, pop: (() -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    if (!Ios) return content(target)
    val saved = rememberSaveableStateHolder()
    val page: @Composable (T) -> Unit = { value ->
        saved.SaveableStateProvider(value?.toString() ?: "root") { content(value) }
    }
    if (LowMotion) {
        if (pop != null) androidx.activity.compose.BackHandler(onBack = pop)
        page(target)
        return
    }
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val motion = remember { SeekableTransitionState(target) }
    val transition = rememberTransition(motion, label = "page depth")
    val scope = rememberCoroutineScope()
    LaunchedEffect(target) { motion.animateTo(target) }
    // Register the parent before its content. A nested category or dialog gets
    // the gesture first. Only commit navigation once the OS confirms the pop.
    PredictiveBackHandler(enabled = pop != null) { events ->
        val from = target
        val ready = motion.currentState == from && motion.targetState == from
        try {
            events.collect { event ->
                if (ready) motion.seekTo(event.progress.coerceIn(0f, 1f), previous)
            }
            pop?.invoke()
        } catch (cancel: CancellationException) {
            if (ready && motion.targetState == previous) scope.launch { motion.animateTo(from) }
            throw cancel
        }
    }
    transition.AnimatedContent(transitionSpec = {
        val forward = depth(targetState) > depth(initialState)
        val timing = tween<androidx.compose.ui.unit.IntOffset>(if (forward) 310 else 275,
            easing = CubicBezierEasing(.22f, .75f, .24f, 1f))
        val enter = slideInHorizontally(timing) { sign * (if (forward) it else -it / 5) }
        val leave = slideOutHorizontally(timing) { sign * (if (forward) -it / 5 else it) }
        ContentTransform(enter, leave, depth(targetState).toFloat(), sizeTransform = null)
    }) { page(it) }
}
