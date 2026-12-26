package com.asmrhelper.player

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class ToneEngineTest {
    private val rate = 48000
    private val dry = ToneConfig()

    private fun render(samples: ShortArray, cfg: ToneConfig, engine: ToneEngine = ToneEngine(rate, 1, cfg)): ShortArray {
        val input = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.nativeOrder())
        input.asShortBuffer().put(samples)
        val output = ByteBuffer.allocate(input.capacity()).order(input.order())
        engine.process(input, output, cfg)
        assertFalse(input.hasRemaining())
        assertEquals(input.capacity(), output.position())
        output.flip()
        return ShortArray(samples.size) { output.short }
    }

    @Test fun preampAlsoWorksWithFlatBands() {
        val output = render(ShortArray(80) { 10000 }, dry.copy(preampDb = -6f))
        assertTrue(output.all { it.toInt() in 5009..5014 })
    }

    @Test fun bundledHeadphonesAreValidAndMatchTheReference() {
        val rows = java.io.File("src/main/assets/autoeq/profiles.tsv").readLines().map(HeadphonePresets::parse)
        assertTrue(rows.size >= 500)
        assertEquals(rows.size, rows.distinctBy { it.model }.size)
        assertTrue(rows.all { it.values.size == 10 && it.values.all { v -> v in -10f..10f } && it.preampDb <= 0f })
        val hd = rows.single { it.model == "Sennheiser HD 600" }
        assertEquals(-7.5f, hd.preampDb, .001f)
        assertEquals(6.9f, hd.values.first(), .001f)
        assertEquals(-6.5f, hd.values.last(), .001f)
    }

    private fun sine(hz: Int) = ShortArray(rate) { (3000 * sin(2 * PI * it * hz / rate)).roundToInt().toShort() }
    private fun power(data: ShortArray, from: Int = 0, end: Int = data.size): Double {
        var sum = 0.0
        for (i in from until end) sum += data[i].toDouble() * data[i]
        return sum / (end - from)
    }

    @Test fun bypassIsBitExactEvenAtFullScale() {
        val data = ShortArray(65536) { it.toShort() }
        assertArrayEquals(data, render(data, dry))
    }

    @Test fun eachBandBoostsItsOwnFrequencyAndLeavesDistantTonesAlone() {
        for ((i, hz) in eqCentersHz.withIndex()) {
            val cfg = ToneConfig(List(10) { if (it == i) 6f else 0f })
            fun measured(frequency: Int): Double {
                val input = sine(frequency)
                val out = render(input, cfg)
                return 10 * log10(power(out, rate / 2) / power(input, rate / 2))
            }
            val db = measured(hz)
            println("EQ Hz=" + hz + " measured dB=" + db)
            assertEquals(hz.toString(), 6.0, db, .06)
            assertEquals(0.0, measured(if (hz <= 500) 16000 else 31), .05)
        }
    }

    @Test fun everyHeadphoneCurveProcessesRealSamples() {
        val signal = ShortArray(6000) { i -> (1800 * sin(.008 * i) + 1200 * cos(.87 * i)).roundToInt().toShort() }
        val models = HeadphonePresets.withLegacy(
            java.io.File("src/main/assets/autoeq/profiles.tsv").readLines().map(HeadphonePresets::parse)
        )
        assertEquals(models.size, models.map { it.model }.distinct().size)
        for (headphone in models) {
            val eq = headphone.toEqPreset()
            assertEquals(10, eq.values.size)
            val result = render(signal, ToneConfig(eq.values, preampDb = eq.preampDb))
            assertFalse(eq.name, result.contentEquals(signal))
        }
        println("Models=" + models.size + ", distinct curves=" + models.map { it.values }.distinct().size)
    }

    @Test fun roomsHaveDifferentTailsAndNoPreEcho() {
        val impulse = ShortArray(rate * 2).apply { this[0] = 24000 }
        val tails = V3ReverbPreset.entries.filter { it != V3ReverbPreset.NONE }.associateWith { room ->
            val out = render(impulse, ToneConfig(room = room))
            val first = (1 until out.size).first { out[it] != 0.toShort() }
            val last = out.indexOfLast { it.toInt().absoluteValue > 1 }
            println(room.name + " first ms=" + first * 1000 / rate + " last ms=" + last * 1000 / rate)
            assertTrue(first in rate / 100..rate / 20)
            assertTrue(power(out, rate / 20, rate / 8) > 0)
            assertTrue(power(out, rate / 20, rate / 8) > power(out, rate, rate * 2))
            out
        }
        assertEquals(5, tails.values.map { it.contentHashCode() }.distinct().size)
        assertTrue(power(tails.getValue(V3ReverbPreset.CATHEDRAL), rate / 2) >
            power(tails.getValue(V3ReverbPreset.STUDIO), rate / 2))
    }

    @Test fun stereoStateAndRoomTailSurviveBufferBoundariesWithoutCrosstalk() {
        val cfg = ToneConfig(List(10) { 1f }, V3ReverbPreset.HALL)
        val engine = ToneEngine(rate, 2, cfg)
        val data = ShortArray(rate).apply { this[0] = 10000 }
        val expected = render(data, cfg, ToneEngine(rate, 2, cfg))
        val first = render(data.copyOfRange(0, 512), cfg, engine)
        val rest = render(data.copyOfRange(512, data.size), cfg, engine)
        assertArrayEquals(expected, first + rest)
        assertTrue(rest.any { it != 0.toShort() })
        assertTrue((1 until expected.size step 2).all { expected[it] == 0.toShort() })
    }

    @Test fun turningEffectsOffReturnsToBypassAndAFlushClearsHistory() {
        val cfg = ToneConfig(room = V3ReverbPreset.CATHEDRAL)
        val engine = ToneEngine(rate, 1, cfg)
        render(ShortArray(4000).apply { this[0] = 20000 }, cfg, engine)
        val silence = ShortArray(8000)
        val faded = render(silence, dry, engine)
        assertEquals(0.0, power(faded, rate / 50), 0.0)
        assertArrayEquals(silence, render(silence, cfg))
        val input = sine(1000)
        assertArrayEquals(input, render(input, dry, engine))
    }

    @Test fun onlyOneRoomIsAppliedEvenWhenASceneIsActive() {
        val scene = ToneConfig(scene = SceneEffect.CONCERT)
        assertEquals(V3ReverbPreset.CATHEDRAL, scene.effectiveRoom)
        assertEquals(V3ReverbPreset.PLATE, scene.copy(room = V3ReverbPreset.PLATE).effectiveRoom)
        assertEquals(V3ReverbPreset.NONE, dry.effectiveRoom)
    }

    @Test fun lowRateSkipsNyquistAndBoostedPeaksNeverWrap() {
        val input = sine(1000)
        val above = ToneConfig(List(10) { if (it >= 8) 10f else 0f })
        assertArrayEquals(input, render(input, above, ToneEngine(16000, 1, above)))
        val loud = ShortArray(rate) { (32500 * sin(2 * PI * it / 48)).roundToInt().toShort() }
        val result = render(loud, ToneConfig(List(10) { if (it == 5) 10f else 0f }))
        assertTrue(result[rate - 36] > 31000)
        assertTrue(result[rate - 12] < -31000)
    }
}
