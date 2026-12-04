package com.premium.ludo.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.rotate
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Real Synthesized Ludo Sound Engine (No external MP3 files required)
private object LudoSoundEngine {
    private const val SAMPLE_RATE = 22050

    private fun playSamples(samples: ShortArray) {
        runCatching {
            val bufferSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
        }
    }

    fun playDiceRoll(rolled: Int) {
        val durationSec = 0.34
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        val rng = Random(System.nanoTime())
        val hits = listOf(0.02, 0.09, 0.17, 0.25)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var signal = 0.0
            for (h in hits) {
                val dt = t - h
                if (dt >= 0.0 && dt < 0.045) {
                    val env = exp(-dt * 95.0)
                    val knock = sin(2.0 * PI * 320.0 * dt) * 0.6 + (rng.nextDouble() * 2.0 - 1.0) * 0.4
                    signal += knock * env
                }
            }
            // Landing chime
            if (t >= 0.25) {
                val dt = t - 0.25
                val freq = if (rolled == 6) 880.0 else 523.25
                val env = exp(-dt * 24.0)
                signal += sin(2.0 * PI * freq * dt) * env * 0.65
            }
            buf[i] = (signal.coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playTokenMove() {
        val durationSec = 0.11
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 360.0 + (t / durationSec) * 420.0
            val env = exp(-t * 36.0)
            val signal = sin(2.0 * PI * freq * t) * env
            buf[i] = (signal.coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playCapture() {
        val durationSec = 0.28
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 680.0 - (t / durationSec) * 510.0
            val env = exp(-t * 10.0)
            val signal = sin(2.0 * PI * freq * t) * env
            buf[i] = (signal.coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playSixFanfare() {
        val durationSec = 0.36
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        val notes = listOf(523.25, 659.25, 783.99, 1046.5)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / durationSec) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - idx * (durationSec / notes.size)
            val env = exp(-localT * 18.0)
            val signal = sin(2.0 * PI * notes[idx] * t) * env
            buf[i] = (signal.coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
        }
        playSamples(buf)
    }
}

// Exact clockwise (col, row) coordinates on the 15x15 Ludo board:
// Index 0 = (1,6) Red start | Index 13 = (8,1) Green start | Index 26 = (13,8) Yellow start | Index 39 = (6,13) Blue start
private val track = listOf(
    1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
    6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
    7 to 0, 8 to 0,
    8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
    9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
    14 to 7, 14 to 8,
    13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
    8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
    7 to 14, 6 to 14,
    6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
    5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
    0 to 7, 0 to 6,
)

private val homeLanes = mapOf(
    PlayerColor.RED to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
    PlayerColor.GREEN to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
    PlayerColor.YELLOW to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
    PlayerColor.BLUE to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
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

    val triggerDiceSound: (Int) -> Unit = { rolled ->
        scope.launch(Dispatchers.Default) {
            LudoSoundEngine.playDiceRoll(rolled)
            if (rolled == 6) {
                delay(240)
                LudoSoundEngine.playSixFanfare()
            }
        }
    }

    val triggerMoveSound: (Int) -> Unit = { tokenIndex ->
        val beforeHomeCount = state.tokenPositions.flatten().count { it < 0 }
        scope.launch(Dispatchers.Default) {
            LudoSoundEngine.playTokenMove()
        }
        onMove(tokenIndex)
        // Check if an opponent token was sent back home
        val afterState = LudoRules.moveToken(state, tokenIndex)
        val afterHomeCount = afterState.tokenPositions.flatten().count { it < 0 }
        if (afterHomeCount > beforeHomeCount) {
            scope.launch(Dispatchers.Default) {
                delay(120)
                LudoSoundEngine.playCapture()
            }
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
                triggerDiceSound(rolled)
                onRoll(rolled)
            } else if (legalMoves.isNotEmpty()) {
                delay(450)
                triggerMoveSound(LudoBot.chooseMove(state))
            }
        }
    }

    val rollAction = {
        val rolled = Random.nextInt(1, 7)
        triggerDiceSound(rolled)
        onRoll(rolled)
    }

    val topRightPlayer = when {
        state.players.contains(PlayerColor.GREEN) -> PlayerColor.GREEN
        state.players.contains(PlayerColor.YELLOW) -> PlayerColor.YELLOW
        else -> PlayerColor.GREEN
    }
    val bottomLeftPlayer = when {
        state.players.contains(PlayerColor.BLUE) -> PlayerColor.BLUE
        state.players.contains(PlayerColor.RED) -> PlayerColor.RED
        else -> PlayerColor.BLUE
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF19589C), Color(0xFF0F3D73), Color(0xFF1A5D9E))
                )
            )
    ) {
        // Ludo King Diagonal Board & Dice Dots Wallpaper
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLudoKingWallpaper()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Status Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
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
                    color = Color(0xFFFFD166),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.Default) { LudoSoundEngine.playTokenMove() }
                        onNewGame()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF0A2540),
                        contentColor = Color(0xFFFFD166)
                    ),
                    shape = CircleShape,
                ) {
                    Text("Lobby", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Center Stack: Top Dice Pod + Board + Bottom Dice Pod (Snug like Ludo King)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.players.size > 2 && state.players.contains(PlayerColor.RED)) {
                        DicePod(
                            playerColor = BoardRed,
                            diceValue = if (activePlayer == PlayerColor.RED) state.diceValue else null,
                            isActive = !isFinished && activePlayer == PlayerColor.RED,
                            canRoll = !isFinished && !isBotTurn && state.diceValue == null && activePlayer == PlayerColor.RED,
                            podOnLeft = true,
                            onClick = rollAction
                        )
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isFinished && !isBotTurn && state.diceValue == null && activePlayer == topRightPlayer) {
                            TurnArrow(pointLeft = false)
                            Spacer(Modifier.width(8.dp))
                        }
                        DicePod(
                            playerColor = playerBoardColor(topRightPlayer),
                            diceValue = if (activePlayer == topRightPlayer) state.diceValue else null,
                            isActive = !isFinished && activePlayer == topRightPlayer,
                            canRoll = !isFinished && !isBotTurn && state.diceValue == null && activePlayer == topRightPlayer,
                            podOnLeft = false,
                            onClick = rollAction
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                ClassicLudoBoard(
                    state = state,
                    onMove = { tokenIndex -> triggerMoveSound(tokenIndex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .shadow(12.dp),
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DicePod(
                            playerColor = playerBoardColor(bottomLeftPlayer),
                            diceValue = if (activePlayer == bottomLeftPlayer) state.diceValue else null,
                            isActive = !isFinished && activePlayer == bottomLeftPlayer,
                            canRoll = !isFinished && !isBotTurn && state.diceValue == null && activePlayer == bottomLeftPlayer,
                            podOnLeft = true,
                            onClick = rollAction
                        )
                        if (!isFinished && !isBotTurn && state.diceValue == null && activePlayer == bottomLeftPlayer) {
                            Spacer(Modifier.width(8.dp))
                            TurnArrow(pointLeft = true)
                        }
                    }

                    if (state.players.size > 2 && state.players.contains(PlayerColor.YELLOW)) {
                        DicePod(
                            playerColor = BoardYellow,
                            diceValue = if (activePlayer == PlayerColor.YELLOW) state.diceValue else null,
                            isActive = !isFinished && activePlayer == PlayerColor.YELLOW,
                            canRoll = !isFinished && !isBotTurn && state.diceValue == null && activePlayer == PlayerColor.YELLOW,
                            podOnLeft = false,
                            onClick = rollAction
                        )
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun DrawScope.drawLudoKingWallpaper() {
    val tile = size.width / 2.6f
    rotate(degrees = -28f, pivot = center) {
        val cols = 6
        val rows = 10
        val startX = -tile * 1.5f
        val startY = -tile * 2.0f
        for (c in 0..cols) {
            for (r in 0..rows) {
                val x = startX + c * tile
                val y = startY + r * tile
                val tint = if ((c + r) % 2 == 0) Color(0xFF2B7BBB) else Color(0xFF1A5B96)
                drawRect(
                    color = tint.copy(alpha = 0.28f),
                    topLeft = Offset(x, y),
                    size = Size(tile * 0.94f, tile * 0.94f)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(x, y),
                    size = Size(tile * 0.94f, tile * 0.94f),
                    style = Stroke(width = 3f)
                )
                // Decorative 4-dot mini dice pattern inside wallpaper tiles
                val dotR = tile * 0.055f
                val pad = tile * 0.25f
                val far = tile * 0.69f
                val dotColor = Color(0xFF0C2D57).copy(alpha = 0.28f)
                drawCircle(dotColor, dotR, Offset(x + pad, y + pad))
                drawCircle(dotColor, dotR, Offset(x + far, y + pad))
                drawCircle(dotColor, dotR, Offset(x + pad, y + far))
                drawCircle(dotColor, dotR, Offset(x + far, y + far))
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

        if (state.players.contains(PlayerColor.BLUE)) {
            Text(
                text = "Player 1",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = cellSize * 1.4f, y = -(cellSize * 0.15f))
            )
        }
        if (state.players.contains(PlayerColor.GREEN)) {
            Text(
                text = "Player 2",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -(cellSize * 1.4f), y = cellSize * 0.15f)
                    .rotate(180f)
            )
        }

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
                val stackShift = if (progress >= 0) (tokenIndex * 1.8f).dp else 0.dp
                // Larger, fuller Ludo King-sized 3D pins
                val pinWidth = cellSize * 1.18f
                val pinHeight = cellSize * 1.56f

                Box(
                    modifier = Modifier
                        .zIndex(if (selectable) 3f else 1f)
                        .offset(
                            x = (cellSize * coordinate.first.toFloat()) + (cellSize - pinWidth) / 2f + stackShift,
                            y = (cellSize * coordinate.second.toFloat()) - (pinHeight - cellSize) * 0.72f + stackShift,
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
    val headRadius = w * 0.44f
    val headCy = headRadius + h * 0.04f
    val tipY = h * 0.94f

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.38f),
        topLeft = Offset(cx - headRadius * 0.72f, tipY - h * 0.09f),
        size = Size(headRadius * 1.44f, h * 0.14f)
    )

    // Active turn glow ring
    if (highlighted) {
        drawCircle(
            color = Color(0xFFFFEA00),
            radius = headRadius * 1.24f,
            center = Offset(cx, headCy)
        )
    }

    // White glossy teardrop pin body
    val pinPath = Path().apply {
        moveTo(cx, tipY)
        cubicTo(
            cx - headRadius * 1.20f, headCy + headRadius * 0.85f,
            cx - headRadius * 1.08f, headCy - headRadius * 0.22f,
            cx, headCy - headRadius
        )
        cubicTo(
            cx + headRadius * 1.08f, headCy - headRadius * 0.22f,
            cx + headRadius * 1.20f, headCy + headRadius * 0.85f,
            cx, tipY
        )
        close()
    }
    drawPath(pinPath, Color(0xFFF8FAFC))
    drawPath(pinPath, Color(0xFF1E293B), style = Stroke(width = w * 0.055f))

    // Colored center gem
    drawCircle(
        color = color,
        radius = headRadius * 0.66f,
        center = Offset(cx, headCy)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = headRadius * 0.66f,
        center = Offset(cx, headCy),
        style = Stroke(width = w * 0.045f)
    )
    // Specular shine highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.62f),
        radius = headRadius * 0.20f,
        center = Offset(cx - headRadius * 0.24f, headCy - headRadius * 0.24f)
    )
}

private fun DrawScope.drawClassicLudoBoard() {
    val cell = size.width / 15f
    val cellSize = Size(cell, cell)

    drawRect(Color.White)

    // 4 Corner Yards
    drawRect(BoardRed, topLeft = Offset(0f, 0f), size = Size(cell * 6, cell * 6))
    drawRect(BoardGreen, topLeft = Offset(cell * 9, 0f), size = Size(cell * 6, cell * 6))
    drawRect(BoardBlue, topLeft = Offset(0f, cell * 9), size = Size(cell * 6, cell * 6))
    drawRect(BoardYellow, topLeft = Offset(cell * 9, cell * 9), size = Size(cell * 6, cell * 6))

    // White Inner Boxes
    val yardInnerOffset = cell * 1.05f
    val yardInnerSize = Size(cell * 3.9f, cell * 3.9f)
    drawRect(Color.White, topLeft = Offset(yardInnerOffset, yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(cell * 9 + yardInnerOffset, yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(yardInnerOffset, cell * 9 + yardInnerOffset), size = yardInnerSize)
    drawRect(Color.White, topLeft = Offset(cell * 9 + yardInnerOffset, cell * 9 + yardInnerOffset), size = yardInnerSize)

    // Home Circles
    homeCells.forEach { (playerColor, cells) ->
        val c = playerBoardColor(playerColor)
        cells.forEach { (x, y) ->
            val center = Offset((x + 0.5f) * cell, (y + 0.5f) * cell)
            drawCircle(c, cell * 0.44f, center)
            drawCircle(Color.Black.copy(alpha = 0.22f), cell * 0.44f, center, style = Stroke(width = cell * 0.04f))
        }
    }

    // Track Cells + Colored Start Squares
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

    // Home Lanes (Matching each corner's color)
    homeLanes.forEach { (playerColor, cells) ->
        val c = playerBoardColor(playerColor)
        cells.forEach { (x, y) ->
            drawRect(color = c, topLeft = Offset(x * cell, y * cell), size = cellSize)
            drawRect(color = Color(0xFF94A3B8), topLeft = Offset(x * cell, y * cell), size = cellSize, style = Stroke(width = cell * 0.03f))
        }
    }

    // 4 Safe Star Squares
    val starCells = listOf(8, 21, 34, 47).map { track[it] }
    starCells.forEach { (x, y) ->
        drawStar(
            center = Offset((x + 0.5f) * cell, (y + 0.5f) * cell),
            outerRadius = cell * 0.36f,
            innerRadius = cell * 0.16f,
            color = Color(0xFF64748B)
        )
    }

    // 4 Home Entry Arrows
    drawEntryArrow(Offset(0.5f * cell, 7.5f * cell), cell * 0.28f, BoardRed, 0f)
    drawEntryArrow(Offset(7.5f * cell, 0.5f * cell), cell * 0.28f, BoardGreen, 90f)
    drawEntryArrow(Offset(14.5f * cell, 7.5f * cell), cell * 0.28f, BoardYellow, 180f)
    drawEntryArrow(Offset(7.5f * cell, 14.5f * cell), cell * 0.28f, BoardBlue, 270f)

    // Center 4-Triangle Crown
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
    val borderColor = if (isActive) Color(0xFFFFD166) else Color(0xFF94A3B8)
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
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFF1F2), Color(0xFFFECDD3))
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
            .size(width = 36.dp, height = 54.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            drawPinToken(color = color, highlighted = false)
        }
    }
}

@Composable
private fun TurnArrow(pointLeft: Boolean) {
    Canvas(
        modifier = Modifier
            .size(30.dp)
            .rotate(if (pointLeft) 0f else 180f)
    ) {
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
    val r = size.minDimension * 0.12f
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
