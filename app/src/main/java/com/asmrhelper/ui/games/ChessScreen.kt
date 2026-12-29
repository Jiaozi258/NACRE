package com.asmrhelper.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.asmrhelper.ui.theme.*
import kotlin.math.*

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.*

@Composable
internal fun ChessScreen(east:Boolean, close:()->Unit) {
    val id=if(east)0 else 2
    val prefs=townPrefs()
    val unlocked=prefs.getBoolean("gift$id",false)
    var fancy by remember { mutableStateOf(unlocked && prefs.getBoolean("skin$id",true)) }
    var difficulty by remember { mutableStateOf(AiDifficulty.CHALLENGE) }
    var first by rememberSaveable(east){mutableStateOf(prefs.getBoolean("first$id",true))}
    var ask by remember { mutableStateOf(false) }
    var game by remember { mutableIntStateOf(0) }
    var history by remember(east,first,game){ mutableStateOf(listOf(Position.start(east))) }
    var pick by remember(history){ mutableIntStateOf(-1) }
    var promote by remember(history,pick){ mutableStateOf(emptyList<Turn>()) }
    val pos=history.last()
    val myTurn=pos.white==first
    fun swap(){
        ask=false
        first=!first
        prefs.edit().putBoolean("first$id",first).apply()
        pick=-1
    }
    val moves=remember(pos){ pos.moves() }
    val check=remember(pos){ pos.inCheck() }
    val end=when {
        moves.isEmpty() -> if(check||east) (if(myTurn)"本局惜败" else "你赢了") else "逼和"
        pos.draw() || history.count { it.copy(silent=0)==pos.copy(silent=0) }>=3 -> "和棋"
        else -> null
    }
    val next=moves.filter { it.from==pick }
    val won=remember(history) { end!=null }
    TownResult(id,won,when(end){"本局惜败"->-1;"你赢了"->1;else->0})
    LaunchedEffect(pos,difficulty,end,first,game){
        if(!myTurn && end==null){
            delay(320)
            val choice=withContext(Dispatchers.Default){ pos.choose(difficulty.ordinal) }
            if(choice!=null && history.last()==pos)history=history+pos.after(choice)
        }
    }
    val gold=if(fancy) Color(0xFFFFD784) else Color(0xFF613C24)
    val light=if(fancy) Color(0xFF436475) else Color(0xFFFFDEA2)
    val dark=if(fancy) Color(0xFF193342) else Color(0xFFAB663C)
    val w=pos.width
    Column(Modifier.fillMaxSize().then(if (Ios) Modifier.iosPage() else Modifier.background(DarkSurface)).systemBarsPadding().verticalScroll(rememberScrollState()).padding(15.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        GameTopBar(if(east)"中国象棋" else "国际象棋","",{game++;pick=-1},close)
        Choices(if(east)listOf("执红 · 先手","执黑 · 后手") else listOf("执白 · 先手","执黑 · 后手"),if(first)0 else 1){ side->
            if((side==0)!=first){
                if(end==null && history.size>(if(first)1 else 2))ask=true else swap()
            }
        }
        if(ask)com.asmrhelper.ui.components.FrostedAlertDialog(
            onDismissRequest={ask=false},title={Text("换边重新开局？")},text={Text("本局棋步将被清空。")},
            confirmButton={TextButton(onClick={swap()}){Text("换边")}},
            dismissButton={TextButton(onClick={ask=false}){Text("继续下棋")}})
        DifficultySelector(difficulty){difficulty=it}
        Text(end ?: ((if(myTurn) "轮到你" else if(east)"怡在想棋" else "Jason 在想棋")+
            if(check)" · 将军" else ""),color=TextPrimary,fontWeight=FontWeight.Bold)
        val glyph=remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign=android.graphics.Paint.Align.CENTER
        } }
        Canvas(Modifier.widthIn(max=540.dp).fillMaxWidth().aspectRatio(w.toFloat()/pos.rows)
            .clip(RoundedCornerShape(8.dp)).background(light).pointerInput(pos,pick,end,first){
                detectTapGestures { point ->
                    if(!myTurn || end!=null)return@detectTapGestures
                    val visual=(point.y*pos.rows/size.height).toInt().coerceIn(0,pos.rows-1)*w+
                        (point.x*w/size.width).toInt().coerceIn(0,w-1)
                    val j=pos.oriented(visual,first)
                    val hit=next.filter { it.to==j }
                    when {
                        hit.size>1 -> promote=hit
                        hit.size==1 -> history=history+pos.after(hit.first())
                        else -> pick=if(pos.board[j]!='.' && pos.board[j].isUpperCase()==first && pick!=j)j else -1
                    }
                }
            }){
            val d=size.width/w
            fun cell(x:Int,y:Int)=Offset((x+.5f)*d,(y+.5f)*d)
            fun mark(x:Int,y:Int,u:Int,v:Int)=drawLine(gold,cell(x,y),cell(u,v),1.3.dp.toPx())
            if(east){
                for(y in 0..9)mark(0,y,8,y)
                for(x in 0..8){mark(x,0,x,4);mark(x,5,x,9)}
                mark(0,4,0,5);mark(8,4,8,5)
                for(y in listOf(0,7)){ mark(3,y,5,y+2);mark(5,y,3,y+2) }
                glyph.textSize=d*.46f;glyph.color=gold.toArgb()
                drawContext.canvas.nativeCanvas.drawText("楚  河                         汉  界",size.width/2,5.16f*d,glyph)
            }
            for((i,c) in pos.board.withIndex()){
                val visual=pos.oriented(i,first)
                val center=cell(visual%w,visual/w)
                val corner=center-Offset(d/2,d/2)
                if(!east && (i%w+i/w)%2==1)drawRect(dark,corner,androidx.compose.ui.geometry.Size(d,d))
                if(i==pick)drawRect(Color(0x8860FFCC),corner,androidx.compose.ui.geometry.Size(d,d))
                if(next.any{it.to==i})drawCircle(Color(0xFF08966E),if(c=='.')d*.135f else d*.48f,center,
                    style=if(c=='.') androidx.compose.ui.graphics.drawscope.Fill else Stroke(d*.065f))
                if(c=='.')continue
                val white=c.isUpperCase()
                val text=if(east){
                    val ink=if(white)Color(0xFFB72920) else Color(0xFF182735)
                    drawCircle(if(fancy)Color(0xFFFFEFCB) else Color(0xFFFFCB80),d*.41f,center)
                    drawCircle(ink,d*.39f,center,style=Stroke(d*.035f))
                    glyph.color=ink.toArgb()
                    glyph.textSize=d*.55f
                    (if(white)"帅仕相马车炮兵" else "将士象马车砲卒")["kabnrcp".indexOf(c.lowercaseChar())].toString()
                }else{
                    glyph.textSize=d*.81f
                    glyph.color=if(white)android.graphics.Color.WHITE else android.graphics.Color.BLACK
                    "♚♛♜♝♞♟"["kqrbnp".indexOf(c.lowercaseChar())].toString()
                }
                val y=center.y-(glyph.ascent()+glyph.descent())/2
                if(!east){
                    val fill=glyph.color
                    glyph.style=android.graphics.Paint.Style.STROKE
                    glyph.color=if(white)0xFF352114.toInt() else 0xFFFFDB9D.toInt()
                    glyph.strokeWidth=d*.05f
                    drawContext.canvas.nativeCanvas.drawText(text,center.x,y,glyph)
                    glyph.style=android.graphics.Paint.Style.FILL;glyph.color=fill
                }
                drawContext.canvas.nativeCanvas.drawText(text,center.x,y,glyph)
            }
        }
        if(promote.isNotEmpty())Row { promote.forEach { t ->
            TextButton(onClick={history=history+pos.after(t)}){Text("后车象马"["QRBN".indexOf(t.promote)].toString())}
        }}
        Text(if(!first)"执黑后行 · 点棋子查看可以走的位置" else if(east)"执红先行 · 点棋子查看可以走的位置" else "执白先行 · 点棋子查看可以走的位置",color=TextSecondary)
        Sideline(id,when {history.size==1->-1;end!=null->3;check && !myTurn->2;history.size>=11->1;else->0},
            if(east)"慢慢想，厨房那锅我开的小火。" else "这局我得把眼镜擦一擦了。",
            if(east)"哟，冲着我的将来的呀！" else "好一个将军。我漏看了这条线。",
            if(east)"收棋我来。再喝口茶？" else "我想把这盘记下来，借我一支笔好吗？")
        if(unlocked)TextButton(onClick={ fancy=!fancy;prefs.edit().putBoolean("skin$id",fancy).apply() }){
            Text(if(fancy)"切换原木棋盘" else if(east)"切换金线漆棋" else "切换海蓝藏书棋")
        }
    }
}
