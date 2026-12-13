package com.asmrhelper.ui.play

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

/** Observe just the current track. Clearing a binding restores the latest global image. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun playbackBackground(
    trackIds: Flow<Long?>,
    globalImage: Flow<String?>,
    binding: (Long) -> Flow<String?>
): Flow<String?> = trackIds.distinctUntilChanged().flatMapLatest { id ->
    val trackImage = id?.let(binding) ?: flowOf(null)
    combine(trackImage, globalImage) { specific, global -> specific ?: global }
}.distinctUntilChanged()
