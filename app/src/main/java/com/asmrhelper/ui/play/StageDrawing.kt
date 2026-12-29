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
internal class Block(val text: CharSequence, size: Float, width: Float, height: Float,
                    alignment: Layout.Alignment, face: Typeface, spacing: Float, private val shadow: Boolean) {
    val ink = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = face
        textSize = size
        if (shadow) setShadowLayer(size * .1f, 0f, size * .035f, 0x77000000)
    }
    // Layout is the API 26 equivalent of the API 29 LineBreaker constant.
    @android.annotation.SuppressLint("WrongConstant")
    val layout: StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, ink, width.toInt().coerceAtLeast(1))
        .setAlignment(alignment).setIncludePad(true).setLineSpacing(0f, spacing)
        .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED)
        .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE).build()
    val fit = min(1f, height / layout.height.coerceAtLeast(1))
    val h = layout.height * fit

    fun resetShadow() {
        if (shadow) ink.setShadowLayer(ink.textSize*.1f,0f,ink.textSize*.035f,0x77000000)
        else ink.clearShadowLayer()
    }

    fun paint(canvas: Canvas, x: Float, y: Float, color: Int, opacity: Float = 1f,
              sweep: Float = -1f) {
        if (opacity <= 0f) return
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(fit, fit)
        canvas.translate(-layout.width * .5f, -layout.height * .5f)
        ink.color = color
        ink.alpha = (opacity * 255).toInt().coerceIn(0,255)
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

private class Phrase(val start: Int, val end: Int, val x: Float, val y: Float,
                     val width: Float, val dx: Float, val dy: Float, val arrival: Long)

internal class StageDrawing(
    private val style: Performance, lines: List<WordLyricLine>, index: Int,
    private val w: Float, private val h: Float, font: Float, spacing: Float,
    alignment: Int, private val color: Int, private val accent: Int, shadow: Boolean,
    caption: String,
    face: Typeface, boldFace: Typeface
) {
    private val line = lines[index]
    private val sweep = WordSweep(line)
    private val until = lineEnd(lines,index)
    private val glow = style == Performance.GLOW
    private val units = if (glow) sungUnits(line,until) else emptyList()
    private val clock = style == Performance.CLOCK
    private val poster = style == Performance.POSTER
    private val scatter = style == Performance.SCATTER
    private val wide = w > h
    private val unit = min(w,h)
    private val size = font.coerceAtMost(unit * .15f)
    private val middle = Layout.Alignment.ALIGN_CENTER
    private val left = Layout.Alignment.ALIGN_NORMAL
    private val align = when {
        clock -> middle
        poster -> left
        alignment == 1 -> left
        alignment == 2 -> Layout.Alignment.ALIGN_OPPOSITE
        else -> middle
    }
    private val diameter = min(w*.86f,h*.61f)
    val coverSize = if (clock) diameter*.58f else if (wide) min(w*.4f,h*.73f) else min(w*.72f,h*.42f)
    val coverX = if (poster && wide) w*.25f else w*.5f
    val coverY = if (clock) h*.333f else if (wide) h*.48f else h*.234f
    val textX = if (poster && wide) w*.742f else w*.5f
    val textY = if (clock) h*.836f else if (poster) h*(if(wide) .45f else .702f) else h*.46f
    private val width = w * when {
        poster && wide -> .446f
        poster -> .85f
        scatter -> .78f
        else -> .92f
    }
    private val limit = h * when {
        clock -> .283f
        poster && wide -> .45f
        poster -> .214f
        glow -> .55f
        else -> .81f
    }
    private val mainSize = size * if (clock || poster) .96f else 1.2f
    private val focus = Block(line.text,mainSize,width,limit,align,boldFace,
        spacing.coerceIn(1f,1.23f),shadow)
    private val sub = if (caption.isBlank()) null else Block(caption,size*.73f,width,limit,align,
        face,1.08f,shadow)
    private val extra = if (sub == null) 0f else sub.h + size*.34f
    private val fit = min(1f,limit / (focus.h + extra).coerceAtLeast(1f))
    private val following = if (poster || glow) lines.getOrNull(index+1)?.text?.takeIf { it.isNotBlank() }?.let {
        Block(it,size*.75f,width,h*.132f,align,face,1f,false)
    } else null
    // A small prefiltered mask works on pre-Android 12 devices too.
    private val soft = if (poster && following != null) {
        val b = following
        val scale = min(.18f, 256f / width)
        val image = android.graphics.Bitmap.createBitmap(max(1,(width*scale).roundToInt()),
            max(1,(b.h*scale).roundToInt()), android.graphics.Bitmap.Config.ALPHA_8)
        val canvas = Canvas(image)
        canvas.scale(scale,scale)
        b.paint(canvas,width*.5f,b.h*.5f,android.graphics.Color.WHITE)
        image
    } else null
    private val softBounds = android.graphics.RectF()
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val phrases = ArrayList<Phrase>()
    private val upper = Path()
    private val lower = Path()
    private val silk = if (glow) Array(26) { i ->
        val k = i / 25f
        Path().apply {
            moveTo(-w*.14f,h*(.28f+.17f*k))
            cubicTo(w*.33f,h*(.14f+.32f*k),w*.59f,h*(.91f-.13f*k),w*1.14f,h*(.54f-.28f*k))
        }
    } else emptyArray()
    private val before: String
    private val after: String
    private var seconds = -1L
    private var timeLabel = ""

    init {
        pen.typeface = face
        if (clock) {
            val r = diameter*.394f
            upper.addArc(coverX-r,coverY-r,coverX+r,coverY+r,202f,136f)
            lower.addArc(coverX-r,coverY-r,coverX+r,coverY+r,158f,-136f)
            pen.textSize = min(size*.58f,r*.196f)
            pen.textAlign = Paint.Align.CENTER
            val paint = TextPaint(pen)
            fun label(i: Int) = TextUtils.ellipsize(lines.getOrNull(i)?.text.orEmpty(),paint,
                r*2.12f,TextUtils.TruncateAt.END).toString()
            before = label(index-1)
            after = label(index+1)
        } else {
            before = ""
            after = ""
        }
        if (scatter && line.text.length <= 144 &&
            !android.text.BidiFormatter.getInstance().isRtl(line.text)) {
            val layout = focus.layout
            val iterator = BreakIterator.getCharacterInstance()
            iterator.setText(line.text)
            var start = iterator.first()
            var end = iterator.next()
            var word = 0
            var wordEnd = line.words.firstOrNull()?.text?.length ?: 0
            while (end != BreakIterator.DONE) {
                val row = layout.getLineForOffset(start)
                val ch = line.text[end-1]
                val boundary = !scatter || end == line.text.length || end == layout.getLineEnd(row) ||
                    ch in "，。！？、,.!?…" || (end-start >= 5 && (ch.isWhitespace() || ch.code >= 0x3000))
                if (boundary) {
                    while (word < line.words.lastIndex && wordEnd <= start) {
                        word++
                        wordEnd += line.words[word].text.length
                    }
                    val arrival = if (sweep.valid) line.words[word].startMs else line.startMs
                    val px = layout.getPrimaryHorizontal(start) - layout.width*.5f
                    val py = layout.getLineBaseline(row) - layout.height*.5f
                    val sign = if ((index+phrases.size)%2 == 0) -1f else 1f
                    phrases.add(Phrase(start,end,px,py,focus.ink.measureText(line.text,start,end),sign*w*.082f,sign*size*.58f,arrival))
                    start = end
                }
                end = iterator.next()
            }
        }
    }

    private fun rule(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, alpha: Float, wide: Float=1f) {
        pen.color = accent
        pen.alpha = (alpha*255).toInt().coerceIn(0,255)
        pen.strokeWidth = max(1f,unit*.003f)*wide
        c.drawLine(x1,y1,x2,y2,pen)
    }

    private fun dial(c: Canvas, position: Long, now: Long, resting: Boolean) {
        val r = diameter*.5f
        val progress = linePhase(now,line.startMs,until)
        c.save()
        c.translate(coverX,coverY)
        repeat(60) { tick ->
            val major = tick % 5 == 0
            rule(c,0f,-r,0f,-r*(if (major) .912f else .96f),
                if (tick < progress * 60) .98f else if (major) .56f else .27f, if (major) 2f else 1f)
            c.rotate(6f)
        }
        c.restore()
        pen.color = color
        pen.alpha = 171
        pen.textSize = min(size*.58f,r*.15445f)
        if (!resting) {
            if (before.isNotEmpty()) c.drawTextOnPath(before,upper,0f,pen.textSize*.36f,pen)
            if (after.isNotEmpty()) c.drawTextOnPath(after,lower,0f,pen.textSize*.36f,pen)
        }
        c.save()
        pen.style = Paint.Style.STROKE
        pen.color = accent
        pen.strokeWidth = max(1f,unit*.004f)
        c.drawArc(coverX-r,coverY-r,coverX+r,coverY+r,-90f,progress*360f,false,pen)
        pen.style = Paint.Style.FILL
        c.rotate(progress*360f,coverX,coverY)
        rule(c,coverX,coverY+r*.1f,coverX,coverY-r*.97f,1f,1.6f)
        c.drawCircle(coverX,coverY,r*.034f,pen)
        c.drawCircle(coverX,coverY-r*.97f,r*.029f,pen)
        c.restore()
        if (seconds != position/1000L) {
            seconds = position/1000L
            timeLabel = (seconds/60).toString().padStart(2,'0') + ":" + (seconds%60).toString().padStart(2,'0')
        }
        pen.textSize = min(size*.74f,h*.034f)
        pen.color = color
        c.drawText(timeLabel,coverX,h*.682f,pen)
    }

    private fun preview(c: Canvas) {
        val b = following ?: return
        val y = if (poster) h*(if(wide) .815f else .902f) else
            max(h*.665f, textY + (focus.h+extra)*fit*.5f + b.h*.5f + h*.035f)
        if (soft == null) b.paint(c,textX,y,color,.52f)
        else {
            softBounds.set(textX-width*.5f,y-b.h*.5f,textX+width*.5f,y+b.h*.5f)
            pen.color = color
            pen.alpha = 118
            pen.isFilterBitmap = true
            c.drawBitmap(soft,null,softBounds,pen)
        }
    }

    private fun luminous(c: Canvas, y: Float, now: Long, motion: Float) {
        val layout = focus.layout
        val ink = focus.ink
        c.save()
        c.translate(0f,y)
        c.scale(focus.fit,focus.fit)
        c.translate(-layout.width*.5f,-layout.height*.5f)
        // Use the original layout for shaping and bidi runs, even for long wrapped words.
        for (k in units.indices) {
            val token = units[k]
            val phase = token.phase(now)
            val pulse = sin(phase * PI.toFloat()) * motion
            val strength = (phase * 3f).coerceIn(0f,1f)
            ink.color = android.graphics.Color.argb(255,
                ((color shr 16 and 255)*(1-strength)+(accent shr 16 and 255)*strength).toInt(),
                ((color shr 8 and 255)*(1-strength)+(accent shr 8 and 255)*strength).toInt(),
                ((color and 255)*(1-strength)+(accent and 255)*strength).toInt())
            ink.alpha = (126+129*strength).toInt()
            if (pulse>.02f) ink.setShadowLayer(size*.25f*pulse,0f,0f,accent)
            var start = token.from
            while (start < token.to) {
                val row = layout.getLineForOffset(start)
                val end = min(token.to,layout.getLineEnd(row))
                if (end <= start) break
                val rtl = layout.isRtlCharAt(start)
                val x = layout.getPrimaryHorizontal(start)
                val baseline = layout.getLineBaseline(row)-pulse*size*.115f
                c.save()
                if (pulse>.02f) c.rotate(-3.8f*pulse,x,baseline)
                c.drawTextRun(line.text,start,end,layout.getLineStart(row),layout.getLineEnd(row),
                    if (rtl) x-ink.measureText(line.text,start,end) else x,baseline,rtl,ink)
                c.restore()
                start = end
            }
            if (pulse>.02f) focus.resetShadow()
        }
        c.restore()
    }

    private fun fragments(c: Canvas, y: Float, time: Long, motion: Float, offset: Float) {
        c.save()
        c.translate(0f,y)
        c.scale(focus.fit,focus.fit)
        val ink = focus.ink
        var i = 0
        while (i < phrases.size) {
            val part = phrases[i++]
            val sung = if (offset < 0) 1f else ((offset-part.start)/(part.end-part.start)).coerceIn(0f,1f)
            val pulse = if (sung > 0f && sung < 1f) sin(sung*PI.toFloat()) * motion else 0f
            val lead = if (offset < 0) line.startMs else part.arrival
            val arrive = ((lead-time)/330f).coerceIn(0f,1f)
            val drift = if (scatter) (if (lead == line.startMs)
                (1f-(time-lead)/245f).coerceIn(0f,1f) else arrive) * motion else 0f
            val x = part.x + part.dx*drift*drift
            val baseline = part.y + part.dy*drift*drift - pulse*size*(if(scatter) .025f else .106f)
            ink.color = if (offset < 0) accent else color
            ink.alpha = ((if (offset < 0) 255 else 145) * (1f-drift*.62f)).toInt()
            if (sung < 1f || offset < 0) c.drawText(line.text,part.start,part.end,x,baseline,ink)
            if (offset >= 0f && sung > 0) {
                ink.color = accent
                if (pulse > .01f && !scatter) ink.setShadowLayer(size*.26f*pulse,0f,0f,accent)
                if (sung < 1f) {
                    c.save()
                    c.clipRect(x,baseline-mainSize*1.35f,x+part.width*sung,baseline+mainSize*.5f)
                }
                c.drawText(line.text,part.start,part.end,x,baseline,ink)
                if (sung < 1f) c.restore()
                if (pulse > .01f && !scatter) focus.resetShadow()
            }
        }
        c.restore()
    }

    fun draw(c: Canvas, time: Long, motion: Float, position: Long, resting: Boolean, preview: Boolean) {
        if (clock) dial(c,position,time,resting)
        if (glow && !resting) {
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=unit*.0022f
            pen.color=accent
            val t=time*.001f
            c.save()
            c.rotate(5f*sin(t*.89f)*motion,w*.5f,h*.5f)
            for(i in silk.indices) {
                pen.alpha=(14f+7f*cos(i*.48f+t*motion)).toInt()
                c.drawPath(silk[i],pen)
            }
            c.restore()
            pen.style=Paint.Style.FILL
        }
        if (!resting) preview(c)
        if (resting) return
        val offset = if (!poster && !preview) sweep.at(time) else -1f
        val fade = if (preview) 1f else ((time-line.startMs)/260f).coerceIn(0f,1f)
        val enter = (1-fade)*(1-fade)*motion
        val opacity = 1f - enter*.48f
        c.save()
        val breath = if(glow) size*.083f*sin(time*.002f)*motion else 0f
        c.translate(textX,textY + enter*size*.43f + breath)
        c.scale(fit,fit)
        val y = -extra*.5f
        if (glow && units.isNotEmpty()) {
            luminous(c,y,time,motion)
        } else if (motion > 0f && phrases.isNotEmpty()) {
            fragments(c,y,time,motion,offset)
        } else {
            focus.paint(c,0f,y,if (poster) color else if (offset < 0f) accent else color,opacity * if (offset < 0f) 1f else .55f)
            if (offset >= 0f) focus.paint(c,0f,y,accent,sweep=offset)
        }
        sub?.paint(c,0f,focus.h*.5f+size*.17f,color,opacity*.83f)
        c.restore()
    }
}
