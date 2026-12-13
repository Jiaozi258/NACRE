package com.asmrhelper.ui.play

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackBackgroundTest {
    @Test fun followsTrackAndReactsToLiveBindingChanges() = runBlocking {
        withTimeout(3000) {
            val track = MutableStateFlow<Long?>(1L)
            val global = MutableStateFlow<String?>("default")
            val first = MutableStateFlow<String?>("cover")
            val output = Channel<String?>(Channel.UNLIMITED)
            val job = launch {
                playbackBackground(track, global) { if (it == 1L) first else flowOf(null) }
                    .collect { output.send(it) }
            }
            assertEquals("cover", output.receive())
            global.value = "replacement"
            track.value = 2L
            assertEquals("replacement", output.receive())
            first.value = "edited"
            global.value = null
            assertEquals(null, output.receive())
            track.value = 1L
            assertEquals("edited", output.receive())
            first.value = null
            assertEquals(null, output.receive())
            job.cancel()
        }
    }

    @Test fun noTrackUsesGlobalImage() = runBlocking {
        val result = playbackBackground(flowOf(null), flowOf("global")) { error("No track") }
        assertEquals("global", result.first())
    }
}
