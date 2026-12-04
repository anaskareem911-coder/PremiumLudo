package com.premium.ludo.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import com.premium.ludo.game.PlayerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// Board Colors synced with PlayerColor
val BoardRed = Color(0xFFE52521)
val BoardGreen = Color(0xFF18A83B)
val BoardYellow = Color(0xFFF5C400)
val BoardBlue = Color(0xFF1C75E8)

// Real Synthesized Ludo Sound Engine (No external MP3 files required)
private object LudoSoundEngine {
    private const val SAMPLE_RATE = 22050

    private fun playSamples(samples: ShortArray) {
        runCatching {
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
        }
    }

    private fun generateTone(freqHz: Double, durationMs: Int, volume: Double = 0.45): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val envelope = 1.0 - (i.toDouble() / count)
            val angle = 2.0 * PI * i * freqHz / SAMPLE_RATE
            samples[i] = (sin(angle) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
        }
        return samples
    }

    fun playDiceTick() {
        playSamples(generateTone(620.0, 32, 0.35))
    }

    fun playTokenStep() {
        playSamples(generateTone(480.0, 45, 0.35))
    }

    fun playSixFanfare() {
        val note1 = generateTone(523.25, 80, 0.45)
        val note2 = generateTone(659.25, 80, 0.45)
        val note3 = generateTone(783.99, 140, 0.5)
        playSamples(note1 + note2 + note3)
    }

    fun playWinFanfare() {
        val n1 = generateTone(523.25, 110, 0.5)
        val n2 = generateTone(659.25, 110, 0.5)
        val n3 = generateTone(783.99, 110, 0.5)
        val n4 = generateTone(1046.50, 260, 0.55)
        playSamples(n1 + n2 + n3 + n4)
    }
}

private data class TrailPoint(
    val x: Float,
    val y: Float,
    val color: Color,
    val createdAt: Long
)

private fun playerBoardColor(player: PlayerColor): Color = when (player) {
    PlayerColor.RED -> BoardRed
    PlayerColor.GREEN -> BoardGreen
    PlayerColor.YELLOW -> BoardYellow
    PlayerColor.BLUE -> BoardBlue
}

private fun colorSlotIndex(player: PlayerColor): Int = when (player) {
    PlayerColor.RED -> 0
    PlayerColor.GREEN -> 1
    PlayerColor.YELLOW -> 2
    PlayerColor.BLUE -> 3
}

// 52-step main outer track (0..14 grid, step 0..51)
private val MAIN_TRACK_COORDS = listOf(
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
    0 to 7, 0 to 6
)

// 5 home stretch cells (steps 52..56)
private val HOME_STRETCH_COORDS = listOf(
    listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),     // RED
    listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),     // GREEN
    listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7), // YELLOW
    listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9)  // BLUE
)

// Yard base positions (step == -1)
private val YARD_BASE_COORDS = listOf(
    listOf(1.8f to 1.8f, 3.2f to 1.8f, 1.8f to 3.2f, 3.2f to 3.2f),         // RED
    listOf(10.8f to 1.8f, 12.2f to 1.8f, 10.8f to 3.2f, 12.2f to 3.2f),     // GREEN
    listOf(10.8f to 10.8f, 12.2f to 10.8f, 10.8f to 12.2f, 12.2f to 12.2f), // YELLOW
    listOf(1.8f to 10.8f, 3.2f to 10.8f, 1.8f to 12.2f, 3.2f to 12.2f)      // BLUE
)

// Non-overlapping resting spots inside center home triangle (step == FINISHED_POSITION = 57)
private val FINISHED_HOME_COORDS = listOf(
    listOf(6.18f to 6.45f, 6.18f to 6.82f, 6.18f to 7.18f, 6.18f to 7.55f), // RED
    listOf(6.45f to 6.18f, 6.82f to 6.18f, 7.18f to 6.18f, 7.55f to 6.18f), // GREEN
    listOf(7.82f to 6.45f, 7.82f to 6.82f, 7.82f to 7.18f, 7.82f to 7.55f), // YELLOW
    listOf(6.45f to 7.82f, 6.82f to 7.82f, 7.18f to 7.82f, 7.55f to 7.82f)  // BLUE
)

private val SAFE_TRACK_INDICES = setOf(0, 8, 13, 21, 26, 34, 39, 47)

private fun getTokenGridPosition(player: PlayerColor, step: Int, tokenIdx: Int): Pair<Float, Float> {
    val slot = colorSlotIndex(player)
    return when {
        step < 0 -> YARD_BASE_COORDS[slot][tokenIdx]
        step <= 51 -> {
            val trackIdx = (player.startOffset + step) % 52
            val (gx, gy) = MAIN_TRACK_COORDS[trackIdx]
            gx.toFloat() to gy.toFloat()
        }
        step <= 56 -> {
            val (gx, gy) = HOME_STRETCH_COORDS[slot][step - 52]
            gx.toFloat() to gy.toFloat()
        }
        else -> FINISHED_HOME_COORDS[slot][tokenIdx]
    }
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

    var isRollingAnim by remember { mutableStateOf(false) }
    var lastRolledFace by remember { mutableIntStateOf(1) }
    var rollingFace by remember { mutableIntStateOf(1) }
    var diceTilt by remember { mutableFloatStateOf(0f) }

    var animPlayerIdx by remember { mutableIntStateOf(-1) }
    var animTokenIdx by remember { mutableIntStateOf(-1) }
    var animProgress by remember { mutableIntStateOf(-1) }
    var animHopOffset by remember { mutableFloatStateOf(0f) }
    val isTokenAnimating = animPlayerIdx >= 0

    val trailPoints = remember { mutableStateListOf<TrailPoint>() }

    // Keep previous rolled face visible until next roll begins
    LaunchedEffect(state.diceValue) {
        val currentDice = state.diceValue
        if (currentDice != null) {
            rollingFace = currentDice
            lastRolledFace = currentDice
        } else if (!isRollingAnim) {
            rollingFace = lastRolledFace
        }
    }

    // Play celebration sound when match finishes
    LaunchedEffect(isFinished) {
        if (isFinished) {
            launch(Dispatchers.Default) { LudoSoundEngine.playWinFanfare() }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ludoInfinite")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotation"
    )

    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowOffset"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val performAnimatedRoll: () -> Unit = {
        if (!isRollingAnim && !isTokenAnimating && state.diceValue == null && !isFinished) {
            scope.launch {
                rollingFace = lastRolledFace
                isRollingAnim = true
                val finalRolled = Random.nextInt(1, 7)
                repeat(7) { step ->
                    rollingFace = Random.nextInt(1, 7)
                    diceTilt = if (step % 2 == 0) -14f else 14f
                    launch(Dispatchers.Default) { LudoSoundEngine.playDiceTick() }
                    delay(55)
                }
                rollingFace = finalRolled
                lastRolledFace = finalRolled
                diceTilt = 0f
                isRollingAnim = false
                if (finalRolled == 6) {
                    launch(Dispatchers.Default) { LudoSoundEngine.playSixFanfare() }
                }
                onRoll(finalRolled)
            }
        }
    }

    val performAnimatedMove: (Int) -> Unit = { tokenIndex ->
        val dice = state.diceValue
        if (dice != null && !isTokenAnimating && !isRollingAnim && !isFinished) {
            scope.launch {
                val pIdx = state.currentPlayerIndex
                val pColorEnum = state.players[pIdx]
                val startPos = state.tokenPositions[pIdx][tokenIndex]
                val pColor = playerBoardColor(pColorEnum)

                animPlayerIdx = pIdx
                animTokenIdx = tokenIndex

                if (startPos < 0) {
                    val (sx, sy) = getTokenGridPosition(pColorEnum, -1, tokenIndex)
                    trailPoints.add(TrailPoint(sx, sy, pColor, System.currentTimeMillis()))
                    launch(Dispatchers.Default) { LudoSoundEngine.playTokenStep() }
                    animProgress = 0
                    animHopOffset = 10f
                    delay(110)
                    animHopOffset = 0f
                } else {
                    val targetPos = (startPos + dice).coerceAtMost(LudoRules.FINISHED_POSITION)
                    for (step in (startPos + 1)..targetPos) {
                        val (prevX, prevY) = getTokenGridPosition(pColorEnum, step - 1, tokenIndex)
                        trailPoints.add(TrailPoint(prevX, prevY, pColor, System.currentTimeMillis()))
                        launch(Dispatchers.Default) { LudoSoundEngine.playTokenStep() }
                        animProgress = step
                        animHopOffset = 10f
                        delay(70)
                        animHopOffset = 0f
                        delay(55)
                    }
                }

                val now = System.currentTimeMillis()
                trailPoints.removeAll { now - it.createdAt > 750L }

                animPlayerIdx = -1
                animTokenIdx = -1
                animProgress = -1
                animHopOffset = 0f
                onMove(tokenIndex)
            }
        }
    }

    // Auto-play for Bot Turns
    LaunchedEffect(state.currentPlayerIndex, state.diceValue, isFinished) {
        if (isBotTurn && !isFinished) {
            delay(450)
            if (state.diceValue == null && !isRollingAnim) {
                performAnimatedRoll()
            } else if (state.diceValue != null && !isTokenAnimating && legalMoves.isNotEmpty()) {
                delay(350)
                performAnimatedMove(legalMoves.first())
            }
        }
    }

    // Auto-move if human has only 1 legal move
    LaunchedEffect(state.diceValue, legalMoves) {
        if (!isBotTurn && !isFinished && state.diceValue != null && legalMoves.size == 1 && !isTokenAnimating) {
            delay(300)
            performAnimatedMove(legalMoves.first())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1B3B82), Color(0xFF09173A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP HEADER BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D2252), RoundedCornerShape(14.dp))
                    .border(1.5.dp, Color(0xFFF6C23E), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(playerBoardColor(activePlayer))
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${activePlayer.label}'s Turn",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Text(
                    text = when {
                        isFinished -> "Game Finished!"
                        state.diceValue == null -> "Tap Dice to Roll"
                        legalMoves.isEmpty() -> "No Moves!"
                        else -> "Select Token (${state.diceValue})"
                    },
                    color = Color(0xFFFFDF6B),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }

            // LUDO BOARD CANVAS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .border(3.5.dp, Color(0xFFF6C23E), RoundedCornerShape(12.dp))
                    .background(Color.White)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(state.diceValue, legalMoves, isTokenAnimating, isFinished) {
                            detectTapGestures { tapOffset ->
                                if (state.diceValue == null || isTokenAnimating || isRollingAnim || isBotTurn || isFinished) return@detectTapGestures
                                val cell = size.width / 15f
                                val pIdx = state.currentPlayerIndex
                                val pColorEnum = state.players[pIdx]
                                for (tIdx in legalMoves) {
                                    val step = state.tokenPositions[pIdx][tIdx]
                                    val (gx, gy) = getTokenGridPosition(pColorEnum, step, tIdx)
                                    val cx = (gx + 0.5f) * cell
                                    val cy = (gy + 0.5f) * cell
                                    if (hypot(tapOffset.x - cx, tapOffset.y - cy) <= cell * 0.75f) {
                                        performAnimatedMove(tIdx)
                                        break
                                    }
                                }
                            }
                        }
                ) {
                    val cell = size.width / 15f
                    drawLudoBoardGrid(cell)

                    // Color-Coded Trail Effect
                    val now = System.currentTimeMillis()
                    trailPoints.forEach { tp ->
                        val age = (now - tp.createdAt).coerceAtLeast(0L)
                        if (age < 750L) {
                            val alpha = (1f - age / 750f) * 0.7f
                            drawCircle(
                                color = tp.color.copy(alpha = alpha),
                                radius = cell * 0.34f * (1f - age / 1100f),
                                center = Offset((tp.x + 0.5f) * cell, (tp.y + 0.5f) * cell)
                            )
                        }
                    }

                    // Tokens + Rotating Dashed Ring
                    val currentPIdx = state.currentPlayerIndex
                    for (pIdx in state.players.indices) {
                        val pColorEnum = state.players[pIdx]
                        val pColor = playerBoardColor(pColorEnum)
                        val tokens = state.tokenPositions[pIdx]

                        for (tIdx in tokens.indices) {
                            val step = if (animPlayerIdx == pIdx && animTokenIdx == tIdx && animProgress >= 0) {
                                animProgress
                            } else {
                                tokens[tIdx]
                            }

                            val (gx, gy) = getTokenGridPosition(pColorEnum, step, tIdx)
                            val hopY = if (animPlayerIdx == pIdx && animTokenIdx == tIdx) animHopOffset else 0f
                            val cx = (gx + 0.5f) * cell
                            val cy = (gy + 0.5f) * cell - hopY
                            val tokenRadius = if (step >= LudoRules.FINISHED_POSITION) cell * 0.23f else cell * 0.34f

                            // Rotating Dashed Ring (Ghoomti hui chakri)
                            if (!isFinished && pIdx == currentPIdx && state.diceValue != null && legalMoves.contains(tIdx) && !isTokenAnimating) {
                                rotate(degrees = ringRotation, pivot = Offset(cx, cy)) {
                                    drawCircle(
                                        color = Color(0xFF111111),
                                        radius = cell * 0.48f,
                                        center = Offset(cx, cy),
                                        style = Stroke(
                                            width = 5f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                        )
                                    )
                                    drawCircle(
                                        color = Color(0xFFFFDF6B),
                                        radius = cell * 0.48f,
                                        center = Offset(cx, cy),
                                        style = Stroke(
                                            width = 3f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 11f)
                                        )
                                    )
                                }
                            }

                            drawCircle(
                                color = Color.Black.copy(alpha = 0.35f),
                                radius = tokenRadius,
                                center = Offset(cx, cy + 4f)
                            )
                            drawCircle(
                                color = pColor,
                                radius = tokenRadius,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = tokenRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 3f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.45f),
                                radius = tokenRadius * 0.32f,
                                center = Offset(cx - tokenRadius * 0.28f, cy - tokenRadius * 0.28f)
                            )
                        }
                    }
                }
            }

            // BOTTOM DICE & TURN INDICATOR ARROW BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D2252), RoundedCornerShape(16.dp))
                    .border(2.dp, Color(0xFFF6C23E), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = activePlayer.label,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Prev Roll: $lastRolledFace",
                        color = Color(0xFFA8C0FF),
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.diceValue == null && !isRollingAnim && !isBotTurn && !isFinished) {
                        Text(
                            text = "➔",
                            color = Color(0xFFFFDF6B),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .offset(x = arrowOffset.dp)
                                .padding(end = 10.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .scale(if (state.diceValue == null && !isRollingAnim) pulseScale else 1f)
                            .rotate(diceTilt)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(3.dp, Color(0xFFF6C23E), RoundedCornerShape(12.dp))
                            .clickable(enabled = state.diceValue == null && !isRollingAnim && !isBotTurn && !isFinished) {
                                performAnimatedRoll()
                            }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DiceFacePips(value = rollingFace)
                    }
                }
            }
        }

        // GAME OVER / WINNER OVERLAY MODAL
        val winnerPlayer = state.winner
        if (isFinished && winnerPlayer != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1B4299), Color(0xFF0C1F4D))),
                            RoundedCornerShape(20.dp)
                        )
                        .border(3.dp, Color(0xFFF6C23E), RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🏆 WINNER! 🏆",
                        color = Color(0xFFFFDF6B),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(playerBoardColor(winnerPlayer))
                            .border(2.5.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${winnerPlayer.label} Won the Match!",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onNewGame,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28B446)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "PLAY AGAIN",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceFacePips(value: Int) {
    val activeIndices = when (value) {
        1 -> setOf(4)
        2 -> setOf(0, 8)
        3 -> setOf(0, 4, 8)
        4 -> setOf(0, 2, 6, 8)
        5 -> setOf(0, 2, 4, 6, 8)
        else -> setOf(0, 2, 3, 5, 6, 8)
    }
    val pipColor = if (value == 1 || value == 6) Color(0xFFD92626) else Color(0xFF1A1A1A)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        for (row in 0..2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (col in 0..2) {
                    val idx = row * 3 + col
                    Box(
                        modifier = Modifier
                            .size(if (value == 1) 13.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (idx in activeIndices) pipColor else Color.Transparent)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLudoBoardGrid(cell: Float) {
    drawYardBox(0f, 0f, cell, BoardRed)
    drawYardBox(9f, 0f, cell, BoardGreen)
    drawYardBox(9f, 9f, cell, BoardYellow)
    drawYardBox(0f, 9f, cell, BoardBlue)

    for (i in 0..4) {
        drawRect(BoardRed, Offset((1 + i) * cell, 7f * cell), Size(cell, cell))
        drawRect(BoardGreen, Offset(7f * cell, (1 + i) * cell), Size(cell, cell))
        drawRect(BoardYellow, Offset((13 - i) * cell, 7f * cell), Size(cell, cell))
        drawRect(BoardBlue, Offset(7f * cell, (13 - i) * cell), Size(cell, cell))
    }
    drawRect(BoardRed, Offset(1f * cell, 6f * cell), Size(cell, cell))
    drawRect(BoardGreen, Offset(8f * cell, 1f * cell), Size(cell, cell))
    drawRect(BoardYellow, Offset(13f * cell, 8f * cell), Size(cell, cell))
    drawRect(BoardBlue, Offset(6f * cell, 13f * cell), Size(cell, cell))

    for (r in 0..14) {
        for (c in 0..14) {
            if ((r < 6 && c < 6) || (r < 6 && c > 8) || (r > 8 && c < 6) || (r > 8 && c > 8)) continue
            if (r in 6..8 && c in 6..8) continue
            drawRect(
                color = Color(0xFFB0B8C9),
                topLeft = Offset(c * cell, r * cell),
                size = Size(cell, cell),
                style = Stroke(width = 1.5f)
            )
        }
    }

    SAFE_TRACK_INDICES.forEach { idx ->
        val (gx, gy) = MAIN_TRACK_COORDS[idx]
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = cell * 0.28f,
            center = Offset((gx + 0.5f) * cell, (gy + 0.5f) * cell),
            style = Stroke(width = 2.5f)
        )
    }

    val cx = 7.5f * cell
    val cy = 7.5f * cell
    drawHomeTriangle(cx, cy, Offset(6f * cell, 6f * cell), Offset(6f * cell, 9f * cell), BoardRed)
    drawHomeTriangle(cx, cy, Offset(6f * cell, 6f * cell), Offset(9f * cell, 6f * cell), BoardGreen)
    drawHomeTriangle(cx, cy, Offset(9f * cell, 6f * cell), Offset(9f * cell, 9f * cell), BoardYellow)
    drawHomeTriangle(cx, cy, Offset(6f * cell, 9f * cell), Offset(9f * cell, 9f * cell), BoardBlue)
}

private fun DrawScope.drawYardBox(gx: Float, gy: Float, cell: Float, color: Color) {
    drawRect(color, Offset(gx * cell, gy * cell), Size(6f * cell, 6f * cell))
    drawRect(Color.White, Offset((gx + 1f) * cell, (gy + 1f) * cell), Size(4f * cell, 4f * cell))
    val spots = listOf(2f to 2f, 4f to 2f, 2f to 4f, 4f to 4f)
    spots.forEach { (ox, oy) ->
        drawCircle(
            color = color,
            radius = cell * 0.45f,
            center = Offset((gx + ox) * cell, (gy + oy) * cell)
        )
    }
}

private fun DrawScope.drawHomeTriangle(cx: Float, cy: Float, p1: Offset, p2: Offset, color: Color) {
    val path = Path().apply {
        moveTo(cx, cy)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(path, color)
    drawPath(path, Color.White, style = Stroke(width = 2f))
}
