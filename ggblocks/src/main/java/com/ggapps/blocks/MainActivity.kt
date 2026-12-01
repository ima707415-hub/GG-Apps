package com.ggapps.blocks

import android.os.Bundle
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

private val Bg = Color(0xFF10152B)
private val Panel = Color(0xFF1C2442)
private val Ink = Color(0xFFF7F8FF)
private val Palette = listOf(
    Color(0xFFFF5C7A), Color(0xFFFFB84D), Color(0xFFFFE45E),
    Color(0xFF55D98A), Color(0xFF42C9F5), Color(0xFF8875FF),
    Color(0xFFFF79D1)
)

private val Shapes = listOf(
    listOf(0 to 0),
    listOf(0 to 0, 0 to 1),
    listOf(0 to 0, 1 to 0),
    listOf(0 to 0, 0 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0),
    listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),
    listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2, 2 to 2)
)

private data class Piece(val cells: List<Pair<Int, Int>>, val color: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GGBlocksGame() }
    }
}

@Composable
private fun GGBlocksGame() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val toneGenerator = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }
    DisposableEffect(toneGenerator) {
        onDispose { toneGenerator.release() }
    }
    fun playTone(tone: Int, duration: Int = 110) {
        toneGenerator.startTone(tone, duration)
    }
    var board by remember { mutableStateOf(List(64) { -1 }) }
    var pieces by remember { mutableStateOf(newPieces()) }
    var selected by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(context.getSharedPreferences("gg_blocks", 0).getInt("best", 0)) }
    var level by remember { mutableIntStateOf(1) }
    var lines by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("Выбери фигуру, затем клетку на поле") }
    var gameOver by remember { mutableStateOf(false) }
    var boardOrigin by remember { mutableStateOf(Offset.Zero) }
    var boardWidth by remember { mutableFloatStateOf(0f) }
    var boardHeight by remember { mutableFloatStateOf(0f) }
    val trayCenters = remember { mutableStateMapOf<Int, Offset>() }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }

    fun restart() {
        board = List(64) { -1 }
        pieces = newPieces()
        selected = -1
        score = 0
        level = 1
        lines = 0
        message = "Выбери фигуру, затем клетку на поле"
        gameOver = false
    }

    fun canPlace(cells: List<Pair<Int, Int>>, row: Int, col: Int, current: List<Int>): Boolean =
        cells.all { (dy, dx) ->
            val y = row + dy
            val x = col + dx
            y in 0..7 && x in 0..7 && current[y * 8 + x] == -1
        }

    fun hasAnyMove(current: List<Int>, available: List<Piece?>): Boolean =
        available.filterNotNull().any { piece ->
            (0..7).any { r -> (0..7).any { c -> canPlace(piece.cells, r, c, current) } }
        }

    fun placeAt(row: Int, col: Int) {
        if (gameOver || selected !in pieces.indices) return
        val piece = pieces[selected] ?: return
        if (!canPlace(piece.cells, row, col, board)) {
            message = "Сюда фигура не помещается. Попробуй другое место."
            return
        }

        val updated = board.toMutableList()
        piece.cells.forEach { (dy, dx) -> updated[(row + dy) * 8 + col + dx] = piece.color }

        val fullRows = (0..7).filter { r -> (0..7).all { c -> updated[r * 8 + c] >= 0 } }
        val fullCols = (0..7).filter { c -> (0..7).all { r -> updated[r * 8 + c] >= 0 } }
        fullRows.forEach { r -> (0..7).forEach { c -> updated[r * 8 + c] = -1 } }
        fullCols.forEach { c -> (0..7).forEach { r -> updated[r * 8 + c] = -1 } }

        val cleared = fullRows.size + fullCols.size
        playTone(if (cleared > 0) ToneGenerator.TONE_PROP_PROMPT else ToneGenerator.TONE_PROP_ACK, if (cleared > 0) 180 else 95)
        val gained = piece.cells.size * 10 + cleared * 100
        board = updated
        score += gained
        if (score > best) {
            best = score
            context.getSharedPreferences("gg_blocks", 0).edit().putInt("best", best).apply()
        }
        lines += cleared
        if (lines >= level * 3) {
            level += 1
            message = "Уровень повышен! Теперь уровень $level"
        } else {
            message = if (cleared > 0) "Отлично! Очищено линий: $cleared" else "Хороший ход! +$gained очков"
        }

        val next = pieces.toMutableList()
        next[selected] = null
        if (next.all { it == null }) {
            pieces = newPieces()
        } else {
            pieces = next
        }
        selected = -1
        if (!hasAnyMove(board, pieces)) {
            gameOver = true
            message = "Ходов больше нет. Попробуй ещё раз!"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Color(0xFF69E6FF),
        onPrimary = Bg, onBackground = Ink, onSurface = Ink
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GG BLOCKS", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("Собирай линии. Бей рекорды!", color = Color(0xFFB8C3E8), fontSize = 12.sp)
                }
                TextButton(onClick = { restart() }) { Text("Заново", color = Color(0xFF69E6FF)) }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("ОЧКИ", score.toString(), Modifier.weight(1f))
                StatCard("РЕКОРД", best.toString(), Modifier.weight(1f))
                StatCard("УРОВЕНЬ", level.toString(), Modifier.weight(1f))
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Задание уровня", color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("$lines / ${level * 3} линий", color = Color(0xFF69E6FF), fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { (lines % (level * 3)).toFloat() / (level * 3).toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                color = Color(0xFF69E6FF),
                trackColor = Panel
            )

            Text(message, color = Color(0xFFB8C3E8), fontSize = 12.sp, minLines = 2)

            Column(
                Modifier.fillMaxWidth().aspectRatio(1f)
                    .onGloballyPositioned {
                        boardOrigin = it.positionInRoot()
                        boardWidth = it.size.width.toFloat()
                        boardHeight = it.size.height.toFloat()
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Panel).padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(8) { r ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(8) { c ->
                            val value = board[r * 8 + c]
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (value >= 0) Palette[value] else Color(0xFF303A5B))
                                    .clickable { placeAt(r, c) }
                            )
                        }
                    }
                }
            }

            Text("ТВОИ ФИГУРЫ", color = Color(0xFFB8C3E8), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                pieces.forEachIndexed { index, piece ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(3.dp)
                            .onGloballyPositioned {
                                trayCenters[index] = it.positionInRoot() +
                                    Offset(it.size.width / 2f, it.size.height / 2f)
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected == index) Color(0xFF344A78) else Panel)
                            .pointerInput(index, piece, boardOrigin, boardWidth, boardHeight) {
                                detectDragGestures(
                                    onDragStart = {
                                        if (piece != null && !gameOver) {
                                            selected = index
                                            playTone(ToneGenerator.TONE_PROP_BEEP, 80)
                                            dragDelta = Offset.Zero
                                            message = "Перетащи фигуру на поле"
                                        }
                                    },
                                    onDragEnd = {
                                        val center = trayCenters[index]
                                        if (piece != null && selected == index && center != null &&
                                            boardWidth > 0f && boardHeight > 0f
                                        ) {
                                            val drop = center + dragDelta
                                            val localX = drop.x - boardOrigin.x
                                            val localY = drop.y - boardOrigin.y
                                            if (localX >= 0f && localY >= 0f &&
                                                localX < boardWidth && localY < boardHeight
                                            ) {
                                                val col = (localX / (boardWidth / 8f)).toInt()
                                                val row = (localY / (boardHeight / 8f)).toInt()
                                                placeAt(row, col)
                                            } else {
                                                message = "Отпусти фигуру над игровым полем"
                                                selected = -1
                                            }
                                        }
                                        dragDelta = Offset.Zero
                                    },
                                    onDragCancel = { dragDelta = Offset.Zero; selected = -1 }
                                ) { change, amount ->
                                    change.consume()
                                    if (piece != null && !gameOver) dragDelta += amount
                                }
                            }
                            .clickable {
                                if (piece != null && !gameOver) {
                                    if (selected != index) playTone(ToneGenerator.TONE_PROP_BEEP, 80)
                                    selected = index
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (piece != null) {
                            PiecePreview(
                                piece,
                                Modifier.graphicsLayer {
                                    translationX = if (selected == index) dragDelta.x else 0f
                                    translationY = if (selected == index) dragDelta.y else 0f
                                    val scale = if (selected == index) 1.08f else 1f
                                    scaleX = scale
                                    scaleY = scale
                                }
                            )
                        }
                        else Text("✓", color = Color(0xFF69E6FF), fontSize = 24.sp)
                    }
                }
            }
            Text("Перетащи фигуру из нижнего ряда на игровое поле.", color = Color(0xFF8491B8), fontSize = 10.sp)
            if (gameOver) {
                Button(onClick = { restart() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Играть снова")
                }
            }
        }
    }
}

private fun newPieces(): List<Piece?> = List(3) {
    Piece(Shapes[Random.nextInt(Shapes.size)], Random.nextInt(Palette.size))
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Panel).padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Color(0xFF8491B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun PiecePreview(piece: Piece, modifier: Modifier = Modifier) {
    val maxRow = piece.cells.maxOf { it.first }
    val maxCol = piece.cells.maxOf { it.second }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(maxRow + 1) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(maxCol + 1) { c ->
                    Box(
                        Modifier.size(15.dp).clip(RoundedCornerShape(3.dp))
                            .background(if ((r to c) in piece.cells) Palette[piece.color] else Color.Transparent)
                    )
                }
            }
        }
    }
}
