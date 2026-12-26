package com.asmrhelper.ui.play

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.asmrhelper.util.WordLyricLine
import java.text.BreakIterator
import kotlin.math.*

// A stage retains only the current verse and its immediate neighbours. Never cache bitmaps per lyric.
private class Block(val text: CharSequence, size: Float, width: Float, height: Float,
                    alignment: Layout.Alignment, face: Typeface, spacing: Float, shadow: Boolean) {
    val ink = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = face
        textSize = size
        if (shadow) setShadowLayer(size * .1f, 0f, size * .035f, 0x77000000)
    }
    val layout: StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, ink, width.toInt().coerceAtLeast(1))
        .setAlignment(alignment).setIncludePad(true).setLineSpacing(0f, spacing)
        .setMaxLines(14).setEllipsize(TextUtils.TruncateAt.END).build()
    val fit = min(1f, height / layout.height.coerceAtLeast(1))
    val h = layout.height * fit

    fun paint(canvas: Canvas, x: Float, y: Float, color: Int, opacity: Float = 1f,
              zoom: Float = 1f, outline: Boolean = false, sweep: Float = -1f) {
        if (opacity <= 0f) return
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(zoom * fit, zoom * fit)
        canvas.translate(-layout.width * .5f, -layout.height * .5f)
        ink.color = color
        ink.alpha = (opacity * 255).toInt().coerceIn(0,255)
        ink.style = if (outline) Paint.Style.STROKE else Paint.Style.FILL
        ink.strokeWidth = max(1f, ink.textSize * .022f)
        if (sweep >= 0f && sweep < text.length) {
            val offset = sweep.toInt()
            val row = layout.getLineForOffset(offset)
            val left = layout.getPrimaryHorizontal(offset)
            val right = if (offset + 1 == layout.getLineEnd(row)) layout.getLineRight(row)
                else layout.getPrimaryHorizontal(offset + 1)
            val edge = left + (right - left) * (sweep - offset)
            canvas.save()
            canvas.clipRect(0, 0, layout.width, layout.getLineTop(row))
            layout.draw(canvas)
            canvas.restore()
            canvas.clipRect(0f, layout.getLineTop(row).toFloat(), edge, layout.getLineBottom(row).toFloat())
        }
        layout.draw(canvas)
        canvas.restore()
    }
}

private class Letter(val start: Int, val end: Int, val x: Float, val y: Float, val dx: Float, val dy: Float)

internal class StageDrawing(
    private val style: Performance, lines: List<WordLyricLine>, private val index: Int,
    private val w: Float, private val h: Float, font: Float, spacing: Float,
    alignment: Int, private val color: Int, private val accent: Int, shadow: Boolean
) {
    private val line = lines[index]
    private val x = w / 2
    private val y = h / 2
    private val unit = min(w,h)
    private val size = font.coerceAtMost(unit * .17f)
    private val serif = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val middle = Layout.Alignment.ALIGN_CENTER
    private val align = when (alignment) {
        1 -> Layout.Alignment.ALIGN_NORMAL
        2 -> Layout.Alignment.ALIGN_OPPOSITE
        else -> middle
    }
    private fun emphasis(text: String): CharSequence {
        if (text.isBlank()) return text
        val boundaries = BreakIterator.getWordInstance()
        boundaries.setText(text)
        val anchor = (text.length * (.22f + .18f * (index % 4))).toInt()
        val start = boundaries.preceding(anchor+1).coerceAtLeast(0)
        val end = boundaries.following(anchor).takeIf { it > start } ?: text.length
        return android.text.SpannableString(text).apply {
            setSpan(android.text.style.StyleSpan(Typeface.BOLD_ITALIC),start,end,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    private val focus = when (style) {
        Performance.WHISPER -> Block(emphasis(line.text), size*1.13f, w*.72f, h*.73f, Layout.Alignment.ALIGN_NORMAL,
            Typeface.SERIF, 1.18f, shadow)
        Performance.VERSE -> Block(line.text, size*1.4f, w*.79f, h*.56f, middle, serif, 1.05f, shadow)
        Performance.POSTER -> Block(line.text, size*.96f, w*.49f, h*.49f, Layout.Alignment.ALIGN_NORMAL,
            Typeface.DEFAULT_BOLD, 1.04f, shadow)
        Performance.CLOCK -> Block(line.text, size*.93f, w*.91f, h*.24f, middle, serif, 1f, shadow)
        Performance.STILL -> Block(line.text, size, w*.92f, h*.42f, middle, Typeface.DEFAULT_BOLD, 1f, shadow)
        Performance.ORBIT -> Block(line.text, size*1.14f, w*.83f, h*.35f, middle, Typeface.DEFAULT_BOLD, 1f, shadow)
        else -> Block(line.text, size*1.21f, w*.85f, h*.72f, align, Typeface.DEFAULT_BOLD,
            spacing.coerceIn(1f,1.25f), shadow)
    }
    private val radius = when (style) {
        Performance.ORBIT -> 3
        Performance.STILL, Performance.POSTER -> 1
        else -> 0
    }
    private val neighbours = Array(radius*2+1) { slot ->
        val item = lines.getOrNull(index+slot-radius)
        val poster = style == Performance.POSTER
        if (item == null || slot == radius) null else Block(item.text, size * if (poster) .6f else .72f,
            w * if (poster) .48f else .85f, h * if (style == Performance.ORBIT) .14f else .20f,
            if (poster) Layout.Alignment.ALIGN_NORMAL else middle, Typeface.DEFAULT, 1f, shadow)
    }
    private val letters = ArrayList<Letter>()
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val arc = Path()
    private val dialSize = min(w*.86f, h*.65f)
    private val clockY = h*.365f
    private var label = lines.getOrNull(index+1)?.text.orEmpty()
    private val number = "%02d".format(index+1)

    init {
        if ((style == Performance.SCATTER || style == Performance.GLOW) && line.text.length <= 110 &&
            !android.text.BidiFormatter.getInstance().isRtl(line.text)) {
            val layout = focus.layout
            val iterator = BreakIterator.getCharacterInstance()
            iterator.setText(line.text)
            var start = iterator.first()
            var end = iterator.next()
            while (end != BreakIterator.DONE) {
                val row = layout.getLineForOffset(start)
                if (!line.text[start].isWhitespace()) {
                    val px = layout.getPrimaryHorizontal(start) - layout.width*.5f
                    val py = layout.getLineBaseline(row) - layout.height*.5f
                    val seed = (index*61 + start*137).toFloat()
                    letters.add(Letter(start,end,px,py,sin(seed)*w*.27f,cos(seed*1.8f)*h*.28f))
                }
                start = end
                end = iterator.next()
            }
        }
        if (style == Performance.CLOCK) {
            val r = dialSize*.43f
            arc.addArc(x-r,clockY-r,x+r,clockY+r,195f,150f)
            pen.textSize = min(size*.62f, r*.2f)
            pen.textAlign = Paint.Align.CENTER
            pen.typeface = serif
            label = TextUtils.ellipsize(label, TextPaint(pen), r*2.06f, TextUtils.TruncateAt.END).toString()
        }
    }
    private fun rule(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, alpha: Float, wide: Float=1f) {
        pen.color = accent
        pen.alpha = (alpha*255).toInt().coerceIn(0,255)
        pen.strokeWidth = max(1f,unit*.003f)*wide
        c.drawLine(x1,y1,x2,y2,pen)
    }

    fun draw(c: Canvas, time: Long, motion: Float, words: Boolean, bands: FloatArray?) {
        val p = stageProgress(line,time)
        val sweep = if (words) sungOffset(line,time) else -1f
        val arrival = ((time-line.startMs)/520f).coerceIn(0f,1f)
        val enter = (1-arrival)*(1-arrival)*motion
        when (style) {
            Performance.STILL -> {
                val offset = focus.h*.5f + min(size*.64f,h*.045f)
                neighbours[0]?.let { it.paint(c,x,y-offset-it.h/2,color,.54f) }
                focus.paint(c,x,y,color)
                neighbours[2]?.let { it.paint(c,x,y+offset+it.h/2,color,.54f) }
            }
            Performance.GLOW, Performance.SCATTER -> {
                val scatter = style == Performance.SCATTER
                if (motion == 0f || letters.isEmpty()) {
                    focus.paint(c,x,y,color,if (words) .48f else 1f,1f-enter*.07f)
                    if (words) focus.paint(c,x,y,accent,sweep=sweep)
                } else {
                    c.save()
                    c.translate(x,y+sin(p*6.283f)*unit*.011f*motion)
                    c.scale(focus.fit,focus.fit)
                    val ink = focus.ink
                    var i = 0
                    while (i < letters.size) {
                        val letter = letters[i++]
                        val fraction = if (!words) arrival else ((sweep-letter.start)/(letter.end-letter.start)).coerceIn(0f,1f)
                        val distance = (1-fraction)*motion
                        val k = if (scatter) (1-arrival*.76f)*distance else distance
                        val pop = sin(fraction*PI.toFloat())*motion
                        c.save()
                        c.translate(letter.x + if (scatter) letter.dx*k else 0f,
                            letter.y + if (scatter) letter.dy*k else -pop*size*.14f)
                        c.rotate(if (scatter) 36*k*sign(letter.dx) else -12f*pop)
                        if (!scatter && pop > .01f) {
                            pen.color = accent
                            pen.alpha = (pop*60).toInt()
                            c.drawCircle(size*.49f,-size*.46f,size*.76f*pop,pen)
                        }
                        ink.color = if (fraction > 0f) accent else color
                        ink.alpha = (255-110*k).toInt()
                        c.drawText(line.text,letter.start,letter.end,0f,0f,ink)
                        c.restore()
                    }
                    c.restore()
                }
            }
            Performance.WHISPER -> {
                val cx = w*(.46f+.045f*(index%3)+.02f*(p-.5f)*motion)
                val cy = y + enter*size
                val scale = 1f + (p-.5f)*.08f*motion
                rule(c,cx-w*.36f,cy-focus.h*.55f,cx-w*(.31f-.18f*p),cy-focus.h*.55f,.85f,2f)
                focus.paint(c,cx,cy,color,1-enter*.45f,scale)
                if (words) focus.paint(c,cx,cy,accent,zoom=scale,sweep=sweep)
            }
            Performance.POSTER -> {
                val cx = w*.26f
                val cy = y+enter*size*.5f
                neighbours[0]?.let { it.paint(c,cx,cy-focus.h/2-it.h/2-h*.04f,color,.45f) }
                neighbours[2]?.let { it.paint(c,cx,cy+focus.h/2+it.h/2+h*.04f,color,.57f) }
                focus.paint(c,cx,cy,color)
                if (words) focus.paint(c,cx,cy,accent,sweep=sweep)
                if (bands != null && bands.isNotEmpty()) {
                    for (i in 0 until 32) {
                        val a = bands[i*bands.size/32].coerceIn(0f,1f)
                        val bx = w*(.04f+i*.029f)
                        rule(c,bx,h*.98f,bx,h*(.973f-.065f*a),.72f,2.5f)
                    }
                } else rule(c,w*.04f,h*.96f,w*(.04f+.9f*p),h*.96f,.75f)
            }
            Performance.CLOCK -> {
                val r = dialSize*.5f
                c.save()
                c.rotate((p*6f).toInt()*motion,x,clockY)
                repeat(60) { tick ->
                    val major = tick%5 == 0
                    rule(c,x,clockY-r,x,clockY-r*(if (major) .90f else .96f),if (major) .93f else .42f,if (major) 2f else 1f)
                    c.rotate(6f,x,clockY)
                }
                c.restore()
                pen.color = color
                pen.style = Paint.Style.FILL
                if (label.isNotBlank()) c.drawTextOnPath(label,arc,0f,pen.textSize*.55f,pen)
                c.save()
                c.rotate(p*360f*motion,x,clockY)
                rule(c,x,clockY-r*.62f,x,clockY-r*.99f,1f,2.5f)
                c.restore()
                focus.paint(c,x,h*.84f,color)
                if (words) focus.paint(c,x,h*.84f,accent,sweep=sweep)
            }
            Performance.VERSE -> {
                val l = w*.055f
                val top = y-focus.h*.5f-unit*.074f
                val bottom = h-top
                rule(c,l,top,w-l-w*.25f*enter,top,.95f)
                rule(c,l+w*.25f*enter,bottom,w-l,bottom,.95f)
                rule(c,l,top,l,top+unit*.06f,.8f)
                rule(c,w-l,bottom,w-l,bottom-unit*.06f,.8f)
                pen.color = color
                pen.textSize = size*.48f
                pen.typeface = serif
                c.drawText(number,l,top-size*.19f,pen)
                focus.paint(c,x,y,color,outline=true)
                focus.paint(c,x,y,accent,sweep=if(words) sweep else line.text.length*p)
            }
            Performance.ORBIT -> {
                val rx = w*.32f
                val ry = h*.29f
                c.save()
                c.rotate(-10f,x,y)
                pen.style = Paint.Style.STROKE
                pen.strokeWidth = unit*.0025f
                pen.color = accent
                pen.alpha = 70
                c.drawOval(x-rx,y-ry,x+rx,y+ry,pen)
                for (i in 0..6) {
                    val item = neighbours[i] ?: continue
                    val angle = (i-3+enter)*.9f
                    val depth = (1+cos(angle))*.5f
                    item.paint(c,x+rx*sin(angle),y+ry*cos(angle),color,.2f+.5f*depth,.38f+.29f*depth)
                }
                c.restore()
                focus.paint(c,x+w*.14f*enter,y+h*.12f,color,1f-enter*.38f,1f-enter*.3f)
                if (words) focus.paint(c,x+w*.14f*enter,y+h*.12f,accent,zoom=1f-enter*.3f,sweep=sweep)
            }
            else -> focus.paint(c,x,y,color)
        }
    }
}
