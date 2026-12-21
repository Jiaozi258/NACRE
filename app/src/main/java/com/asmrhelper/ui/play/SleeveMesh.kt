package com.asmrhelper.ui.play

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/**
 * Local coordinates are in the 500-unit square of each print. Each section is
 * centre x,y,z, half-width and half-depth. Rings follow the local tangent.
 * The separate solids intersect through the depth buffer, including at the wrists.
 */
internal class SleeveMesh private constructor(sculpted: Boolean) {
    private val capacity = if (sculpted) 8192 else 6
    private fun buffer(n: Int) = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())
    val vertices = buffer(capacity * 24).asFloatBuffer()
    val indices = buffer(if (sculpted) capacity * 12 else 2).asShortBuffer()
    private fun vertex(x: Float,y: Float,z: Float,nx: Float,ny: Float,nz: Float) {
        vertices.put(x/500f).put(y/500f).put(z/500f).put(nx).put(ny).put(nz)
    }
    init {
        for (corner in intArrayOf(0,1,2,2,1,3))
            vertex((corner%2)*500f,(corner/2)*500f,0f,0f,0f,0f)
    }

    private fun solid(vararg sections: Int) {
        val rings = sections.size/5
        val cuts = 28
        require(rings*5 == sections.size && rings >= 3)
        val base = vertices.position()/6
        for (ring in 0 until rings) {
            val at = ring*5
            val last = max(0,at-5)
            val next = min(sections.size-5,at+5)
            val tx = (sections[next]-sections[last]).toFloat()
            val ty = (sections[next+1]-sections[last+1]).toFloat()
            val length = hypot(tx,ty).coerceAtLeast(1f)
            val ux = tx/length
            val uy = ty/length
            val w = sections[at+3].coerceAtLeast(1)
            val d = sections[at+4].coerceAtLeast(1)
            for (j in 0 until cuts) {
                val angle = 2*PI*j/cuts
                val c = cos(angle).toFloat()
                val s = sin(angle).toFloat()
                val slope = ((sections[next+3]-sections[last+3])*c*c +
                    (sections[next+4]-sections[last+4])*s*s + (sections[next+2]-sections[last+2])*s) / length
                val radius = sections[at+3]*c
                vertex(sections[at] - uy*radius, sections[at+1] + ux*radius,
                    sections[at+2]+sections[at+4]*s, -uy*c*d/w - ux*slope, ux*c*d/w - uy*slope, s)
                if (ring == 0) continue
                val a = base + (ring-1)*cuts + j
                val b = base + (ring-1)*cuts + (j+1)%cuts
                indices.put(a.toShort()).put(b.toShort()).put((a+cuts).toShort())
                indices.put((a+cuts).toShort()).put(b.toShort()).put((b+cuts).toShort())
            }
        }
    }

    private fun macaque() {
        // Seated trunk, near haunch, hind feet.
        solid(249,194,36,0,0, 242,216,39,30,19, 238,247,39,43,29, 235,277,40,45,32, 237,307,38,42,25, 240,326,35,30,14, 240,329,36,0,0)
        solid(212,267,61,0,0, 213,280,63,19,14, 212,303,64,21,19, 214,324,62,15,10, 218,332,61,0,0)
        solid(196,327,61,0,0, 212,329,62,9,10, 232,332,64,7,7, 243,335,63,0,0)
        // Weight-bearing arm and fingers.
        solid(267,222,50,0,0, 268,242,52,14,11, 273,275,56,13,12, 277,307,61,12,10, 281,321,63,10,8, 286,326,63,0,0)
        solid(267,319,63,0,0, 280,321,63,8,8, 300,323,62,6,5, 308,321,61,0,0)
        // Forearm crossing the body, with the hand in front of the chest.
        solid(219,226,59,0,0, 214,241,64,12,12, 204,262,71,14,13, 202,276,76,0,0)
        solid(190,270,77,0,0, 204,270,78,13,11, 223,273,79,12,11, 243,276,80,10,9, 260,271,83,5,6, 268,270,84,0,0)
        solid(248,186,58,0,0, 248,190,60,18,12, 246,205,61,29,25, 245,225,61,32,28, 243,246,62,24,21, 242,256,63,0,0)
        solid(244,215,82,0,0, 243,226,83,10,9, 242,237,84,16,13, 242,249,82,13,8, 242,255,81,0,0)
    }

    private fun diver() {
        // Hips, rib cage and tucked head. The nearer shoulder covers the far arm.
        solid(390,153,47,0,0, 365,142,46,41,25, 326,121,46,58,35, 293,100,46,53,31, 250,95,46,47,35, 205,111,45,53,35, 175,132,45,32,22, 152,152,45,0,0)
        solid(197,118,48,0,0, 181,140,53,35,28, 168,171,54,44,40, 162,195,54,36,28, 160,217,52,14,13, 159,220,52,0,0)
        solid(161,121,30,0,0, 157,151,29,16,14, 135,193,26,9,8, 117,236,22,6,6, 111,244,20,0,0)
        solid(123,233,21,0,0, 109,244,24,9,6, 86,254,24,7,5, 79,256,23,0,0)
        solid(182,111,70,0,0, 208,108,76,26,23, 235,124,84,22,18, 274,163,91,15,14, 308,181,101,16,14, 345,211,112,8,8, 350,221,112,0,0)
        solid(343,201,109,0,0, 352,221,113,9,8, 355,242,117,7,6, 367,270,119,0,0)
        // Two legs with distinct depth and ankle positions.
        solid(361,89,32,0,0, 333,136,33,47,32, 285,220,34,24,19, 253,277,33,18,14, 227,338,31,14,11, 197,401,27,6,6, 182,431,24,0,0)
        solid(377,100,57,0,0, 355,142,56,50,36, 331,183,57,42,27, 284,257,57,24,18, 270,300,58,23,18, 231,368,59,15,12, 208,405,60,10,10, 200,423,60,0,0)
        solid(215,391,57,0,0, 209,415,58,19,13, 183,442,59,15,11, 173,466,60,10,7, 171,476,60,0,0)
    }

    private fun engraving() {
        // A shallow copper relief: drapery, two crossed legs, head, sleeves, folio, stylus.
        solid(103,142,23,0,0, 106,169,24,55,11, 116,201,24,74,16, 109,248,24,70,19, 105,298,24,66,15, 108,355,23,39,11, 103,378,23,0,0)
        solid(117,294,26,0,0, 111,348,27,20,12, 105,389,28,23,13, 91,462,29,12,9, 92,480,29,15,8, 95,487,29,0,0)
        solid(48,230,44,0,0, 62,260,44,26,15, 94,289,45,34,19, 135,316,47,22,14, 187,343,49,12,8, 205,372,51,10,8, 211,381,50,0,0)
        solid(86,120,43,0,0, 86,130,43,32,13, 90,152,44,45,22, 94,181,45,38,18, 100,207,46,15,9, 100,215,45,0,0)
        solid(145,161,37,0,0, 160,180,40,22,14, 169,213,42,22,17, 159,233,45,20,14, 139,256,48,16,13, 131,273,49,0,0)
        solid(58,272,64,0,0, 75,264,64,6,3, 103,258,64,7,3, 141,246,64,4,3, 145,246,64,0,0)
        solid(46,203,54,0,0, 54,221,55,13,9, 67,238,58,14,11, 89,248,64,9,7, 102,259,66,0,0)
        solid(62,212,66,0,0, 72,224,67,2,2, 102,258,68,2,2, 107,263,69,0,0)
    }

    companion object {
        fun create(style: CoverEdition) = SleeveMesh(style.sculpted).apply {
            when (style) {
                CoverEdition.EMEI -> macaque()
                CoverEdition.DIVER -> diver()
                CoverEdition.ILLUSION -> engraving()
                else -> Unit
            }
            vertices.flip()
            indices.flip()
        }
    }
}
