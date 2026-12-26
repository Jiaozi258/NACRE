package com.asmrhelper.player

import kotlin.math.abs

data class HeadphonePreset(
    val brand: String,
    val model: String,
    val values: List<Float>,
    val source: String = "",
    val preampDb: Float = 0f,
    val scaled: Boolean = false
) {
    fun toEqPreset() = EqPreset(model, values, preampDb = preampDb)
}

object HeadphonePresets {
    internal fun parse(row: String): HeadphonePreset {
        val fields = row.split('\t')
        require(fields.size == 15)
        val gains = fields.subList(4, 14).map { it.toFloat() }
        val peak = gains.maxOf { abs(it) }
        // Preserve the curve shape within the same limits as the manual sliders.
        val factor = if (peak > 10f) 10f / peak else 1f
        return HeadphonePreset(fields[0], fields[1], gains.map { (it * factor).coerceIn(-10f, 10f) },
            fields[2], fields[3].toFloat() * factor, peak > 10f)
    }

    fun load(assets: android.content.res.AssetManager): List<HeadphonePreset> {
        val profiles = assets.open("autoeq/profiles.tsv").bufferedReader().useLines { lines ->
            lines.map(::parse).toList()
        }
        return withLegacy(profiles)
    }

    internal fun withLegacy(profiles: List<HeadphonePreset>): List<HeadphonePreset> {
        val names = profiles.map { it.model.lowercase() }.toSet()
        val fallback = legacy.filterNot { "${it.brand} ${it.model}".lowercase() in names }
        return (profiles + fallback).sortedBy { it.brand.lowercase() }
    }

    private val legacy = listOf(
        HeadphonePreset("AKG", "K240 MKII", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 3f)),

        HeadphonePreset("Apple", "AirPods", listOf(1f, 2f, 1f, 0f, -1f, 0f, 1f, 2f, 2f, 2f)),
        HeadphonePreset("Apple", "AirPods Pro", listOf(1f, 2f, 1f, 0f, -1f, 0f, 1f, 2f, 2f, 2f)),
        HeadphonePreset("Apple", "AirPods Max", listOf(2f, 2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f)),

        HeadphonePreset("Beats", "Beats Pro", listOf(4f, 4f, 3f, 2f, 1f, 0f, 0f, 1f, 1f, 1f)),

        HeadphonePreset("Bose", "QuietComfort 35 II", listOf(2f, 3f, 2f, 1f, 0f, -1f, 0f, 1f, 1f, 2f)),

        HeadphonePreset("Huawei", "FreeBuds Pro", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 2f, 2f)),
        HeadphonePreset("Huawei", "FreeBuds 5", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Huawei", "FreeBuds 4i", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 2f, 2f)),
        HeadphonePreset("Huawei", "FreeLace Pro", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 3f)),

        HeadphonePreset("OPPO", "Enco X2", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 2f, 3f)),
        HeadphonePreset("OPPO", "Enco Free2", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("OPPO", "Enco Air3", listOf(2f, 2f, 1f, 0f, -1f, 0f, 1f, 2f, 2f, 2f)),

        HeadphonePreset("Samsung", "EO-IG955 (AKG)", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 3f)),
        HeadphonePreset("Samsung", "Galaxy Buds", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Samsung", "Galaxy Buds+", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Samsung", "Galaxy Buds Live", listOf(2f, 2f, 1f, 0f, 0f, 0f, 0f, 1f, 2f, 2f)),
        HeadphonePreset("Samsung", "Galaxy Buds Pro", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 2f, 2f)),
        HeadphonePreset("Samsung", "Galaxy Buds2", listOf(2f, 2f, 1f, 0f, 0f, 0f, 1f, 1f, 2f, 2f)),

        HeadphonePreset("Sennheiser", "IE 60", listOf(1f, 2f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 2f)),

        HeadphonePreset("Sony", "MDR-EX15LP", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 3f)),
        HeadphonePreset("Sony", "WF-1000XM3", listOf(3f, 4f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 2f)),
        HeadphonePreset("Sony", "WF-1000XM4", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Sony", "WH-1000XM3", listOf(3f, 3f, 2f, 1f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Sony", "WH-H900N", listOf(2f, 3f, 2f, 1f, 0f, 0f, 1f, 1f, 2f, 2f)),
        HeadphonePreset("Sony", "WH-H910N", listOf(2f, 3f, 2f, 1f, 0f, 0f, 1f, 1f, 2f, 2f))
    )

}
