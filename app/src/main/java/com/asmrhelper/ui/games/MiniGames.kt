package com.asmrhelper.ui.games
import com.asmrhelper.ui.theme.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.abs
import kotlin.random.Random

/** ASMR 界面下方小工具里的小游戏类型。 */
enum class MiniGame { GAME_2048, MINESWEEPER, BUCKSHOT, GOMOKU, PIGEON, TOWN, CHESS, XIANGQI, FARM, TOWER }

/** 人机难度（休闲=低 / 挑战=中 / 决斗=高）。 */
enum class AiDifficulty(val labelRes: Int) {
    CASUAL(R.string.game_difficulty_casual),
    CHALLENGE(R.string.game_difficulty_challenge),
    DUEL(R.string.game_difficulty_duel)
}

/** 全屏小游戏浮层（覆盖在 ASMR 播放页上，音频继续播放）。 */
@Composable
fun MiniGameOverlay(game: MiniGame, onClose: () -> Unit) {
    // 外层拦截所有指针事件，避免点击/滑动穿透到下方的播放页进度条与工具按钮。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        var current by androidx.compose.runtime.saveable.rememberSaveable(game) { mutableStateOf(game) }
        val close:()->Unit = { if(game==MiniGame.TOWN && current!=game) current=game else onClose() }
        androidx.activity.compose.BackHandler(onBack=close)
        val screens=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        androidx.compose.runtime.key(current) {
            when (current) {
                MiniGame.TOWN -> screens.SaveableStateProvider("town") {
                    PearlTown(close) { current=it }
                }
                MiniGame.CHESS, MiniGame.XIANGQI -> ChessScreen(current==MiniGame.XIANGQI,close)
                MiniGame.TOWER -> TowerScreen(close)
                MiniGame.FARM -> FarmScreen(close)
                MiniGame.GAME_2048 -> Game2048Screen(close)
                MiniGame.MINESWEEPER -> MinesweeperScreen(close)
                MiniGame.BUCKSHOT -> BuckshotRouletteScreen(close)
                MiniGame.PIGEON -> PigeonScreen(close)
                MiniGame.GOMOKU -> GomokuScreen(close)
            }
        }
    }
}

/** 人机难度切换条（休闲 / 挑战 / 决斗）。 */
@Composable
internal fun DifficultySelector(selected: AiDifficulty, onSelect: (AiDifficulty) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AiDifficulty.entries.forEach { d ->
            val isSelected = d == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) LocalAccentColor.current.copy(alpha = 0.18f) else DarkSurfaceVariant)
                    .clickable { onSelect(d) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(d.labelRes),
                    color = if (isSelected) LocalAccentColor.current else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

// ────────────────────────────── 2048 ──────────────────────────────

private enum class Direction { UP, DOWN, LEFT, RIGHT }

private fun newBoard2048(): List<List<Int>> {
    val board = MutableList(4) { MutableList(4) { 0 } }
    spawnTile(board)
    spawnTile(board)
    return board.map { it.toList() }
}

private fun spawnTile(board: MutableList<MutableList<Int>>) {
    val empty = mutableListOf<Pair<Int, Int>>()
    for (r in 0 until 4) for (c in 0 until 4) if (board[r][c] == 0) empty.add(r to c)
    if (empty.isEmpty()) return
    val (r, c) = empty[Random.nextInt(empty.size)]
    board[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4
}

private fun slideRow(row: List<Int>): Pair<List<Int>, Int> {
    val filtered = row.filter { it != 0 }.toMutableList()
    var score = 0
    var i = 0
    while (i < filtered.size - 1) {
        if (filtered[i] == filtered[i + 1]) {
            val merged = filtered[i] * 2
            filtered[i] = merged
            filtered.removeAt(i + 1)
            score += merged
        }
        i++
    }
    while (filtered.size < 4) filtered.add(0)
    return filtered.toList() to score
}

private fun transpose(g: List<List<Int>>): List<List<Int>> =
    (0 until 4).map { c -> (0 until 4).map { r -> g[r][c] } }

private fun reverseRows(g: List<List<Int>>): List<List<Int>> = g.map { it.reversed() }

private fun move2048(g: List<List<Int>>, dir: Direction): Pair<List<List<Int>>, Int> {
    var grid = g
    var score = 0
    fun process(rows: List<List<Int>>): List<List<Int>> = rows.map { row ->
        val (slid, gained) = slideRow(row)
        score += gained
        slid
    }
    when (dir) {
        Direction.LEFT -> grid = process(grid)
        Direction.RIGHT -> grid = reverseRows(process(reverseRows(grid)))
        Direction.UP -> grid = transpose(process(transpose(grid)))
        Direction.DOWN -> grid = transpose(reverseRows(process(reverseRows(transpose(grid)))))
    }
    return grid to score
}

private fun isGameOver2048(g: List<List<Int>>): Boolean {
    for (r in 0 until 4) for (c in 0 until 4) {
        if (g[r][c] == 0) return false
        if (c < 3 && g[r][c] == g[r][c + 1]) return false
        if (r < 3 && g[r][c] == g[r + 1][c]) return false
    }
    return true
}

@Composable
private fun Game2048Screen(onClose: () -> Unit) {
    var grid by remember { mutableStateOf(newBoard2048()) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    TownResult(5,gameOver,if(grid.any {row->row.any{it>=2048}})1 else -1,score)
    val accent = LocalAccentColor.current

    fun restart() {
        grid = newBoard2048()
        score = 0
        gameOver = false
    }

    fun handle(dir: Direction) {
        if (gameOver) return
        val (moved, gained) = move2048(grid, dir)
        if (moved != grid) {
            val next = moved.map { it.toMutableList() }.toMutableList()
            spawnTile(next)
            grid = next.map { it.toList() }
            score += gained
            gameOver = isGameOver2048(grid)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (Ios) Modifier.iosPage() else Modifier.background(DarkSurface))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        GameTopBar(stringResource(R.string.mini_game_2048), scoreLabel = stringResource(R.string.mini_game_score, score), onRestart = { restart() }, onClose = onClose)
        val crt=gameSkin(5)
        Text(stringResource(R.string.mini_game_2048_hint), color = TextHint, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(DarkSurfaceVariant)
                .pointerInput(Unit) {
                    var tx = 0f
                    var ty = 0f
                    detectDragGestures(
                        onDragStart = { tx = 0f; ty = 0f },
                        onDrag = { _, drag -> tx += drag.x; ty += drag.y },
                        onDragEnd = {
                            when {
                                abs(tx) > abs(ty) && tx > 60f -> handle(Direction.RIGHT)
                                abs(tx) > abs(ty) && tx < -60f -> handle(Direction.LEFT)
                                ty > 60f -> handle(Direction.DOWN)
                                ty < -60f -> handle(Direction.UP)
                            }
                        }
                    )
                }
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            grid.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { value ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if(crt) Color(0xff103631).copy(alpha=if(value==0).35f else 1f) else tileColor2048(value)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (value != 0) {
                                Text(
                                    text = value.toString(),
                                    color = if(crt) (if(value>=128)Color(0xffffcf64) else Color(0xff70ffb3)) else if (value <= 4) Color(0xFF776E65) else Color.White,
                                    fontSize = if (value >= 1024) 18.sp else 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        val tile=grid.maxOf{ it.max() }
        Sideline(5,when {score==0->-1;gameOver->3;tile>=2048->2;tile>=128->1;else->0},
            "这个角留好了，别手滑。","2048？等下，我拍张照。","~就差一个空位。唉。")
        if (gameOver) {
            Text(
                text = stringResource(R.string.mini_game_lost),
                color = ErrorRed,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

private fun tileColor2048(value: Int): Color = when (value) {
    0 -> Color(0xFF2A2A31)
    2 -> Color(0xFF3A3A42)
    4 -> Color(0xFF4A4A55)
    8 -> Color(0xFFF2B179)
    16 -> Color(0xFFF59563)
    32 -> Color(0xFFF67C5F)
    64 -> Color(0xFFF65E3B)
    128 -> Color(0xFFEDCF72)
    256 -> Color(0xFFEDCC61)
    512 -> Color(0xFFEDC850)
    1024 -> Color(0xFFEDC53F)
    else -> Color(0xFF3C3A32)
}

// ────────────────────────────── 扫雷 ──────────────────────────────

private data class Cell(
    val isMine: Boolean = false,
    val adjacent: Int = 0,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false
)

private const val ROWS = 9
private const val COLS = 9
private const val MINES = 10

private fun newBoard(count:Int, safe:Int=-1): List<List<Cell>> {
    val board = MutableList(ROWS) { r -> MutableList(COLS) { c -> Cell() } }
    val positions = (0 until ROWS * COLS).filter {it!=safe}.shuffled().take(count).toSet()
    for (idx in positions) {
        val r = idx / COLS
        val c = idx % COLS
        board[r][c] = board[r][c].copy(isMine = true)
    }
    for (r in 0 until ROWS) for (c in 0 until COLS) {
        if (!board[r][c].isMine) {
            var count = 0
            for (dr in -1..1) for (dc in -1..1) {
                val nr = r + dr
                val nc = c + dc
                if (dr == 0 && dc == 0) continue
                if (nr in 0 until ROWS && nc in 0 until COLS && board[nr][nc].isMine) count++
            }
            board[r][c] = board[r][c].copy(adjacent = count)
        }
    }
    return board.map { it.toList() }
}

private fun revealCell(grid: List<List<Cell>>, r: Int, c: Int): List<List<Cell>> {
    val cells = grid.map { row -> row.toMutableList() }.toMutableList()
    fun flood(rr: Int, cc: Int) {
        if (rr !in 0 until ROWS || cc !in 0 until COLS) return
        val cell = cells[rr][cc]
        if (cell.isRevealed || cell.isFlagged) return
        cells[rr][cc] = cell.copy(isRevealed = true)
        if (!cell.isMine && cell.adjacent == 0) {
            for (dr in -1..1) for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                flood(rr + dr, cc + dc)
            }
        }
    }
    flood(r, c)
    return cells.map { it.toList() }
}

private fun hasWon(grid: List<List<Cell>>): Boolean =
    grid.flatten().all { it.isRevealed || it.isMine }

@Composable
private fun MinesweeperScreen(onClose: () -> Unit) {
    val prefs=townPrefs()
    var mines by remember { mutableIntStateOf(prefs.getInt("mines",MINES).coerceIn(1,80)) }
    var choosing by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(newBoard(mines)) }
    var gameOver by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }
    var flagMode by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    fun restart() {
        grid = newBoard(mines)
        flagMode=false
        gameOver = false
        won = false
    }

    TownResult(3,gameOver || won,if(won)1 else -1,if(won)mines else 0)
    if(choosing){
        var choice by remember { mutableIntStateOf(mines) }
        com.asmrhelper.ui.components.AppAlertDialog(onDismissRequest={choosing=false},title={ Text("雷数 · $choice") },
            text={Column {
                Text("9 × 9 棋盘，首格安全。确认后重新开局。")
                if (Ios) com.asmrhelper.ui.components.AppSlider(choice.toFloat(),{choice=it.toInt()},valueRange=1f..80f,steps=78)
                else androidx.compose.material3.Slider(choice.toFloat(),{choice=it.toInt()},valueRange=1f..80f,steps=78)
            }},confirmButton={TextButton(onClick={
                mines=choice;prefs.edit().putInt("mines",mines).apply();restart();choosing=false
            }){ Text("重新开局") }},dismissButton={TextButton(onClick={choosing=false}){Text("取消")}})
    }
    fun tap(r: Int, c: Int) {
        if (gameOver || won) return
        val cell = grid[r][c]
        if (cell.isRevealed) return
        if (flagMode) {
            grid = grid.mapIndexed { rr, row ->
                row.mapIndexed { cc, ccCell ->
                    if (rr == r && cc == c && !ccCell.isRevealed) ccCell.copy(isFlagged = !ccCell.isFlagged) else ccCell
                }
            }
            return
        }
        if (cell.isFlagged) return
        if (grid.all { row -> row.none { it.isRevealed } } && cell.isMine) {
            val original=grid
            grid=newBoard(mines,r*COLS+c).mapIndexed { y,row -> row.mapIndexed { x,v -> v.copy(isFlagged=original[y][x].isFlagged) } }
        }
        if (grid[r][c].isMine) {
            // 踩雷：翻开所有雷，结束
            grid = grid.map { row -> row.map { it.copy(isRevealed = it.isMine || it.isRevealed) } }
            gameOver = true
            return
        }
        grid = revealCell(grid, r, c)
        won = hasWon(grid)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (Ios) Modifier.iosPage() else Modifier.background(DarkSurface))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        val field=gameSkin(3)
        GameTopBar(
            stringResource(R.string.mini_game_minesweeper),
            scoreLabel = "",
            onRestart = { restart() },
            onClose = onClose
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (flagMode) stringResource(R.string.mini_game_flag_mode) else stringResource(R.string.mini_game_reveal_mode),
                color = accent,
                fontSize = 13.sp
            )
            TextButton(onClick={choosing=true}){Text("雷数 $mines")}
            TextButton(onClick = { flagMode = !flagMode }) {
                Text(
                    text = if (flagMode) stringResource(R.string.mini_game_reveal_mode) else stringResource(R.string.mini_game_flag_mode),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(DarkSurfaceVariant)
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            grid.forEachIndexed { r, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    row.forEachIndexed { c, cell ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        field -> if(cell.isRevealed)Color(0xff364735) else Color(0xff776444)
                                        cell.isRevealed -> Color(0xFF3A3A42)
                                        else -> Color(0xFF2A2A31)
                                    }
                                )
                                .clickable { tap(r, c) },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                cell.isFlagged -> Text("🚩", fontSize = 12.sp)
                                cell.isRevealed && cell.isMine -> Text("💣", fontSize = 12.sp)
                                cell.isRevealed && cell.adjacent > 0 -> Text(
                                    cell.adjacent.toString(),
                                    color = numberColor(cell.adjacent),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Sideline(3,when{won->2;gameOver->3;grid.any{row->row.any{it.isFlagged}}->1;grid.none{row->row.any{it.isRevealed}}->-1;else->0},
            "旗子插稳点，码头风大！","全员安全。回港！","~吓我一跳。耳朵还嗡嗡的。")
        when {
            won -> Text(stringResource(R.string.mini_game_won), color = accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
            gameOver -> Text(stringResource(R.string.mini_game_lost), color = ErrorRed, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

private fun numberColor(n: Int): Color = when (n) {
    1 -> Color(0xFF4FC3F7)
    2 -> Color(0xFF81C784)
    3 -> Color(0xFFF06292)
    4 -> Color(0xFF9575CD)
    else -> Color(0xFFFFB74D)
}

// ────────────────────────────── 公共顶栏 ──────────────────────────────

@Composable
internal fun GameTopBar(
    title: String,
    scoreLabel: String,
    onRestart: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
            .then(if (Ios) Modifier.iosGlass(24.dp).padding(horizontal=10.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (scoreLabel.isNotEmpty()) {
            Text(scoreLabel, color = TextSecondary, fontSize = 14.sp)
            Spacer(Modifier.size(8.dp))
        }
        TextButton(onClick = onRestart) {
            Text(stringResource(R.string.mini_game_restart), color = LocalAccentColor.current, fontSize = 13.sp)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.common_close), tint = TextSecondary)
        }
    }
}
