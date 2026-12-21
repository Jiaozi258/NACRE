package com.asmrhelper.ui.play

import android.graphics.Bitmap
import kotlin.math.*

/** Cheap colour and layout gates for sleeves with multiple incompatible editions. */
internal object SleeveCheck {
    fun accepts(style: CoverEdition, bitmap: Bitmap): Boolean {
        if (bitmap.width < 48 || bitmap.width.toFloat()/bitmap.height !in .97f..1.03f) return false
        val sample = Bitmap.createScaledBitmap(bitmap, 40, 40, true)
        val pixels = IntArray(1600)
        sample.getPixels(pixels, 0, 40, 0, 0, 40, 40)
        return matches(style, pixels)
    }

    fun matches(style: CoverEdition, pixels: IntArray): Boolean {
        var bright = 0
        var dark = 0
        var red = 0
        var blue = 0
        var gold = 0
        var low = 255
        var high = 0
        var chromaMin = 255
        var chromaMax = 0
        var subject = 0
        var left = 0
        for ((i,c) in pixels.withIndex()) {
            val r = c ushr 16 and 255
            val g = c ushr 8 and 255
            val b = c and 255
            val light = (r+2*g+b)/4
            val chroma = max(r,max(g,b)) - min(r,min(g,b))
            chromaMin = min(chromaMin,chroma)
            chromaMax = max(chromaMax,chroma)
            low = min(low,light)
            high = max(high,light)
            if (light > 165) bright++
            if (light < 85) dark++
            if (r-g>45 && r-b>45) red++
            if (b-r>42) blue++
            if (r-b>43 && g-b>26) gold++
            if (i%40 in 15..23 && i/40 in 15..26 && r-g < 44) subject++
            if (i%40 in 4..11 && i/40 in 11..25 && light < 60) left++
        }
        if (high-low<24 && chromaMax-chromaMin<40) return false
        return when (style) {
            CoverEdition.ILLUSION -> (red+gold>350 || blue>350) && left>12
            CoverEdition.EMEI -> red>950 && subject>12
            CoverEdition.DIVER -> gold>600 && dark>60
            CoverEdition.HOUSE -> dark>450
            CoverEdition.PARTICLE -> blue>160 && gold+red>35
            CoverEdition.HEART -> dark>500 && red>25
            CoverEdition.STARBOY -> red>230 && blue>50
            CoverEdition.H3M -> bright>640
            CoverEdition.POOL -> blue>450
            CoverEdition.SPIRAL -> blue>300
            CoverEdition.OCEAN -> blue>60 && bright>550
            CoverEdition.AM, CoverEdition.PULSAR, CoverEdition.XX -> dark>800
            CoverEdition.VICE -> dark>560 && red+blue>120
            else -> true
        }
    }

    fun cool(bitmap: Bitmap): Boolean {
        val c = bitmap.getPixel(bitmap.width/5,bitmap.height/8)
        return (c and 255) > (c ushr 16 and 255)
    }
}
