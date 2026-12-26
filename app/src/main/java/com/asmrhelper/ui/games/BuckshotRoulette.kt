package com.asmrhelper.ui.games

import androidx.compose.runtime.saveable.rememberSaveable
import com.asmrhelper.ui.theme.LowMotion
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.*
import androidx.compose.animation.core.tween
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.studio.tr
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.Crossfade
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import com.asmrhelper.ui.components.AppButton as Button
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val PLAYER = 0
private const val AI = 1

private enum class BrItem(val labelRes: Int) {
    MAGNIFIER(R.string.game_br_item_0),
    CIGARETTE(R.string.game_br_item_1),
    BEER(R.string.game_br_item_2),
    SHOTGUN(R.string.game_br_item_3),
    HANDCUFFS(R.string.game_br_item_4),
    ADRENALINE(R.string.game_br_item_5),
    CONVERTER(R.string.game_br_item_6),
    PHONE(R.string.game_br_item_7),
    BOMB(R.string.game_br_item_8),
    MEDICINE(R.string.game_br_item_9)
}

private enum class BrPhase { SETUP, DEALING, PLAYING, OVER }

private data class BrConfig(
    val hpMin: Int = 2,
    val hpMax: Int = 6,
    val bulletMin: Int = 2,
    val bulletMax: Int = 8,
    val liveMin: Int = 1,
    val liveMax: Int = 6
) : java.io.Serializable

private data class BrMessage(val res: Int, val number: Int? = null) : java.io.Serializable {
    @Composable
    fun text(): String = if (number == null) stringResource(res) else stringResource(res, number)
}

private data class BrState(
    val phase: BrPhase = BrPhase.SETUP,
    val config: BrConfig = BrConfig(),
    val playerHp: Int = 0,
    val aiHp: Int = 0,
    val maxHp: Int = 0,
    val chamber: List<Boolean> = emptyList(), // true = 实弹
    val currentTurn: Int = PLAYER,
    val playerItems: List<BrItem> = emptyList(),
    val aiItems: List<BrItem> = emptyList(),
    val itemDeck: List<BrItem> = emptyList(),
    val shotgun: Boolean = false,
    val handcuffed: Boolean = false,
    val bombOwner: Int = -1,
    val message: BrMessage? = null,
    val winner: Int = -1,
    val round: Int = 1,
    val dealtHeart: Int? = null,
    val dealtBullets: Int? = null,
    val events: List<String> = emptyList(),
    val aiBudget: Int = -1,
    val aiKnown: Boolean? = null,
    val dealtLive: Int? = null
) : java.io.Serializable

@Composable
internal fun BuckshotRouletteScreen(onClose: () -> Unit) {
    var difficulty by rememberSaveable { mutableStateOf(AiDifficulty.CASUAL) }
    var state by rememberSaveable { mutableStateOf(initialBrState()) }
    val local=townPrefs()
    var moon by remember{mutableStateOf(local.getBoolean("gift7",false)&&local.getBoolean("skin7",true))}
    androidx.compose.runtime.DisposableEffect(local){
        val watch=android.content.SharedPreferences.OnSharedPreferenceChangeListener { pref,k->
            if(k=="skin7")moon=pref.getBoolean("skin7",true)
        }
        local.registerOnSharedPreferenceChangeListener(watch)
        onDispose {local.unregisterOnSharedPreferenceChangeListener(watch)}
    }
    TownResult(7,state.phase==BrPhase.OVER,if(state.winner==PLAYER)1 else -1)
    var showRules by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val prefs = remember { context.getSharedPreferences("nacre_game",0) }
    var speed by remember { mutableIntStateOf(prefs.getInt("pace",1)) }
    var feedback by remember { mutableStateOf(prefs.getBoolean("feedback",false)) }
    var sounds by remember { mutableStateOf(prefs.getBoolean("sounds",false)) }
    var history by rememberSaveable { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val paused = !foreground || history
    val me = stringResource(R.string.game_you)
    val foe = tr("恶魔","Opponent")
    val action = tr("使用了","used")
    val turn = tr("行动","acts")
    val hp = tr("生命","HP")
    val nextRound = tr("进入下一轮，双方补牌","New round, drawing items")
    val skipped = tr("跳过一次行动","misses a turn")
    val hidden = tr("查看了私有信息","inspected private information")
    val unchanged = tr("没有产生效果","no effect")
    val passed = tr("状态已转移","status transferred")
    val gameTone = remember(sounds) {
        if (sounds) runCatching { android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,15) }.getOrNull() else null
    }
    DisposableEffect(gameTone) { onDispose { gameTone?.release() } }
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver { _,_ -> foreground=owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    fun commit(next: BrState, item: BrItem? = null, target: Int? = null) {
        val prior = state
        if(prior.phase!=BrPhase.PLAYING || paused) return
        val who=if(prior.currentTurn==PLAYER) me else foe
        val lines=mutableListOf<String>()
        var line=if(item!=null) "$who $action "+context.getString(item.labelRes) else
            "$who $turn → "+if(target==PLAYER) me else foe
        fun delta(name:String,from:Int,to:Int) {
            if(from!=to) line+=" · $name $hp $from → "+to.coerceAtLeast(0)
        }
        delta(me,prior.playerHp,next.playerHp)
        delta(foe,prior.aiHp,next.aiHp)
        val privateInfo=item==BrItem.PHONE || item==BrItem.MAGNIFIER
        val note=next.message
        if(privateInfo && prior.currentTurn==AI) line+=" · $hidden"
        else if(note!=null && note.res!=R.string.game_br_reload && note.res!=R.string.game_br_skipped) {
            line+=" · "+if(note.number==null) context.getString(note.res) else context.getString(note.res,note.number)
        } else if(item!=null && note==null) line+=" · $unchanged"
        lines+=line
        if(prior.bombOwner>=0 && next.bombOwner>=0 && prior.bombOwner!=next.bombOwner) lines+=passed
        if(prior.handcuffed && !next.handcuffed) lines+=(if(prior.currentTurn==AI) me else foe)+" · "+skipped
        if(next.round!=prior.round) lines+=nextRound
        state=next.copy(events=(prior.events+lines).takeLast(160),
            aiBudget=if(next.currentTurn!=AI || target!=null) -1 else next.aiBudget,
            aiKnown=if(next.currentTurn!=AI || target!=null || next.round!=prior.round) null else next.aiKnown)
        if(feedback && prior.currentTurn!=next.currentTurn)
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        gameTone?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,55)
    }

    fun backToSetup() { state = initialBrState(config=state.config) }
    fun restartSame() { state = initialBrState(config = state.config).copy(phase = BrPhase.DEALING) }
    fun updateConfig(c: BrConfig) {
        val low = c.liveMin.coerceAtMost(c.bulletMin)
        state = state.copy(config=c.copy(liveMin=low,liveMax=c.liveMax.coerceIn(low,c.bulletMax)))
    }

    // 发牌流程
    LaunchedEffect(state.phase, foreground) {
        if (foreground && state.phase == BrPhase.DEALING) {
            val cfg = state.config
            delay(500)
            val hp = Random.nextInt(cfg.hpMin, cfg.hpMax + 1)
            state = state.copy(dealtHeart = hp)
            delay(600)
            val bullets = Random.nextInt(cfg.bulletMin, cfg.bulletMax + 1)
            state = state.copy(dealtBullets = bullets)
            delay(600)
            val live = minOf(Random.nextInt(cfg.liveMin, minOf(cfg.liveMax,bullets) + 1), bullets)
            state = state.copy(dealtLive = live)
            delay(600)
            var s = state.copy(
                maxHp = hp, playerHp = hp, aiHp = hp,
                chamber = buildChamber(bullets, live),
                itemDeck = newItemDeck(),
                message = BrMessage(R.string.game_br_loaded)
            )
            state = s
            delay(600)
            s = drawItems(s, PLAYER, Random.nextInt(1, 4))
            s = drawItems(s, AI, Random.nextInt(1, 4))
            s = s.copy(message = BrMessage(R.string.game_br_draw))
            state = s
            delay(600)
            val first = Random.nextInt(2)
            s = s.copy(
                currentTurn = first,
                events = listOf(context.getString(if(first==PLAYER) R.string.game_br_first else R.string.game_br_ai_first)),
                phase = BrPhase.PLAYING,
                round = 1,
                message = if (first == PLAYER) BrMessage(R.string.game_br_first) else BrMessage(R.string.game_br_ai_first)
            )
            state = s
        }
    }

    // 人机回合
    LaunchedEffect(state.phase, state.currentTurn, paused, speed) {
        if(paused || state.phase!=BrPhase.PLAYING || state.currentTurn!=AI) return@LaunchedEffect
        val interval=listOf(1900L,1250L,500L)[speed.coerceIn(0,2)]
        while(state.phase==BrPhase.PLAYING && state.currentTurn==AI) {
            delay(interval)
            if(state.aiBudget<0) state=state.copy(aiBudget=when(difficulty){
                AiDifficulty.CASUAL -> if(Random.nextFloat()<0.35f) 1 else 0
                AiDifficulty.CHALLENGE -> 2
                AiDifficulty.DUEL -> 3
            })
            val item=if(state.aiBudget>0) aiItemOrder(state,difficulty)
                .firstOrNull { canUseItem(state,AI,it) } else null
            if(item!=null) {
                val next=brUseItem(state,AI,item)
                commit(next.copy(aiBudget=state.aiBudget-1),item)
            } else {
                val target=aiChooseTarget(state,difficulty)
                commit(brShoot(state,AI,target),target=target)
            }
        }
    }

    if(history) AlertDialog(onDismissRequest={history=false},title={Text(tr("行动记录 · 已暂停","Turn log · paused"))},
        text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())) {
                TextButton({speed=(speed+1)%3;prefs.edit().putInt("pace",speed).apply()}) {
                    Text(tr("演示速度","Pace")+" · "+listOf(tr("慢速","Slow"),tr("标准","Normal"),tr("快速","Fast"))[speed])
                }
                TextButton({feedback=!feedback;prefs.edit().putBoolean("feedback",feedback).apply()}) {
                    Text(tr("回合振动","Haptics") + if(feedback) " ✓" else " –")
                }
                TextButton({sounds=!sounds;prefs.edit().putBoolean("sounds",sounds).apply()}) {
                    Text(tr("行动提示音","Action sounds") + if(sounds) " ✓" else " –")
                }
                state.events.asReversed().forEach { event ->
                    Text(event,Modifier.padding(vertical=9.dp),fontSize=14.sp,color=TextPrimary)
                }
            }
        },confirmButton={TextButton({history=false}) {Text(stringResource(R.string.common_back))}})

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if(moon) androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xff281339),Color(0xff3f204b),Color(0xff100f25))) else androidx.compose.ui.graphics.SolidColor(DarkSurface))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        GameTopBar(
            title = stringResource(R.string.game_br_title),
            scoreLabel = if (state.phase == BrPhase.PLAYING || state.phase == BrPhase.OVER) {
                stringResource(R.string.game_round, state.round)
            } else "",
            onRestart = { backToSetup() },
            onClose = onClose
        )

        if (state.phase==BrPhase.PLAYING || state.phase==BrPhase.OVER) {
            val player=state.currentTurn==PLAYER
            val tone=if(moon&&player)Color(0xffffde88) else if(moon)Color(0xffedb3ff) else if(player) Color(0xFF96E6D6) else Color(0xFFFFC294)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(if(moon&&player)Color(0xff5f3047) else if(moon)Color(0xff372256) else if(player) Color(0xFF142F38) else Color(0xFF382338))
                .clickable { history=true }.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Canvas(Modifier.size(46.dp)) {
                    drawCircle(tone.copy(.25f),style=Stroke(1.dp.toPx()))
                    if (player) {
                        for(n in 0..7) rotate(n*22.5f) {
                            drawOval(tone.copy(.8f),Offset(size.width*.12f,size.height*.33f),
                                androidx.compose.ui.geometry.Size(size.width*.76f,size.height*.34f),style=Stroke(1.dp.toPx()))
                        }
                    } else {
                        fun point(x:Float,y:Float)=Offset(size.width*x,size.height*y)
                        val path=androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width*.15f,size.height*.2f)
                            listOf(.5f to .38f,.85f to .2f,.75f to .68f,.5f to .86f,.25f to .68f).forEach { (x,y)->lineTo(size.width*x,size.height*y) }
                            close()
                        }
                        drawPath(path,tone,style=Stroke(1.5.dp.toPx()))
                        drawLine(tone,point(.3f,.49f),point(.42f,.55f),2.dp.toPx())
                        drawLine(tone,point(.7f,.49f),point(.58f,.55f),2.dp.toPx())
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if(state.phase==BrPhase.OVER) tr("对局结束","Game over")
                        else if(player) tr("现在轮到你","Your turn") else tr("恶魔正在行动","Opponent acting"),
                        Modifier.semantics { liveRegion=LiveRegionMode.Polite },color=tone,fontWeight=FontWeight.Bold,fontSize=18.sp)
                    Text(tr("查看记录与暂停","History and pause")+"  ›",color=Color.White,fontSize=12.sp)
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            gameSkin(7)
            if(moon)Text("☾     ✦     月牙剧场     ✦     ☽",color=Color(0xffffdd95),modifier=Modifier.fillMaxWidth().background(Color(0xff422052)).padding(10.dp))
            Sideline(7,when{state.phase==BrPhase.OVER->3;state.phase!=BrPhase.PLAYING->-1;state.aiHp==1->2;state.playerHp==1->1;else->0},
                "别急着动，想想还剩几发。","~喂喂，给小恶魔留点面子！","呼……这回连尾巴都紧张了。")
        when (state.phase) {
            BrPhase.SETUP -> {
                DifficultySelector(difficulty) { difficulty = it }
                Spacer(Modifier.height(8.dp))
                SetupContent(
                    config = state.config,
                    onConfigChange = ::updateConfig,
                    onStart = { state = state.copy(phase = BrPhase.DEALING) },
                    onShowRules = { showRules = true }
                )
            }
            BrPhase.DEALING -> DealingContent(state)
            BrPhase.PLAYING -> PlayingContent(
                state = state,
                onUseItem = { item -> if(canUseItem(state,PLAYER,item)) commit(brUseItem(state,PLAYER,item),item) },
                onShoot = { target -> if(state.currentTurn==PLAYER) commit(brShoot(state,PLAYER,target),target=target) }
            )
            BrPhase.OVER -> OverContent(
                state = state,
                onPlayAgain = { restartSame() },
                onAdjust = { backToSetup() }
            )
        }
    }

    }
    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }
}

// ────────────────────────────── 阶段界面 ──────────────────────────────

@Composable
private fun ColumnScope.SetupContent(
    config: BrConfig,
    onConfigChange: (BrConfig) -> Unit,
    onStart: () -> Unit,
    onShowRules: () -> Unit
) {
    val accent = LocalAccentColor.current

    Text(stringResource(R.string.game_br_setup_hint), color = TextSecondary, fontSize = 13.sp)

    Spacer(Modifier.height(10.dp))

    RangeStepper(
        label = stringResource(R.string.game_br_hp),
        min = config.hpMin, max = config.hpMax,
        hardMin = 1, hardMax = 16,
        onMinChange = { onConfigChange(config.copy(hpMin = it)) },
        onMaxChange = { onConfigChange(config.copy(hpMax = it)) }
    )
    RangeStepper(
        label = stringResource(R.string.game_br_bullets),
        min = config.bulletMin, max = config.bulletMax,
        hardMin = 2, hardMax = 16,
        onMinChange = { onConfigChange(config.copy(bulletMin = it)) },
        onMaxChange = { onConfigChange(config.copy(bulletMax = it)) }
    )
    RangeStepper(
        label = stringResource(R.string.game_br_live),
        min = config.liveMin, max = config.liveMax,
        hardMin = 1, hardMax = config.bulletMax,
        onMinChange = { onConfigChange(config.copy(liveMin = it)) },
        onMaxChange = { onConfigChange(config.copy(liveMax = it)) }
    )

    Spacer(Modifier.weight(1f))

    Button(
        onClick = onStart,
        colors = ButtonDefaults.buttonColors(containerColor = accent),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(stringResource(R.string.game_br_start), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
    TextButton(onClick = onShowRules, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.game_br_rules), color = TextSecondary, fontSize = 14.sp)
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.DealingContent(state: BrState) {
    Spacer(Modifier.height(20.dp))
    Text(stringResource(R.string.game_br_dealing), color = TextSecondary, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DealCard(
            suit = "♥",
            value = state.dealtHeart,
            label = stringResource(R.string.game_br_hp),
            modifier = Modifier.weight(1f)
        )
        DealCard(
            suit = "♣",
            value = state.dealtBullets,
            label = stringResource(R.string.game_br_bullets),
            modifier = Modifier.weight(1f)
        )
        DealCard(
            suit = "♦",
            value = state.dealtLive,
            label = stringResource(R.string.game_br_live),
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(24.dp))
    if (state.message != null) {
        Text(state.message.text(), color = TextPrimary, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun DealCard(suit: String, value: Int?, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurfaceVariant)
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(suit, color = Color(0xFFEF5350), fontSize = 30.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            value?.toString() ?: "?",
            color = if (value != null) TextPrimary else TextHint,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun ColumnScope.PlayingContent(
    state: BrState,
    onUseItem: (BrItem) -> Unit,
    onShoot: (Int) -> Unit
) {
    val accent = LocalAccentColor.current
    val canAct = state.winner == -1 && state.currentTurn == PLAYER && state.chamber.isNotEmpty()

    Spacer(Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TurnDot(active = state.currentTurn == PLAYER)
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.game_you), color = TextHint, fontSize = 12.sp)
            }
            Text("❤️ ${state.playerHp.coerceAtLeast(0)}", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            text = if (state.currentTurn == PLAYER) stringResource(R.string.game_your_turn) else stringResource(R.string.game_ai_turn),
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.game_ai), color = TextHint, fontSize = 12.sp)
                Spacer(Modifier.width(5.dp))
                TurnDot(active = state.currentTurn == AI)
            }
            Text("❤️ ${state.aiHp.coerceAtLeast(0)}", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }

    Spacer(Modifier.height(10.dp))

    val live = state.chamber.count { it }
    val blank = state.chamber.size - live
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("${stringResource(R.string.game_br_bullets)} ${state.chamber.size}", color = TextSecondary, fontSize = 13.sp)
        Text("${stringResource(R.string.game_br_live)} $live · ${stringResource(R.string.game_br_blank)} $blank", color = TextSecondary, fontSize = 13.sp)
    }

    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        state.chamber.forEach { _ ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF2A2A31))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("♠", color = Color(0xFFB0B0BC), fontSize = 13.sp)
            }
        }
    }

    if (state.shotgun) {
        Text(stringResource(R.string.game_br_boost), color = accent, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
    if (state.bombOwner >= 0) {
        val holder = if (state.bombOwner == PLAYER) stringResource(R.string.game_you) else stringResource(R.string.game_ai)
        Text(stringResource(R.string.game_br_holder, holder), color = ErrorRed, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
    Text(
        text = "${androidx.compose.ui.res.pluralStringResource(R.plurals.game_br_deck_left, state.itemDeck.size, state.itemDeck.size)} · ${stringResource(R.string.game_ai)} ${stringResource(R.string.game_br_items, state.aiItems.size)}",
        color = TextHint,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
    Crossfade(state.events.takeLast(2), animationSpec = tween(if (LowMotion) 0 else 180), label = "turn") { lines ->
        Column(Modifier.padding(vertical = 8.dp)) {
            lines.asReversed().forEachIndexed { index, msg ->
                Text(msg, Modifier.padding(vertical = 3.dp),
                    color = if (index == 0) TextPrimary else TextSecondary,
                    fontSize = if (index == 0) 14.sp else 12.sp)
            }
        }
    }
    Spacer(Modifier.weight(1f))

    Text(stringResource(R.string.game_br_tap_item), color = TextHint, fontSize = 12.sp)
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (state.playerItems.isEmpty()) {
            Text("—", color = TextHint, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            state.playerItems.forEach { item ->
                BrItemChip(item, enabled = canAct && canUseItem(state,PLAYER,item), onClick = { onUseItem(item) })
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { onShoot(AI) },
            enabled = canAct,
            colors = ButtonDefaults.buttonColors(containerColor = accent),
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(R.string.game_br_shoot_opponent), color = Color.White, fontSize = 14.sp)
        }
        Button(
            onClick = { onShoot(PLAYER) },
            enabled = canAct,
            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(R.string.game_br_shoot_self), color = TextPrimary, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ColumnScope.OverContent(state: BrState, onPlayAgain: () -> Unit, onAdjust: () -> Unit) {
    val accent = LocalAccentColor.current
    Spacer(Modifier.height(20.dp))
    Text(
        text = if (state.winner == PLAYER) stringResource(R.string.game_win) else stringResource(R.string.game_lose),
        color = if (state.winner == PLAYER) accent else ErrorRed,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    )
    Text(
        text = "❤️ ${state.playerHp.coerceAtLeast(0)}  ·  ❤️ ${state.aiHp.coerceAtLeast(0)}",
        color = TextSecondary,
        fontSize = 14.sp,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(top = 6.dp)
    )
    state.events.takeLast(2).forEach {
        Text(it, Modifier.padding(top = 8.dp), color = TextSecondary, fontSize = 13.sp)
    }
    Spacer(Modifier.weight(1f))
    Button(
        onClick = onPlayAgain,
        colors = ButtonDefaults.buttonColors(containerColor = accent),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(stringResource(R.string.game_br_play_again), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
    TextButton(onClick = onAdjust, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.game_br_adjust), color = TextSecondary, fontSize = 14.sp)
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun TurnDot(active: Boolean) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (active) LocalAccentColor.current else TextHint.copy(alpha = 0.35f))
    )
}

@Composable
private fun BrItemChip(item: BrItem, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) LocalAccentColor.current.copy(alpha = 0.16f) else DarkSurfaceVariant)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = stringResource(item.labelRes),
            color = if (enabled) LocalAccentColor.current else TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RangeStepper(
    label: String,
    min: Int,
    max: Int,
    hardMin: Int,
    hardMax: Int,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.width(48.dp))
        // 最小值：[hardMin, max]
        Stepper(min, hardMin, max, onMinChange)
        Text("~", color = TextHint, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 8.dp))
        // 最大值：[min, hardMax]
        Stepper(max, min, hardMax, onMaxChange)
    }
}

@Composable
private fun Stepper(value: Int, lo: Int, hi: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", value > lo) { onChange(value - 1) }
        Text(
            text = value.toString(),
            color = LocalAccentColor.current,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(34.dp)
        )
        StepButton("+", value < hi) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) DarkSurfaceVariant else DarkSurfaceVariant.copy(alpha = 0.4f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (enabled) TextPrimary else TextHint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.game_br_rules), color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(stringResource(R.string.game_br_guide), color = TextPrimary, fontSize = 13.sp, lineHeight = 20.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close), color = LocalAccentColor.current, fontSize = 14.sp)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}

// ────────────────────────────── 游戏逻辑 ──────────────────────────────

private fun initialBrState(config: BrConfig = BrConfig()): BrState =
    BrState(phase = BrPhase.SETUP, config = config)

private fun newItemDeck(): List<BrItem> {
    val deck = mutableListOf<BrItem>()
    fun add(item: BrItem, count: Int) = repeat(count) { deck.add(item) }
    add(BrItem.MAGNIFIER, 5)
    add(BrItem.CIGARETTE, 5)
    add(BrItem.BEER, 5)
    add(BrItem.SHOTGUN, 5)
    add(BrItem.HANDCUFFS, 4)
    add(BrItem.ADRENALINE, 4)
    add(BrItem.CONVERTER, 4)
    add(BrItem.PHONE, 2)
    add(BrItem.BOMB, 1)
    add(BrItem.MEDICINE, 2)
    return deck.shuffled()
}

private fun buildChamber(bullets: Int, live: Int): List<Boolean> =
    (List(live) { true } + List(bullets - live) { false }).shuffled()

private fun drawItems(s: BrState, who: Int, count: Int): BrState {
    if (count <= 0 || s.itemDeck.isEmpty()) return s
    val deck = s.itemDeck.toMutableList()
    val hand = (if (who == PLAYER) s.playerItems else s.aiItems).toMutableList()
    var remaining = count
    var guard = 0
    val maxGuard = deck.size + 4
    while (remaining > 0 && deck.isNotEmpty() && guard < maxGuard) {
        val card = deck.removeAt(0)
        if (hand.count { it == card } >= 2) {
            deck.add(card) // 该道具已达每人上限，放回牌堆底部
        } else {
            hand.add(card)
            remaining--
        }
        guard++
    }
    return if (who == PLAYER) s.copy(itemDeck = deck.toList(), playerItems = hand.toList())
    else s.copy(itemDeck = deck.toList(), aiItems = hand.toList())
}

private fun removeOne(items: List<BrItem>, item: BrItem): List<BrItem> =
    items.toMutableList().apply { remove(item) }.toList()

private fun brUseItem(st: BrState, who: Int, item: BrItem): BrState {
    if(!canUseItem(st,who,item)) return st
    val opp = 1 - who
    var s = if (who == PLAYER) st.copy(playerItems = removeOne(st.playerItems, item))
    else st.copy(aiItems = removeOne(st.aiItems, item))
    s = s.copy(message=null)
    s = when (item) {
        BrItem.MAGNIFIER -> {
            val first = s.chamber.firstOrNull()
            s.copy(message = when (first) { true -> BrMessage(R.string.game_br_next_live); false -> BrMessage(R.string.game_br_next_blank); null -> BrMessage(R.string.game_br_empty) })
        }
        BrItem.CIGARETTE -> brHeal(s, who, 1).copy(message = BrMessage(R.string.game_br_heal))
        BrItem.BEER -> if (s.chamber.isNotEmpty()) s.copy(chamber = s.chamber.drop(1), message = BrMessage(R.string.game_br_discard)) else s
        BrItem.SHOTGUN -> s.copy(shotgun = true, message = BrMessage(R.string.game_br_double))
        BrItem.HANDCUFFS -> s.copy(handcuffed = true, message = BrMessage(R.string.game_br_skip))
        BrItem.ADRENALINE -> {
            val oppHand = if (who == PLAYER) s.aiItems else s.playerItems
            if (oppHand.isEmpty()) s.copy(message = BrMessage(R.string.game_br_nothing))
            else {
                val own=if(who==PLAYER) s.playerItems else s.aiItems
                val stolen = oppHand.filter { candidate -> own.count { it==candidate } < 2 }.random()
                if (who == PLAYER) s.copy(aiItems = removeOne(s.aiItems, stolen), playerItems = s.playerItems + stolen, message = BrMessage(R.string.game_br_take))
                else s.copy(playerItems = removeOne(s.playerItems, stolen), aiItems = s.aiItems + stolen, message = BrMessage(R.string.game_br_taken))
            }
        }
        BrItem.CONVERTER -> {
            if (s.chamber.isNotEmpty()) s.copy(chamber = s.chamber.toMutableList().apply { this[0] = !this[0] }.toList(), message = BrMessage(R.string.game_br_switch))
            else s
        }
        BrItem.PHONE -> {
            val n = Random.nextInt(2, minOf(8,s.chamber.size)+1)
            if (n <= 0) s.copy(message = BrMessage(R.string.game_br_phone_empty))
            else s.copy(message = BrMessage(if (s.chamber[n - 1]) R.string.game_br_at_live else R.string.game_br_at_blank, n))
        }
        BrItem.BOMB -> s.copy(bombOwner = opp, message = BrMessage(R.string.game_br_pass))
        BrItem.MEDICINE -> {
            if (Random.nextFloat() < 0.5f) brHeal(s, who, 2).copy(message = BrMessage(R.string.game_br_medicine_good))
            else brDamage(s, who, 1).copy(message = BrMessage(R.string.game_br_medicine_bad))
        }
    }
    if(who==AI) s=s.copy(aiKnown=when(item) {
        BrItem.MAGNIFIER -> s.chamber.firstOrNull()
        BrItem.CONVERTER -> s.aiKnown?.not()
        BrItem.BEER -> null
        else -> s.aiKnown
    })
    return reloadIfNeeded(checkWinner(s))
}

private fun brShoot(st: BrState, who: Int, target: Int): BrState {
    var s = if (st.chamber.isEmpty()) reloadIfNeeded(st) else st
    if (s.chamber.isEmpty()) return s
    val wasShotgun = s.shotgun
    val live = s.chamber.first()
    val dmg = if (wasShotgun) 2 else 1
    s = s.copy(chamber = s.chamber.drop(1), shotgun = false)
    if (live) {
        s = brDamage(s, target, dmg)
        s = s.copy(message = BrMessage(R.string.game_br_damage, dmg))
    } else {
        s = s.copy(message = BrMessage(R.string.game_br_miss))
    }
    s = checkWinner(s)
    if (s.winner != -1) return s
    val passTurn = live || target != who
    s = if (passTurn) brNextTurn(s, who) else reloadIfNeeded(s.copy(currentTurn = who))
    return s
}

private fun brNextTurn(s: BrState, fromWho: Int): BrState {
    var st = s
    val to = 1 - fromWho
    if (st.bombOwner == to) {
        if (Random.nextFloat() < 0.25f) {
            st = brDamage(st, to, 2).copy(bombOwner = -1, message = BrMessage(R.string.game_br_explode))
        } else {
            st = st.copy(bombOwner = fromWho, message = BrMessage(R.string.game_br_transfer))
        }
        st = checkWinner(st)
        if (st.winner != -1) return st
    }
    if (st.handcuffed) {
        st = st.copy(handcuffed = false, currentTurn = fromWho, message = BrMessage(R.string.game_br_skipped))
    } else {
        st = st.copy(currentTurn = to)
    }
    return reloadIfNeeded(st)
}

private fun reloadIfNeeded(s: BrState): BrState {
    if (s.winner != -1 || s.chamber.isNotEmpty()) return s
    val bullets = Random.nextInt(s.config.bulletMin, s.config.bulletMax + 1)
    val live = minOf(Random.nextInt(s.config.liveMin, minOf(s.config.liveMax,bullets) + 1), bullets)
    var st = s.copy(chamber = buildChamber(bullets, live), round = s.round + 1)
    st = drawItems(st, PLAYER, Random.nextInt(1, 4))
    st = drawItems(st, AI, Random.nextInt(1, 4))
    return st.copy(message = BrMessage(R.string.game_br_reload))
}

private fun brDamage(s: BrState, who: Int, amount: Int): BrState =
    if (who == PLAYER) s.copy(playerHp = s.playerHp - amount) else s.copy(aiHp = s.aiHp - amount)

private fun brHeal(s: BrState, who: Int, amount: Int): BrState =
    if (who == PLAYER) s.copy(playerHp = (s.playerHp + amount).coerceAtMost(s.maxHp))
    else s.copy(aiHp = (s.aiHp + amount).coerceAtMost(s.maxHp))

private fun checkWinner(s: BrState): BrState = when {
    s.playerHp <= 0 -> s.copy(winner = AI, phase = BrPhase.OVER)
    s.aiHp <= 0 -> s.copy(winner = PLAYER, phase = BrPhase.OVER)
    else -> s
}

// ────────────────────────────── 人机 AI ──────────────────────────────

private fun canUseItem(state:BrState,who:Int,item:BrItem):Boolean {
    val own=if(who==PLAYER) state.playerItems else state.aiItems
    if(state.currentTurn!=who || state.phase!=BrPhase.PLAYING || item !in own) return false
    return when(item) {
        BrItem.HANDCUFFS -> !state.handcuffed
        BrItem.SHOTGUN -> !state.shotgun
        BrItem.CIGARETTE -> (if(who==PLAYER)state.playerHp else state.aiHp)<state.maxHp
        BrItem.PHONE -> state.chamber.size>=2
        BrItem.MAGNIFIER -> who!=AI || state.aiKnown==null
        BrItem.ADRENALINE -> (if(who==PLAYER)state.aiItems else state.playerItems).any { candidate ->
            candidate==item || own.count { it==candidate }<2
        }
        else -> true
    }
}

private fun aiItemOrder(s: BrState, difficulty: AiDifficulty): List<BrItem> {
    if (difficulty == AiDifficulty.CASUAL) return BrItem.entries.shuffled()
    val live = s.chamber.count { it }
    val blank = s.chamber.size - live
    val lowHp = s.aiHp < s.maxHp
    val order = mutableListOf<BrItem>()
    if (live > blank) { order += BrItem.CONVERTER; order += BrItem.BEER }
    if (live > 0) order += BrItem.SHOTGUN
    if (lowHp) { order += BrItem.MEDICINE; order += BrItem.CIGARETTE }
    order += BrItem.MAGNIFIER
    order += BrItem.PHONE
    order += BrItem.HANDCUFFS
    if (s.playerItems.isNotEmpty()) order += BrItem.ADRENALINE
    order += BrItem.BOMB
    order += BrItem.entries.filterNot { it in order }
    return order
}

private fun aiChooseTarget(s: BrState, difficulty: AiDifficulty): Int {
    s.aiKnown?.let { return if(it) PLAYER else AI }
    val size = s.chamber.size
    if (size == 0) return PLAYER
    val live = s.chamber.count { it }
    val pLive = live.toDouble() / size
    return when (difficulty) {
        AiDifficulty.CASUAL -> if (Random.nextFloat() < 0.8f) PLAYER else AI
        AiDifficulty.CHALLENGE -> if (pLive >= 0.5) PLAYER else AI
        AiDifficulty.DUEL -> {
            if (s.playerHp <= 1) PLAYER
            else if (s.aiHp <= 1 && pLive < 0.5) AI
            else if (pLive >= 0.5) PLAYER
            else AI
        }
    }
}
