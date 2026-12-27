package com.asmrhelper.ui.play

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.foundation.gestures.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.drawText
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.theme.*
import com.asmrhelper.util.*
import kotlinx.coroutines.delay
import kotlin.math.*

internal fun lyricSeekMs(lineMs: Long, offsetMs: Long) = (lineMs - offsetMs).coerceAtLeast(0L)

internal fun lensScale(distance:Float,power:Int):Float {
    val amount = .55f + power*.27f
    return 1f + amount * (.49f * exp(-distance*distance*.38f) - .305f)
}

@Composable
internal fun LyricWheel(lines:List<WordLyricLine>, progressMs:Long, modifier:Modifier,
    fontSize:Int,lineSpacing:Float,alignment:Int,style:LyricScrollStyle,
    captions:List<WordLyricLine> = emptyList(),activeCaption:String?=null,
    onSeek:((Long)->Unit)?=null,onExit:(()->Unit)?=null,shadow:Boolean=false,
    depth: Float? = null, wordClock: LongState? = null) {
    val state=rememberLazyListState()
    val momentum = remember(lines) { mutableFloatStateOf(0f) }
    val index=stageLine(lines,progressMs)
    val dragged by state.interactionSource.collectIsDraggedAsState()
    val quiet=LowMotion
    val lens=style==LyricScrollStyle.FISHEYE
    val power=LocalAppearance.current.motion["fish_power"]
    val align=when(alignment){1->TextAlign.Left;2->TextAlign.Right;else->TextAlign.Center}
    val density=LocalDensity.current
    val exit by rememberUpdatedState(onExit)
    var browsing by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) {
            browsing=true
            momentum.floatValue=0f
        }
        else if (browsing) {
            while(state.isScrollInProgress) delay(100)
            delay(3000)
            browsing=false
        }
    }
    BoxWithConstraints(modifier.then(if(onExit==null)Modifier else Modifier.pointerInput(Unit) {
        detectTapGestures { exit?.invoke() }
    })) {
        val height=with(density){maxHeight.toPx()}
        val linePx=with(density){(fontSize*lineSpacing).sp.toPx()+12.dp.toPx()}
        val pad=maxHeight*.5f
        LaunchedEffect(index,browsing,lines,height,linePx,activeCaption,captions,quiet) {
            if(browsing || dragged || index !in lines.indices)return@LaunchedEffect
            val visible=state.layoutInfo.visibleItemsInfo.firstOrNull{it.index==index}
            val offset=visible?.size?.div(2) ?: (linePx/2).roundToInt()
            if (quiet || visible == null) {
                momentum.floatValue = 0f
                state.scrollToItem(index,offset)
            } else if (depth != null) {
                val target = visible.offset + visible.size*.5f
                val speed = momentum.floatValue.takeIf { it*target > 0f } ?: 0f
                state.scroll {
                    var last = 0f
                    AnimationState(0f, speed).animateTo(target, spring(.84f,166f)) {
                        scrollBy(value-last)
                        last = value
                        momentum.floatValue = velocity
                    }
                }
                momentum.floatValue = 0f
            } else state.animateScrollToItem(index,offset)
            val current=state.layoutInfo.visibleItemsInfo.firstOrNull{it.index==index} ?: return@LaunchedEffect
            val adjust=current.offset+current.size*.5f
            if(abs(adjust)>1 && !dragged) {
                if(quiet)state.scrollBy(adjust) else state.animateScrollBy(adjust)
            }
        }
        LazyColumn(state=state,modifier=Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=pad),
            userScrollEnabled=onSeek!=null) {
            itemsIndexed(lines){ i,line ->
                val current=i==index
                val sub=captions.getOrNull(i)?.text ?: if(current)activeCaption else null
                val seek=onSeek?.let { action -> { action(line.startMs) } }
                val stage = depth != null && !browsing
                val distance = if (stage) abs(i-index).coerceAtMost(4) else 0
                val scale = if (stage && !quiet) animateFloatAsState(if(current) 1.06f else .92f,
                    spring(dampingRatio=.78f,stiffness=165f),label="stageDepth") else null
                val opacity = if (stage && !quiet) animateFloatAsState(1f-.185f*distance,
                    spring(dampingRatio=.92f,stiffness=if(current) 220f else 135f),label="lyricOpacity") else null
                val softness = if (stage && !quiet && depth!! > 0 && distance>0 && android.os.Build.VERSION.SDK_INT >= 31)
                    Modifier.blur((distance*1.3f*depth!!).dp) else Modifier
                Column(Modifier.fillMaxWidth().graphicsLayer {
                    if(stage) {
                        scaleX=scale?.value ?: 1f
                        scaleY=scaleX
                        alpha=opacity?.value ?: (1f-.18f*distance)
                    }
                    if(lens) {
                        val info=state.layoutInfo.visibleItemsInfo.firstOrNull{it.index==i}
                        if(info!=null){
                            val distance=(info.offset+info.size*.5f)/linePx.coerceAtLeast(1f)
                            val factor=lensScale(distance,power)
                            scaleX=factor
                            scaleY=factor
                            alpha=(1f-.185f*abs(distance)).coerceIn(.15f,1f)
                            rotationX=if(quiet)0f else (distance*-7f).coerceIn(-36f,36f)
                            cameraDistance=16f*this.density
                        }
                    }
                }.then(softness).padding(horizontal=if(lens) 36.dp else 20.dp,vertical=6.dp)) {
                    @Composable fun sentence(text:String, translation:Boolean) {
                        val geometry=remember { arrayOfNulls<TextLayoutResult>(1) }
                        val tap by rememberUpdatedState(seek)
                        val hit=if(seek==null)Modifier else Modifier.semantics {
                            onClick { tap?.invoke();true }
                        }.pointerInput(text) {
                            detectTapGestures { pt ->
                                val layout=geometry[0] ?: return@detectTapGestures
                                if (pt.y < 0 || pt.y >= layout.size.height) {
                                    exit?.invoke()
                                    return@detectTapGestures
                                }
                                val row=layout.getLineForVerticalPosition(pt.y)
                                val rect=layout.getBoundingBox(layout.getOffsetForPosition(pt).coerceIn(0,text.lastIndex))
                                if(pt.x>=layout.getLineLeft(row) && pt.x<=layout.getLineRight(row) &&
                                    pt.y>=rect.top && pt.y<=rect.bottom) {
                                    tap?.invoke()
                                    browsing=false
                                } else exit?.invoke()
                            }
                        }
                        val ink = LocalAccentColor.current
                        val timing = if (current && !translation && stage && wordClock != null)
                            remember(line) { WordSweep(line) } else null
                        val sweeping = timing?.valid == true
                        val light = if (!sweeping) Modifier else Modifier.drawWithContent {
                            drawContent()
                            val layout = geometry[0] ?: return@drawWithContent
                            val progress = timing!!.at(wordClock!!.longValue)
                            if (progress >= text.length) drawText(layout, color=ink)
                            else if (progress > 0f) {
                                val pos = progress.toInt()
                                val row = layout.getLineForOffset(pos)
                                val x = layout.getHorizontalPosition(pos,true)
                                val end = if (pos+1==layout.getLineEnd(row)) layout.getLineRight(row)
                                    else layout.getHorizontalPosition(pos+1,true)
                                if (row>0) clipRect(bottom=layout.getLineTop(row)) { drawText(layout,color=ink) }
                                clipRect(top=layout.getLineTop(row),bottom=layout.getLineBottom(row),
                                    right=x+(end-x)*(progress-pos)) { drawText(layout,color=ink) }
                            }
                        }
                        if(text.isNotBlank())Text(text,
                            color=when{translation->TextSecondary;sweeping->TextPrimary.copy(alpha=.58f);current->ink;else->TextSecondary},
                            fontSize=(fontSize-if(translation)4 else if(current || lens || depth!=null)0 else 2).coerceAtLeast(10).sp,
                            fontWeight=if((current || depth!=null)&&!translation)FontWeight.Bold else FontWeight.Normal,
                            textAlign=align,lineHeight=(fontSize*lineSpacing).sp, onTextLayout={geometry[0]=it},
                            style=androidx.compose.material3.LocalTextStyle.current.copy(
                                lineBreak=androidx.compose.ui.text.style.LineBreak.Heading,
                                shadow=if(shadow)Shadow(Color.Black.copy(.46f),blurRadius=6f) else null),
                            modifier=Modifier.fillMaxWidth().then(hit).then(light))
                    }
                    sentence(line.text,false)
                    if(!sub.isNullOrBlank())sentence(sub,true)
                }
            }
        }
    }
}
