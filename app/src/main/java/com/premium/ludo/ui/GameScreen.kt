package com.premium.ludo.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.premium.ludo.game.LudoBot
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import com.premium.ludo.game.PlayerColor
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val track = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
    0 to 7, 0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
    6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
    9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
    8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0, 7 to 0, 6 to 0,
)

private val homeLanes = mapOf(
    PlayerColor.RED to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
    PlayerColor.GREEN to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
    PlayerColor.YELLOW to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
    PlayerColor.BLUE to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
)

private val homeCells = mapOf(
    PlayerColor.RED to listOf(2 to 2, 4 to 2, 2 to 4, 4 to 4),
    PlayerColor.GREEN to listOf(10 to 2, 12 to 2, 10 to 4, 12 to 4),
    PlayerColor.YELLOW to listOf(10 to 10, 12 to 10, 10 to 12, 12 to 12),
    PlayerColor.BLUE to listOf(2 to 10, 4 to 10, 2 to 12, 4 to 12),
)

private val BoardRed = Color(0xFFE52521)
private val BoardGreen = Color(0xFF149447)
private val BoardYellow = Color(0xFFFCD116)
private val BoardBlue = Color(0xFF1C8ADB)

private fun playerBoardColor(player: PlayerColor): Color = when (player) {
    PlayerColor.RED -> BoardRed
    PlayerColor.GREEN -> BoardGreen
    PlayerColor.YELLOW -> BoardYellow
    PlayerColor.BLUE -> BoardBlue
}

@Composable
fun GameScreen(
    state: LudoGameState,
    onRoll: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onNewGame: () -> Unit,
) {
    val activePlayer = state.currentPlayer
    val legalMoves = LudoRules.legalMoves(state)
    val isFinished = state.winner != null
    val isBotTurn = state.currentPlayerIndex >= state.humanPlayerCount && !isFinished
    val scope = rememberCoroutineScope()

    val toneGen = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGen?.release() }
        }
    }

    val playDiceRattle: (Int) -> Unit = { rolled ->
        scope.launch {
            runCatching {
                repeat(4) {
                    toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
                    delay(65)
                }
                if (rolled == 6) {
                    toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 240)
                } else {
                    toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                }
            }
        }
    }

    val playTokenStep: () -> Unit = {
        runCatching {
            toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 130)
        }
    }

    LaunchedEffect(
        state.currentPlayerIndex,
        state.diceValue,
        state.consecutiveSixes,
        state.tokenPositions,
        isFinished,
    ) {
        if (isBotTurn) {
            delay(650)
            if (state.diceValue == null) {
                val rolled = Random.nextInt(1, 7)
                playDiceRattle(rolled)
                onRoll(rolled)
            } else if (legalMoves.isNotEmpty()) {
                delay(450)
                playTokenStep()
                onMove(LudoBot.chooseMove(state))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1D4E89), Color(0xFF0F3057), Color(0xFF1B4965))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 5f
            for (x in 0..5) {
                for (y in 0..10) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.04f),
                        topLeft = Offset(x * step, y * step),
                        size = Size(step * 0.85f, step * 0.85f),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        isFinished -> "${state.winner?.label} Wins!"
                        isBotTurn -> "${activePlayer.label} (AI)..."
                        state.diceValue == null -> "${activePlayer.label}: Tap Dice"
                        else -> "${activePlayer.label}: Move Token"
                    },
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )

                DicePod(
                    playerColor = BoardGreen,
                    diceValue = if (activePlayer == PlayerColor.GREEN || activePlayer == PlayerColor.YELLOW) state.diceValue else null,
                    isActive = !isFinished && (activePlayer == PlayerColor.GREEN || activePlayer == PlayerColor.YELLOW),
                    canRoll = !isFinished && !isBotTurn && state.diceValue == null && (activePlayer == PlayerColor.GREEN || activePlayer == PlayerColor.YELLOW),
                    podOnLeft = false,
                    onClick = {
                        val rolled = Random.nextInt(1, 7)
                        playDiceRattle(rolled)
                        onRoll(rolled)
                    }
                )
            }

            ClassicLudoBoard(
                state = state,
                onMove = { tokenIndex ->
                    playTokenStep()
                    onMove(tokenIndex)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .shadow(10.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DicePod(
                        playerColor = BoardBlue,
                        diceValue = if (activePlayer == PlayerColor.BLUE || activePlayer == PlayerColor.RED) state.diceValue else null,
                        isActive = !isFinished && (activePlayer == PlayerColor.BLUE || activePlayer == PlayerColor.RED),
                        canRoll = !isFinished && !isBotTurn && state.diceValue == null && (activePlayer == PlayerColor.BLUE || activePlayer == PlayerColor.RED),
                        podOnLeft = true,
                        onClick = {
                            val rolled = Random.nextInt(1, 7)
                            playDiceRattle(rolled)
                            onRoll(rolled)
                        }
                    )

                    if (!isFinished && !isBotTurn && state.diceValue == null) {
                        Spacer(Modifier.width(10.dp))
                        TurnArrow()
                    }
                }

                OutlinedButton(
                    onClick = {
                        playTokenStep()
                        onNewGame()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0A2540),
                        contentColor = Color(0xFFFFD166)
                    ),
                    shape = CircleShape,
                ) {
                    Text("New Game", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ClassicLudoBoard(
    state: LudoGameState,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val legalMoves = LudoRules.legalMoves(state)
    BoxWithConstraints(
        modifier = modifier.border(2.dp, Color(0xFF0D3B66))
    ) {
        val cellSize = maxWidth / 15f
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawClassicLudoBoard()
        }

        Text(
            text = state.players.firstOrNull { it == PlayerColor.BLUE }?.label ?: "Player 1",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = cellSize * 1.4f, y = -(cellSize * 0.15f))
        )
        Text(
            text = state.players.firstOrNull { it == PlayerColor.GREEN }?.label ?: "Player 2",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -(cellSize * 1.4f), y = cellSize * 0.15f)
                .rotate(180f)
        )

        state.players.forEachIndexed { playerIndex, player ->
            val positions = state.tokenPositions.getOrNull(playerIndex) ?: List(4) { -1 }
            val tokenColor = playerBoardColor(player)
            positions.forEachIndexed { tokenIndex, progress ->
                val coordinate = when {
                    progress < 0 -> homeCells.getValue(player)[tokenIndex]
                    progress < 51 -> track[(player.startOffset + progress) % track.size]
                    progress < LudoRules.FINISHED_POSITION -> homeLanes.getValue(player)[progress - 51]
                    else -> 7 to 7
                }
                val selectable = playerIndex == state.currentPlayerIndex && tokenIndex in legalMoves
                val stackShift = if (progress >= 0) (tokenIndex * 1.5f).dp else 0.dp
                val pinWidth = cellSize * 0.92f
                val pinHeight = cellSize * 1.25f

                Box(
                    modifier = Modifier
                        .zIndex(if (selectable) 3f else 1f)
                        .offset(
                            x = (cellSize * coordinate.first.toFloat()) + (cellSize - pinWidth) / 2f + stackShift,
                            y = (cellSize * coordinate.second.toFloat()) - (pinHeight - cellSize) * 0.65f + stackShift,
                        )
                        .size(width = pinWidth, height = pinHeight)
                        .clickable(
                            enabled = selectable,
                            role = Role.Button,
                            onClick = { onMove(tokenIndex) },
                        )
                        .semantics {
                            contentDescription = "${player.label} token ${tokenIndex + 1}" +
                                if (selectable) ", available to move" else ""
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPinToken(color = tokenColor, highlighted = selectable)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPinToken(color: Color, highlighted: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val headRadius = w * 0.42f
    val headCy = headRadius + h * 0.05f
    val tipY = h * 0.94f

    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(cx - headRadius * 0.65f, tipY - h * 0.08f),
        size = Size(headRadius * 1.3f, h * 0.12f)
    )

    if (highlighted) {
        drawCircle(
            color = Color(0xFFFFEA00),
            radius = headRadius * 1.22f,
            center = Offset(cx, headCy)
        )
    }

    val pinPath = Path().apply {
        moveTo(cx, tipY)
        cubicTo(
            cx - headRadius * 1.15f, headCy + headRadius * 0.85f,
            cx - headRadius * 1.05f, headCy - headRadius * 0.2f,
            cx, headCy - headRadius
        )
        cubicTo(
            cx + headRadius * 1.05f, headCy - headRadius * 0.2f,
            cx + headRadius * 1.15f, headCy + headRadius * 0.85f,
            cx, tipY
        )
        close()
    }
    drawPath(pinPath, Color(0xFFF8FAFC))
    drawPath(pinPath, Color(0xFF334155), style = Stroke(width = w * 0.05f))

    drawCircle(
        color = color,
        radius = headRadius * 0.64f,
        center = Offset(cx, headCy)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.25f),
        radius = headRadius * 0.64f,
        center = Offset(cx, headCy),
        style = Stroke(width = w * 0.04f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = headRadius * 0.18f,
        center = Offset(cx - headRadius * 0.22f, headCy - headRadius * 0.22f)
    )
}

private fun DrawScope.drawClassicLudoBoard() {
    val cell = size.width / 15f
    val cellSize = Size(cell, cell)

    drawRect(Color.White)

    drawRect(BoardRed, topLeft = Offset(0f, 0f), size = Size(cell * 6, cell * 6))
    drawRect(BoardGreen, topLeft = Offset(cell * 9, 0f), size = Size(cell * 6, cell * 6))
    drawRect(BoardBlue, topLeft = Offset(0f, cell * 9), size = Size(cell * 6, cell * 6))
    drawRect(BoardYellow, topLeft = Offset(cell * 9, cell * 9), size = Size(cell * 6, cell * 6))

    val yardInnerOffset = cell * 1.05f
    val yardInnerSize = Size(cell * 3.9f, cell * 3.9f)
    drawRect(Color.White, topLeft = Offset(yardInnerOffset, yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(cell * 9 + yardInnerOffset, yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(yardInnerOffset, cell * 9 + yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(cell * 9 + yardInnerOffset, cell * 9 + yardInnerOffset), size = yardInnerSize)

    homeCells.forEach { (playerColor, cells) ->
        val c = playerBoardColor(playerColor)
        cells.forEach { (x, y) ->
            val center = Offset((x + 0.5f) * cell, (y + 0.5f) * cell)
            drawCircle(c, cell * 0.42f, center)
            drawCircle(Color.Black.copy(alpha = 0.2f), cell * 0.42f, center, style = Stroke(width = cell * 0.04f))
        }
    }

    val startCellColors = mapOf(
        0 to BoardRed,
        13 to BoardGreen,
        26 to BoardYellow,
        39 to BoardBlue
    )
    track.forEachIndexed { index, (x, y) ->
        val fill = startCellColors[index] ?: Color.White
        drawRect(color = fill, topLeft = Offset(x * cell, y * cell), size = cellSize)
        drawRect(color = Color(0xFF94A3B8), topLeft = Offset(x * cell, y * cell), size = cellSize, style = Stroke(width = cell * 0.03f))
    }

    homeLanes.forEach { (playerColor, cells) ->
        val c = playerBoardColor(playerColor)
        cells.forEach { (x, y) ->
            drawRect(color = c, topLeft = Offset(x * cell, y * cell), size = cellSize)
            drawRect(color = Color(0xFF94A3B8), topLeft = Offset(x * cell, y * cell), size = cellSize, style = Stroke(width = cell * 0.03f))
        }
    }

    val starCells = listOf(8, 21, 34, 47).map { track[it] }
    starCells.forEach { (x, y) ->
        drawStar(
            center = Offset((x + 0.5f) * cell, (y + 0.5f) * cell),
            outerRadius = cell * 0.36f,
            innerRadius = cell * 0.16f,
            color = Color(0xFF64748B)
        )
    }

    drawEntryArrow(Offset(0.5f * cell, 7.5f * cell), cell * 0.28f, BoardRed, 0f)
    drawEntryArrow(Offset(7.5f * cell, 0.5f * cell), cell * 0.28f, BoardGreen, 90f)
    drawEntryArrow(Offset(14.5f * cell, 7.5f * cell), cell * 0.28f, BoardYellow, 180f)
    drawEntryArrow(Offset(7.5f * cell, 14.5f * cell), cell * 0.28f, BoardBlue, 270f)

    val cLeft = cell * 6
    val cTop = cell * 6
    val cMid = cell * 7.5f
    val cRight = cell * 9
    val cBottom = cell * 9

    drawPath(Path().apply { moveTo(cLeft, cTop); lineTo(cMid, cMid); lineTo(cLeft, cBottom); close() }, BoardRed)
    drawPath(Path().apply { moveTo(cLeft, cTop); lineTo(cRight, cTop); lineTo(cMid, cMid); close() }, BoardGreen)
    drawPath(Path().apply { moveTo(cRight, cTop); lineTo(cRight, cBottom); lineTo(cMid, cMid); close() }, BoardYellow)
    drawPath(Path().apply { moveTo(cLeft, cBottom); lineTo(cRight, cBottom); lineTo(cMid, cMid); close() }, BoardBlue)
}

private fun DrawScope.drawStar(center: Offset, outerRadius: Float, innerRadius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = Math.toRadians((i * 36 - 90).toDouble())
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = Stroke(width = outerRadius * 0.14f))
}

private fun DrawScope.drawEntryArrow(center: Offset, radius: Float, color: Color, angleDeg: Float) {
    val rad = Math.toRadians(angleDeg.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    fun rot(x: Float, y: Float): Offset = Offset(center.x + x * cosA - y * sinA, center.y + x * sinA + y * cosA)

    val path = Path().apply {
        moveTo(rot(-radius, -radius * 0.35f).x, rot(-radius, -radius * 0.35f).y)
        lineTo(rot(radius * 0.1f, -radius * 0.35f).x, rot(radius * 0.1f, -radius * 0.35f).y)
        lineTo(rot(radius * 0.1f, -radius * 0.85f).x, rot(radius * 0.1f, -radius * 0.85f).y)
        lineTo(rot(radius, 0f).x, rot(radius, 0f).y)
        lineTo(rot(radius * 0.1f, radius * 0.85f).x, rot(radius * 0.1f, radius * 0.85f).y)
        lineTo(rot(radius * 0.1f, radius * 0.35f).x, rot(radius * 0.1f, radius * 0.35f).y)
        lineTo(rot(-radius, radius * 0.35f).x, rot(-radius, radius * 0.35f).y)
        close()
    }
    drawPath(path, color)
}

@Composable
private fun DicePod(
    playerColor: Color,
    diceValue: Int?,
    isActive: Boolean,
    canRoll: Boolean,
    podOnLeft: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isActive) Color(0xFFFFD166) else Color(0xFF64748B)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E3A5F))
            .border(2.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = canRoll, onClick = onClick)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (podOnLeft) {
            MiniPinBadge(playerColor)
        }
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFE2E8F0))
                    )
                )
                .border(1.5.dp, Color(0xFF94A3B8), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDiceDots(diceValue)
            }
        }
        if (!podOnLeft) {
            MiniPinBadge(playerColor)
        }
    }
}

@Composable
private fun MiniPinBadge(color: Color) {
    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 52.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF2B5876)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            drawCircle(Color.White, radius = size.minDimension * 0.45f)
            drawCircle(color, radius = size.minDimension * 0.30f)
        }
    }
}

@Composable
private fun TurnArrow() {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val arrow = Path().apply {
            moveTo(0f, h * 0.5f)
            lineTo(w * 0.55f, h * 0.1f)
            lineTo(w * 0.55f, h * 0.32f)
            lineTo(w, h * 0.32f)
            lineTo(w, h * 0.68f)
            lineTo(w * 0.55f, h * 0.68f)
            lineTo(w * 0.55f, h * 0.9f)
            close()
        }
        drawPath(arrow, Color(0xFFFFB703))
        drawPath(arrow, Color(0xFF78350F), style = Stroke(width = 2.5f))
    }
}

private fun DrawScope.drawDiceDots(value: Int?) {
    val v = value ?: return
    val dotColor = if (v == 1 || v == 6) Color(0xFFDC2626) else Color(0xFF0F172A)
    val r = size.minDimension * 0.11f
    val left = size.width * 0.27f
    val midX = size.width * 0.50f
    val right = size.width * 0.73f
    val top = size.height * 0.27f
    val midY = size.height * 0.50f
    val bottom = size.height * 0.73f

    val dots = when (v) {
        1 -> listOf(Offset(midX, midY))
        2 -> listOf(Offset(left, top), Offset(right, bottom))
        3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
        4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
        5 -> listOf(Offset(left, top), Offset(right, top), Offset(midX, midY), Offset(left, bottom), Offset(right, bottom))
        6 -> listOf(Offset(left, top), Offset(right, top), Offset(left, midY), Offset(right, midY), Offset(left, bottom), Offset(right, bottom))
        else -> emptyList()
    }
    dots.forEach { pos ->
        drawCircle(color = dotColor, radius = r, center = pos)
    }
}
