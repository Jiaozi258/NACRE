package com.asmrhelper.ui.play

import androidx.compose.foundation.gestures.*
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
    onSeek:((Long)->Unit)?=null,onExit:(()->Unit)?=null,shadow:Boolean=false) {
    val state=rememberLazyListState()
    val index=lines.currentLineIndex(progressMs).coerceAtLeast(0)
    val dragged by state.interactionSource.collectIsDraggedAsState()
    val quiet=LowMotion
    val lens=style==LyricScrollStyle.FISHEYE
    val power=LocalAppearance.current.motion["fish_power"]
    val align=when(alignment){1->TextAlign.Left;2->TextAlign.Right;else->TextAlign.Center}
    val density=LocalDensity.current
    val exit by rememberUpdatedState(onExit)
    var browsing by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) browsing=true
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
        LaunchedEffect(index,browsing,lines,height,linePx,activeCaption) {
            if(browsing || dragged || index !in lines.indices)return@LaunchedEffect
            val visible=state.layoutInfo.visibleItemsInfo.firstOrNull{it.index==index}
            val offset=visible?.size?.div(2) ?: (linePx/2).roundToInt()
            if(quiet || visible==null)state.scrollToItem(index,offset) else state.animateScrollToItem(index,offset)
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
                val sub=if(captions.isNotEmpty())captions.captionFor(line) else if(current)activeCaption else null
                val seek=onSeek?.let { action -> { action(line.startMs) } }
                Column(Modifier.fillMaxWidth().graphicsLayer {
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
                }.padding(horizontal=if(lens) 36.dp else 20.dp,vertical=6.dp)) {
                    @Composable fun sentence(text:String, translation:Boolean) {
                        val geometry=remember { arrayOfNulls<TextLayoutResult>(1) }
                        val tap by rememberUpdatedState(seek)
                        val hit=if(seek==null)Modifier else Modifier.semantics {
                            onClick { tap?.invoke();true }
                        }.pointerInput(text) {
                            detectTapGestures { pt ->
                                val layout=geometry[0] ?: return@detectTapGestures
                                val row=layout.getLineForVerticalPosition(pt.y)
                                val rect=layout.getBoundingBox(layout.getOffsetForPosition(pt).coerceIn(0,text.lastIndex))
                                if(pt.x>=layout.getLineLeft(row) && pt.x<=layout.getLineRight(row) &&
                                    pt.y>=rect.top && pt.y<=rect.bottom) {
                                    tap?.invoke()
                                    browsing=false
                                } else exit?.invoke()
                            }
                        }
                        if(text.isNotBlank())Text(text,
                            color=when{translation->TextSecondary;current->LocalAccentColor.current;else->TextSecondary},
                            fontSize=(fontSize-if(translation)4 else if(current || lens)0 else 2).coerceAtLeast(10).sp,
                            fontWeight=if(current&&!translation)FontWeight.Bold else FontWeight.Normal,
                            textAlign=align,lineHeight=(fontSize*lineSpacing).sp, onTextLayout={geometry[0]=it},
                            style=androidx.compose.material3.LocalTextStyle.current.copy(
                                shadow=if(shadow)Shadow(Color.Black.copy(.46f),blurRadius=6f) else null),
                            modifier=Modifier.fillMaxWidth().then(hit))
                    }
                    sentence(line.text,false)
                    if(!sub.isNullOrBlank())sentence(sub,true)
                }
            }
        }
    }
}
