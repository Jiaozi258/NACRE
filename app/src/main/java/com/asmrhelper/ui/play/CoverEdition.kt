package com.asmrhelper.ui.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal enum class CoverEdition(val id: Int, val artist: String, val album: String) {
    VICE(1, "Justice", "Grand Theft Auto VI: Original Score"),
    SILVER(2, "Michael Jackson", "Invincible"),
    SPRAY(3, "Linkin Park", "Meteora"),
    POOL(4, "Nirvana", "Nevermind"),
    STARS(5, "The Smashing Pumpkins", "Mellon Collie and the Infinite Sadness"),
    HOUSE(6, "American Football", "American Football"),
    H3M(7, "陈奕迅", "H³M"),
    BENDS(8, "Radiohead", "The Bends"),
    U87(9, "陈奕迅", "U87"),
    COURT(10, "赵雷", "署前街少年"),
    EARTH(11, "逃跑计划", "世界"),
    ILLUSION(12, "Guns N’ Roses", "Use Your Illusion I"),
    STARBOY(13, "The Weeknd", "Starboy"),
    DAWN(14, "The Weeknd", "Dawn FM"),
    EMEI(15, "刘森", "峨眉"),
    ORBIT(16, "郭顶", "飞行器的执行周期"),
    SEA(17, "Beyond", "海阔天空"),
    FOG(18, "万能青年旅店", "冀西南林路行"),
    DIVER(19, "万能青年旅店", "万能青年旅店"),
    ETCH(20, "草东没有派对", "丑奴儿"),
    LOVER(21, "Taylor Swift", "Lover"),
    SPIRAL(22, "She Her Her Hers", "SPIRAL"),
    PRISM(23, "Pink Floyd", "The Dark Side of the Moon"),
    FOIL(24, "Daft Punk", "Random Access Memories"),
    BLOOM(25, "Coldplay", "A Head Full of Dreams"),
    HOOD(26, "周杰伦", "范特西"),
    PARLOR(27, "周杰伦", "叶惠美"),
    GRASS(28, "周杰伦", "七里香"),
    SCAN(29, "周杰伦", "八度空间"),
    ORANGE(30, "陶喆", "黑色柳丁"),
    FABLE(31, "王菲", "寓言"),
    KEPLER(32, "孙燕姿", "克卜勒"),
    PAPER(33, "林俊杰", "第二天堂"),
    FRAME(34, "张悬", "神的游戏"),
    STRINGS(35, "陈绮贞", "太阳"),
    SECOND(36, "五月天", "第二人生"),
    PETAL(37, "朴树", "生如夏花"),
    WINDOW(38, "许巍", "时光，漫步"),
    VERMILION(39, "痛仰乐队", "不要停止我的音乐"),
    OCEAN(40, "告五人", "我肯定在几百年前就说过爱你"),
    ASH(41, "草东没有派对", "瓦合"),
    TAPE(42, "伍佰 & China Blue", "浪人情歌"),
    LEAVES(43, "方大同", "橙月"),
    NEGATIVE(44, "王菲", "浮躁"),
    REGISTER(45, "陈奕迅", "...3mm"),
    EMBERS(46, "Pink Floyd", "Wish You Were Here"),
    CHIMNEYS(47, "Pink Floyd", "Animals"),
    ROADS(48, "Radiohead", "OK Computer"),
    RIDGE(49, "Radiohead", "Kid A"),
    RAINBOW(50, "Radiohead", "In Rainbows"),
    WINGS(51, "Linkin Park", "Hybrid Theory"),
    SHORE(52, "Linkin Park", "Minutes to Midnight"),
    AMBER(53, "Nirvana", "In Utero"),
    HEART(54, "Green Day", "American Idiot"),
    AM(55, "Arctic Monkeys", "AM"),
    WINDOWS(56, "Arctic Monkeys", "Favourite Worst Nightmare"),
    PARTICLE(57, "The Strokes", "Is This It"),
    CRAYON(58, "The Strokes", "The New Abnormal"),
    ROOM(59, "Oasis", "Definitely Maybe"),
    STREET(60, "Oasis", "(What’s the Story) Morning Glory?"),
    CROSSING(61, "The Beatles", "Abbey Road"),
    INK(62, "The Beatles", "Revolver"),
    TURNTABLE(63, "The Rolling Stones", "Let It Bleed"),
    NEWS(64, "Led Zeppelin", "Led Zeppelin"),
    PULSAR(65, "Joy Division", "Unknown Pleasures"),
    FOREST(66, "Taylor Swift", "folklore"),
    FLAME(67, "Taylor Swift", "Midnights"),
    INSTANT(68, "Taylor Swift", "1989"),
    SATIN(70, "Billie Eilish", "Happier Than Ever"),
    YACHT(71, "Lana Del Rey", "Norman Fucking Rockwell!"),
    CHROME(72, "Lana Del Rey", "Born to Die"),
    TAIL(73, "The Weeknd", "After Hours"),
    ECLIPSE(74, "The Weeknd", "Hurry Up Tomorrow"),
    SILK(75, "Michael Jackson", "Thriller"),
    CLOCK(76, "Michael Jackson", "Dangerous"),
    DISCO(77, "Beyoncé", "RENAISSANCE"),
    DRIVE(78, "Dua Lipa", "Future Nostalgia"),
    SOUND(79, "Lady Gaga", "Chromatica"),
    SILVER_PRINT(80, "Adele", "21"),
    BLONDE(81, "Frank Ocean", "Blonde"),
    DAMN(82, "Kendrick Lamar", "DAMN."),
    RAYS(83, "Kanye West", "Graduation"),
    FOLD(84, "Kanye West", "808s & Heartbreak"),
    SCREEN(85, "Tyler, The Creator", "IGOR"),
    METAL(86, "Daft Punk", "Discovery"),
    THREAD(87, "Daft Punk", "Homework"),
    CROSS(88, "Justice", "†"),
    CURRENT(90, "Tame Impala", "Currents"),
    DUNE(91, "Tame Impala", "The Slow Rush"),
    BEETLE(92, "Massive Attack", "Mezzanine"),
    WATERMARK(93, "Aphex Twin", "Selected Ambient Works 85–92"),
    XX(94, "The xx", "xx"),
    GLOBE(95, "Coldplay", "Parachutes"),
    BLOCKS(96, "Coldplay", "X&Y"),
    VARNISH(97, "Coldplay", "Viva la Vida or Death and All His Friends"),
    VELVET(98, "Beach House", "Depression Cherry"),
    SMOKE(99, "Cigarettes After Sex", "Cigarettes After Sex"),
    CD(100, "宇多田光", "First Love");

    val reactive get() = id in reactiveIds
    val sculpted get() = this == ILLUSION || this == EMEI || this == DIVER

    companion object {
        private val reactiveIds = setOf(9,35,51,54,55,65,82,84,96)
        private val separators = Regex("""\s*(?:[,，/&;、|]| feat\.? | ft\.? | × )\s*""")
        private val suffix = Regex("""\s*(?:- |\(|\[)(?:(?:\d{4} )?remaster(?:ed)?(?: \d{4})?|explicit|deluxe(?: edition| version)?|expanded edition|\d+th anniversary(?: edition)?|ep|single|original album|专辑|末日版|加強版|加强版)[)\]]?$""")
        private val punctuation = Regex("""[^\p{L}\p{N}†]+""")
        private fun clean(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC).lowercase().trim()
        private fun key(s: String) = punctuation.replace(clean(s), "")
        private val artistAliases = mapOf(
            "陳奕迅" to "陈奕迅", "趙雷" to "赵雷", "劉森" to "刘森", "郭頂" to "郭顶",
            "萬能青年旅店" to "万能青年旅店", "Omnipotent Youth Society" to "万能青年旅店",
            "草東沒有派對" to "草东没有派对", "No Party For Cao Dong" to "草东没有派对",
            "周杰倫" to "周杰伦", "Jay Chou" to "周杰伦", "Eason Chan" to "陈奕迅",
            "孫燕姿" to "孙燕姿", "林俊傑" to "林俊杰", "張懸" to "张悬", "陳綺貞" to "陈绮贞",
            "樸樹" to "朴树", "許巍" to "许巍", "痛仰" to "痛仰乐队", "伍佰" to "伍佰 & China Blue",
            "逃跑計劃" to "逃跑计划", "宇多田ヒカル" to "宇多田光", "Hikaru Utada" to "宇多田光",
            "Smashing Pumpkins" to "The Smashing Pumpkins", "Beatles" to "The Beatles"
        ).mapKeys { key(it.key) }.mapValues { key(it.value) }
        private val byTitle by lazy {
            buildMap<String, CoverEdition> {
                for (e in CoverEdition.entries) put(key(e.album), e)
                fun alias(e: CoverEdition, vararg labels: String) = labels.forEach { put(key(it), e) }
                alias(VICE,"Grand Theft Auto VI: Original Score（游戏《侠盗猎车手6》原声带）","Grand Theft Auto VI: Original Score by Justice")
                alias(ILLUSION,"Use Your Illusion II","Use Your Illusion 1","Use Your Illusion 2","Use Your Illusion","Use Your Illusion I / II")
                alias(PRISM,"月之暗面","Dark Side of the Moon")
                alias(HOUSE,"American Football (LP1)","American Football (1999)")
                alias(H3M,"好好好卖","好好好賣","H³M 好好好賣","H³M 好好好卖")
                alias(ORBIT,"飛行器的執行週期"); alias(SEA,"海闊天空"); alias(FOG,"Inside the Cable Temple")
                alias(DIVER,"萬能青年旅店","Omnipotent Youth Society")
                alias(ETCH,"醜奴兒","醜奴儿","The Servile"); alias(ASH,"The Clod")
                alias(HOOD,"Fantasy"); alias(PARLOR,"葉惠美"); alias(SCAN,"八度空間")
                alias(FRAME,"神的遊戲")
                alias(STRINGS,"太陽"); alias(VERMILION,"不要停止我的音樂")
                alias(OCEAN,"我肯定在幾百年前就說過愛你"); alias(CROSS,"Cross","† (Cross)")
                alias(CD,"First Love (Remastered 2014)"); alias(INSTANT,"1989 (Original)")
                alias(PARTICLE,"Is This It (US Version)"); alias(STREET,"Morning Glory")
            }
        }
        fun match(artist: String, album: String): CoverEdition? {
            if (album.isBlank() || artist.isBlank()) return null
            var title = clean(album)
            repeat(3) { title = title.replace(suffix, "") }
            val item = byTitle[key(title)] ?: return null
            val primary = key(item.artist)
            fun accepts(s: String): Boolean {
                val id = key(s)
                return id == primary || artistAliases[id] == primary
            }
            return item.takeIf { accepts(artist) || separators.split(clean(artist)).any(::accepts) }
        }
    }
}

internal data class LightPoint(val x: Float, val y: Float)
internal data class CoverLight(val pixels: IntArray, val points: List<LightPoint>)

/** Downsampled once per image. Keep lights on the artwork even on devices without RuntimeShader. */
internal object CoverExposure {
    const val SIDE = 320
    private const val N = SIDE * SIDE

    fun develop(style: CoverEdition, pixels: IntArray): CoverLight? {
        require(pixels.size == N)
        if (style.id !in 23..25) return null
        val red = FloatArray(N)
        val green = FloatArray(N)
        val blue = FloatArray(N)
        val peaks = IntArray(2) { -1 }
        val scores = FloatArray(2)
        var left = 0
        var right = 0
        var center = 0
        var dark = 0
        var outer = 0
        for (i in pixels.indices) {
            val x = (i % SIDE + .5f) / SIDE
            val y = (i / SIDE + .5f) / SIDE
            val color = pixels[i]
            val r = (color shr 16 and 255) / 255f
            val g = (color shr 8 and 255) / 255f
            val b = (color and 255) / 255f
            val high = max(r, max(g, b))
            val chroma = high - min(r, min(g, b))
            val dx = x - .5f
            val dy = y - .5f
            val radius = sqrt(dx*dx + dy*dy)
            if (high < .23f) dark++
            if (high < .15f || color ushr 24 < 160) continue
            var rr = r
            var gg = g
            var bb = b
            val power: Float
            when (style) {
                CoverEdition.PRISM -> {
                    // Exclude the red sticker on the 2015 reissue.
                    if (y !in .15f.. .67f || x < .32f && y < .33f) continue
                    if (x < .30f && high > .58f && chroma < .22f) left++
                    if (x > .70f && chroma > .36f) right++
                    if (x > .88f && chroma > .36f) outer++
                    if (x in .35f.. .65f && high > .38f) center++
                    power = if (chroma > .28f) 1.45f else 2.6f
                    if (chroma < .28f) {
                        rr *= .62f
                        gg *= .91f
                        bb = high
                    }
                    if (x in .37f.. .47f && y in .32f.. .45f) {
                        val score = high + x * .48f - chroma
                        if (score > scores[0]) { scores[0] = score; peaks[0] = i }
                    }
                }
                CoverEdition.FOIL -> {
                    // Keep the handwriting and dark background matte. Split the two alloys.
                    val rim = min((x + y - .54f) / .065f, (.417f - radius) / .045f).coerceIn(0f, 1f)
                    if (rim <= 0f || y < .16f) continue
                    if (x < .5f && b > .6f) left++
                    if (x > .5f && r - b > .22f) right++
                    val side = if (x < .5f) 0 else 1
                    val targetX = if (side == 0) .30f else .74f
                    val score = high + min(r, min(g, b)) - abs(x-targetX) - abs(y-.5f)
                    if (score > scores[side]) { scores[side] = score; peaks[side] = i }
                    val grain = ((i * 1103515245 + 12345) ushr 24) / 255f
                    val tint = (y * 3f + x * 2f + high + grain * .2f) % 1f
                    rr = if (side == 0) .32f + tint * .55f else 1f
                    gg = .6f + .4f * (1f - abs(tint * 2f - 1f))
                    bb = if (side == 0) 1f else .21f + tint * .5f
                    power = high * rim * (.56f + grain * .60f)
                }
                CoverEdition.BLOOM -> {
                    if (chroma < .18f) continue
                    if (radius < .23f) center++
                    if (radius > .36f && x < .25f && y > .65f) outer++
                    if (radius > .36f) right++
                    power = if (radius < .25f) 4.1f else .45f
                    rr = (r - high + chroma).coerceAtLeast(0f)
                    gg = (g - high + chroma).coerceAtLeast(0f)
                    bb = (b - high + chroma).coerceAtLeast(0f)
                }
                else -> return null
            }
            red[i] = rr * power
            green[i] = gg * power
            blue[i] = bb * power
        }
        // Reject placeholders, alternate sleeves, and mislabelled tracks.
        val recognized = when (style) {
            CoverEdition.PRISM -> dark > N * .6f && left > 30 && right > 350 && outer > 180 && center > 80
            CoverEdition.FOIL -> dark > N * .4f && left > 700 && right > 300
            CoverEdition.BLOOM -> center > 300 && right > 2000 && outer > 300
            else -> false
        }
        if (!recognized) return null
        val result = IntArray(N)
        val scratch = FloatArray(N)
        for ((channel, source) in arrayOf(red, green, blue).withIndex()) {
            val soft = source.copyOf()
            blur(soft, scratch, 2)
            blur(soft, scratch, 2)
            val haze = soft.copyOf()
            blur(haze, scratch, 7)
            blur(haze, scratch, 7)
            for (i in result.indices) {
                val value = (source[i] * .42f + soft[i] * .86f + haze[i] * .9f)
                result[i] = result[i] or ((value * 255).roundToInt().coerceIn(0,255) shl (16 - channel*8))
            }
        }
        // Encode light as straight-alpha colour on transparent black for a regular source-over layer.
        for (i in result.indices) {
            val c = result[i]
            val r = c shr 16
            val g = c shr 8 and 255
            val b = c and 255
            val a = max(r, max(g,b))
            if (a != 0) result[i] = (a shl 24) or ((r*255/a) shl 16) or ((g*255/a) shl 8) or (b*255/a)
        }
        return CoverLight(result, peaks.filter { it >= 0 }.map {
            LightPoint((it % SIDE + .5f) / SIDE, (it / SIDE + .5f) / SIDE)
        })
    }

    // Transpose while filtering so both passes read contiguous rows.
    private fun blur(values: FloatArray, temp: FloatArray, radius: Int) {
        fun pass(src: FloatArray, dst: FloatArray) {
            for (y in 0 until SIDE) {
                val start = y * SIDE
                var sum = 0f
                for (x in 0 until radius) sum += src[start+x]
                for (x in 0 until SIDE) {
                    if (x+radius < SIDE) sum += src[start+x+radius]
                    if (x > radius) sum -= src[start+x-radius-1]
                    dst[x*SIDE+y] = sum / (radius*2 + 1)
                }
            }
        }
        pass(values, temp)
        pass(temp, values)
    }
}
