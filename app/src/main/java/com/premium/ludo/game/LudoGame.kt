package com.premium.ludo.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.PathEffect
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

    fun playDiceTick() {
        val count = (SAMPLE_RATE * 0.045).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 95.0)
            val s = sin(2.0 * PI * 360.0 * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 20000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playStepHop() {
        val count = (SAMPLE_RATE * 0.09).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 420.0 + (t / 0.09) * 340.0
            val env = exp(-t * 42.0)
            val s = sin(2.0 * PI * freq * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playSafeStar() {
        val count = (SAMPLE_RATE * 0.24).toInt()
        val buf = ShortArray(count)
        val notes = listOf(880.0, 1174.66, 1567.98)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.24) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - idx * (0.24 / notes.size)
            val env = exp(-localT * 20.0)
            val s = sin(2.0 * PI * notes[idx] * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 23000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playCapture() {
        val count = (SAMPLE_RATE * 0.26).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 740.0 - (t / 0.26) * 520.0
            val env = exp(-t * 10.0)
            val s = sin(2.0 * PI * freq * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playReverseStep() {
        val count = (SAMPLE_RATE * 0.032).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 620.0 - (t / 0.032) * 260.0
            val env = exp(-t * 65.0)
            val s = sin(2.0 * PI * freq * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 18000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playSixFanfare() {
        val count = (SAMPLE_RATE * 0.34).toInt()
        val buf = ShortArray(count)
        val notes = listOf(523.25, 659.25, 783.99, 1046.5)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.34) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - idx * (0.34 / notes.size)
            val env = exp(-localT * 18.0)
            val s = sin(2.0 * PI * notes[idx] * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
        }
        playSamples(buf)
    }

    fun playWinFanfare() {
        val count = (SAMPLE_RATE * 0.72).toInt()
        val buf = ShortArray(count)
        val notes = listOf(523.25, 659.25, 783.99, 1046.5, 1318.5, 1567.98)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.72) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - idx * (0.72 / notes.size)
            val env = exp(-localT * 11.0)
            val s = sin(2.0 * PI * notes[idx] * t) * env
            buf[i] = (s.coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        playSamples(buf)
    }
}

private data class TrailPoint(
    val gx: Float,
    val gy: Float,
    val color: Color,
    val createdAt: Long,
)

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
    PlayerColor.RED to listOf(0 to 7, 1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
    PlayerColor.GREEN to listOf(7 to 0, 7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
    PlayerColor.YELLOW to listOf(14 to 7, 13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
    PlayerColor.BLUE to listOf(7 to 14, 7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
)

// Exact 0..14 cell coordinates matching the 4 circles in each yard
private val homeCells = mapOf(
    PlayerColor.RED to listOf(2 to 2, 4 to 2, 2 to 4, 4 to 4),
    PlayerColor.GREEN to listOf(10 to 2, 12 to 2, 10 to 4, 12 to 4),
    PlayerColor.YELLOW to listOf(10 to 10, 12 to 10, 10 to 12, 12 to 12),
    PlayerColor.BLUE to listOf(2 to 10, 4 to 10, 2 to 12, 4 to 12),
)

private val finishedHomeSpots = mapOf(
    PlayerColor.RED to listOf(6.18f to 6.45f, 6.18f to 6.82f, 6.18f to 7.18f, 6.18f to 7.55f),
    PlayerColor.GREEN to listOf(6.45f to 6.18f, 6.82f to 6.18f, 7.18f to 6.18f, 7.55f to 6.18f),
    PlayerColor.YELLOW to listOf(7.82f to 6.45f, 7.82f to 6.82f, 7.82f to 7.18f, 7.82f to 7.55f),
    PlayerColor.BLUE to listOf(6.45f to 7.82f, 6.82f to 7.82f, 7.18f to 7.82f, 7.55f to 7.82f),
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

private fun tokenGridCoord(player: PlayerColor, progress: Int, tokenIndex: Int): Pair<Float, Float> {
    return when {
        progress < 0 -> {
            val (x, y) = homeCells.getValue(player)[tokenIndex]
            x.toFloat() to y.toFloat()
        }
        progress < 51 -> {
            val (x, y) = track[(player.startOffset + progress) % track.size]
            x.toFloat() to y.toFloat()
        }
        progress < LudoRules.FINISHED_POSITION -> {
            val (x, y) = homeLanes.getValue(player)[progress - 51]
            x.toFloat() to y.toFloat()
        }
        else -> finishedHomeSpots.getValue(player)[tokenIndex]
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
    var rollingFace by remember { mutableIntStateOf(1) }
    var diceTilt by remember { mutableFloatStateOf(0f) }

    val lastRollMap = remember { mutableStateMapOf<PlayerColor, Int>() }

    // Forward move animation state
    var animPlayerIdx by remember { mutableIntStateOf(-1) }
    var animTokenIdx by remember { mutableIntStateOf(-1) }
    var animProgress by remember { mutableIntStateOf(-1) }
    var animHopOffset by remember { mutableFloatStateOf(0f) }

    // Reverse return-to-home animation state when captured
    var returnPlayerIdx by remember { mutableIntStateOf(-1) }
    var returnTokenIdx by remember { mutableIntStateOf(-1) }
    var returnProgress by remember { mutableIntStateOf(-1) }

    val isAnyAnimating = animPlayerIdx >= 0 || returnPlayerIdx >= 0

    val trailPoints = remember { mutableStateListOf<TrailPoint>() }

    LaunchedEffect(state.diceValue, activePlayer) {
        val v = state.diceValue
        if (v != null) {
            lastRollMap[activePlayer] = v
            rollingFace = v
        }
    }

    LaunchedEffect(isFinished) {
        if (isFinished) {
            launch(Dispatchers.Default) { LudoSoundEngine.playWinFanfare() }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "turnPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val ringRotation by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "ringRotation"
    )
    val arrowBounce by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "arrowBounce"
    )

    val performAnimatedRoll: () -> Unit = {
        if (!isRollingAnim && !isAnyAnimating && state.diceValue == null && !isFinished) {
            scope.launch {
                rollingFace = lastRollMap[activePlayer] ?: 1
                isRollingAnim = true
                val finalRolled = Random.nextInt(1, 7)
                repeat(7) { step ->
                    rollingFace = Random.nextInt(1, 7)
                    diceTilt = if (step % 2 == 0) -14f else 14f
                    launch(Dispatchers.Default) { LudoSoundEngine.playDiceTick() }
                    delay(55)
                }
                rollingFace = finalRolled
                lastRollMap[activePlayer] = finalRolled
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
        if (dice != null && !isAnyAnimating && !isRollingAnim && !isFinished) {
            scope.launch {
                val pIdx = state.currentPlayerIndex
                val playerEnum = state.players[pIdx]
                val pColor = playerBoardColor(playerEnum)
                val startPos = state.tokenPositions[pIdx][tokenIndex]

                animPlayerIdx = pIdx
                animTokenIdx = tokenIndex

                if (startPos < 0) {
                    val (sx, sy) = tokenGridCoord(playerEnum, -1, tokenIndex)
                    trailPoints.add(TrailPoint(sx, sy, pColor, System.currentTimeMillis()))
                    animProgress = 0
                    animHopOffset = 10f
                    launch(Dispatchers.Default) { LudoSoundEngine.playStepHop() }
                    delay(110)
                    animHopOffset = 0f
                    delay(70)
                } else {
                    for (step in 1..dice) {
                        val prevPos = (startPos + step - 1).coerceAtMost(LudoRules.FINISHED_POSITION)
                        val (px, py) = tokenGridCoord(playerEnum, prevPos, tokenIndex)
                        trailPoints.add(TrailPoint(px, py, pColor, System.currentTimeMillis()))

                        val nextPos = (startPos + step).coerceAtMost(LudoRules.FINISHED_POSITION)
                        animProgress = nextPos
                        animHopOffset = 11f
                        launch(Dispatchers.Default) { LudoSoundEngine.playStepHop() }
                        delay(95)
                        animHopOffset = 0f
                        delay(65)
                    }
                }

                val now = System.currentTimeMillis()
                trailPoints.removeAll { now - it.createdAt > 750L }

                val finalPos = animProgress
                val afterState = LudoRules.moveToken(state, tokenIndex)

                // Check if landed on a Star / Safe cell
                if (finalPos in 0..50) {
                    val landingTrackCell = (playerEnum.startOffset + finalPos) % 52
                    if (landingTrackCell in LudoRules.safeCells) {
                        launch(Dispatchers.Default) { LudoSoundEngine.playSafeStar() }
                    }
                }

                // Detect if any opponent token was captured so we animate it walking backwards home
                var capturedPIdx = -1
                var capturedTIdx = -1
                var capturedOldPos = -1
                for (opIdx in state.players.indices) {
                    if (opIdx == pIdx) continue
                    for (opTIdx in state.tokenPositions[opIdx].indices) {
                        val oldP = state.tokenPositions[opIdx][opTIdx]
                        val newP = afterState.tokenPositions[opIdx][opTIdx]
                        if (oldP >= 0 && newP < 0) {
                            capturedPIdx = opIdx
                            capturedTIdx = opTIdx
                            capturedOldPos = oldP
                            break
                        }
                    }
                }

                if (capturedPIdx >= 0) {
                    launch(Dispatchers.Default) { LudoSoundEngine.playCapture() }
                    returnPlayerIdx = capturedPIdx
                    returnTokenIdx = capturedTIdx
                    // Rapid reverse walk back to yard (-1)
                    val stride = if (capturedOldPos > 24) 2 else 1
                    var rev = capturedOldPos
                    while (rev >= 0) {
                        returnProgress = rev
                        launch(Dispatchers.Default) { LudoSoundEngine.playReverseStep() }
                        delay(26)
                        rev -= stride
                    }
                    returnProgress = -1
                    delay(45)
                } else if (finalPos == LudoRules.FINISHED_POSITION) {
                    launch(Dispatchers.Default) { LudoSoundEngine.playSixFanfare() }
                }

                onMove(tokenIndex)
                animPlayerIdx = -1
                animTokenIdx = -1
                animProgress = -1
                animHopOffset = 0f
                returnPlayerIdx = -1
                returnTokenIdx = -1
                returnProgress = -1
            }
        }
    }

    // Auto-move if human has only 1 legal move
    LaunchedEffect(state.diceValue, legalMoves, isFinished) {
        if (!isBotTurn && !isFinished && state.diceValue != null && legalMoves.size == 1 && !isAnyAnimating && !isRollingAnim) {
            delay(280)
            performAnimatedMove(legalMoves.first())
        }
    }

    // Bot turn automation
    LaunchedEffect(
        state.currentPlayerIndex,
        state.diceValue,
        state.consecutiveSixes,
        state.tokenPositions,
        isFinished,
        isRollingAnim,
        animPlayerIdx,
        returnPlayerIdx,
    ) {
        if (isBotTurn && !isRollingAnim && !isAnyAnimating) {
            delay(520)
            if (state.diceValue == null) {
                performAnimatedRoll()
            } else if (legalMoves.isNotEmpty()) {
                delay(360)
                performAnimatedMove(LudoBot.chooseMove(state))
            }
        }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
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
                        scope.launch(Dispatchers.Default) { LudoSoundEngine.playStepHop() }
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.players.size > 2 && state.players.contains(PlayerColor.RED)) {
                        val isTurn = activePlayer == PlayerColor.RED
                        DicePod(
                            playerColor = BoardRed,
                            diceValue = if (isTurn) (if (isRollingAnim) rollingFace else state.diceValue) else null,
                            previousValue = lastRollMap[PlayerColor.RED] ?: 1,
                            diceTilt = if (isTurn) diceTilt else 0f,
                            isActive = !isFinished && isTurn,
                            canRoll = !isFinished && !isBotTurn && !isRollingAnim && !isAnyAnimating && state.diceValue == null && isTurn,
                            podOnLeft = true,
                            onClick = performAnimatedRoll
                        )
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isFinished && !isBotTurn && !isRollingAnim && state.diceValue == null && activePlayer == topRightPlayer) {
                            Box(modifier = Modifier.offset(x = (-arrowBounce).dp)) {
                                TurnArrow(pointLeft = false)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        val isTurn = activePlayer == topRightPlayer
                        DicePod(
                            playerColor = playerBoardColor(topRightPlayer),
                            diceValue = if (isTurn) (if (isRollingAnim) rollingFace else state.diceValue) else null,
                            previousValue = lastRollMap[topRightPlayer] ?: 1,
                            diceTilt = if (isTurn) diceTilt else 0f,
                            isActive = !isFinished && isTurn,
                            canRoll = !isFinished && !isBotTurn && !isRollingAnim && !isAnyAnimating && state.diceValue == null && isTurn,
                            podOnLeft = false,
                            onClick = performAnimatedRoll
                        )
                    }
                }

                // Extra vertical breathing room so top-row (row 0) token heads never clip
                Spacer(Modifier.height(14.dp))

                ClassicLudoBoard(
                    state = state,
                    animPlayerIdx = animPlayerIdx,
                    animTokenIdx = animTokenIdx,
                    animProgress = animProgress,
                    animHopOffset = animHopOffset,
                    returnPlayerIdx = returnPlayerIdx,
                    returnTokenIdx = returnTokenIdx,
                    returnProgress = returnProgress,
                    pulseScale = pulseScale,
                    ringRotation = ringRotation,
                    trailPoints = trailPoints,
                    onMove = { tokenIndex -> performAnimatedMove(tokenIndex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .zIndex(2f),
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val isTurn = activePlayer == bottomLeftPlayer
                        DicePod(
                            playerColor = playerBoardColor(bottomLeftPlayer),
                            diceValue = if (isTurn) (if (isRollingAnim) rollingFace else state.diceValue) else null,
                            previousValue = lastRollMap[bottomLeftPlayer] ?: 1,
                            diceTilt = if (isTurn) diceTilt else 0f,
                            isActive = !isFinished && isTurn,
                            canRoll = !isFinished && !isBotTurn && !isRollingAnim && !isAnyAnimating && state.diceValue == null && isTurn,
                            podOnLeft = true,
                            onClick = performAnimatedRoll
                        )
                        if (!isFinished && !isBotTurn && !isRollingAnim && state.diceValue == null && activePlayer == bottomLeftPlayer) {
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.offset(x = arrowBounce.dp)) {
                                TurnArrow(pointLeft = true)
                            }
                        }
                    }

                    if (state.players.size > 2 && state.players.contains(PlayerColor.YELLOW)) {
                        val isTurn = activePlayer == PlayerColor.YELLOW
                        DicePod(
                            playerColor = BoardYellow,
                            diceValue = if (isTurn) (if (isRollingAnim) rollingFace else state.diceValue) else null,
                            previousValue = lastRollMap[PlayerColor.YELLOW] ?: 1,
                            diceTilt = if (isTurn) diceTilt else 0f,
                            isActive = !isFinished && isTurn,
                            canRoll = !isFinished && !isBotTurn && !isRollingAnim && !isAnyAnimating && state.diceValue == null && isTurn,
                            podOnLeft = false,
                            onClick = performAnimatedRoll
                        )
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }

        // LUDO KING STYLE VICTORY CELEBRATION OVERLAY
        val winner = state.winner
        if (isFinished && winner != null) {
            LudoKingVictoryOverlay(
                state = state,
                winner = winner,
                onHome = onNewGame,
                onReplay = onNewGame
            )
        }
    }
}

@Composable
private fun LudoKingVictoryOverlay(
    state: LudoGameState,
    winner: PlayerColor,
    onHome: () -> Unit,
    onReplay: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .zIndex(25f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            // LUDO KING Brand Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                val logoLetters = listOf(
                    "L" to BoardBlue,
                    "U" to BoardRed,
                    "D" to BoardGreen,
                    "O" to BoardYellow
                )
                logoLetters.forEach { (ch, col) ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.5.dp, Color(0xFFFFD166), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch,
                            color = col,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "KING",
                    color = Color(0xFFFFD166),
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Best Game on Google Play",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))

            // Royal Blue Scroll Banner with Gold Caps
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF154596), Color(0xFF0A2458))),
                        RoundedCornerShape(16.dp)
                    )
                    .border(3.dp, Color(0xFFFFD166), RoundedCornerShape(16.dp))
            ) {
                // Congratulations Header Ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0D2D6B), Color(0xFF1E5AC8), Color(0xFF0D2D6B))
                            ),
                            RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp)
                        )
                        .border(1.5.dp, Color(0xFFFFD166), RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Congratulations!",
                        color = Color(0xFFFFEA00),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Player Results List (Won / Lost)
                state.players.forEachIndexed { idx, pColor ->
                    val isWinnerRow = pColor == winner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .background(
                                if (isWinnerRow) Color(0xFF1D4ED8).copy(alpha = 0.45f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isWinnerRow) {
                                Text(text = "👑 ", fontSize = 18.sp)
                            } else {
                                Spacer(Modifier.width(26.dp))
                            }
                            Canvas(modifier = Modifier.size(22.dp)) {
                                drawCenteredPinIcon(playerBoardColor(pColor))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Player ${idx + 1}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        Text(
                            text = if (isWinnerRow) "Won" else "Lost",
                            color = if (isWinnerRow) Color(0xFFFFEA00) else Color(0xFFCBD5E1),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Bottom 4 Action Buttons (<, Home, Share, Replay)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VictoryActionButton(label = "◀", bg = Color(0xFF2563EB), onClick = onHome)
                    VictoryActionButton(label = "🏠", bg = Color(0xFF2563EB), onClick = onHome)
                    VictoryActionButton(label = "🔗", bg = Color(0xFF2563EB), onClick = onHome)
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF22C55E))
                            .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                            .clickable(onClick = onReplay),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↻",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryActionButton(label: String, bg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.dp, Color(0xFFFFD166), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFFFFEA00),
            fontSize = 18.sp,
            fontWeight = FontWeight.Black
        )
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
    animPlayerIdx: Int,
    animTokenIdx: Int,
    animProgress: Int,
    animHopOffset: Float,
    returnPlayerIdx: Int,
    returnTokenIdx: Int,
    returnProgress: Int,
    pulseScale: Float,
    ringRotation: Float,
    trailPoints: List<TrailPoint>,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val legalMoves = LudoRules.legalMoves(state)
    val isAnyAnimating = animPlayerIdx >= 0 || returnPlayerIdx >= 0

    // Group active tokens by exact grid cell so multiple tokens in the same box sit side-by-side cleanly
    val cellOccupants = remember(state.tokenPositions, animPlayerIdx, animTokenIdx, animProgress, returnPlayerIdx, returnTokenIdx, returnProgress) {
        val map = mutableMapOf<Pair<Int, Int>, MutableList<Pair<Int, Int>>>()
        state.players.forEachIndexed { pIdx, player ->
            val positions = state.tokenPositions.getOrNull(pIdx) ?: List(4) { -1 }
            positions.forEachIndexed { tIdx, stored ->
                val prog = when {
                    pIdx == animPlayerIdx && tIdx == animTokenIdx -> animProgress
                    pIdx == returnPlayerIdx && tIdx == returnTokenIdx -> returnProgress
                    else -> stored
                }
                if (prog in 0 until LudoRules.FINISHED_POSITION) {
                    val (gx, gy) = tokenGridCoord(player, prog, tIdx)
                    val key = gx.toInt() to gy.toInt()
                    map.getOrPut(key) { mutableListOf() }.add(pIdx to tIdx)
                }
            }
        }
        map
    }

    BoxWithConstraints(
        modifier = modifier
    ) {
        val cellSize = maxWidth / 15f
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .shadow(12.dp)
                .border(2.dp, Color(0xFF0D3B66))
        ) {
            drawClassicLudoBoard()

            // Color-coded movement trail centered in cells
            val cellPx = size.width / 15f
            val now = System.currentTimeMillis()
            trailPoints.forEach { tp ->
                val age = (now - tp.createdAt).coerceAtLeast(0L)
                if (age < 750L) {
                    val alpha = (1f - age / 750f) * 0.65f
                    drawCircle(
                        color = tp.color.copy(alpha = alpha),
                        radius = cellPx * 0.30f * (1f - age / 1100f),
                        center = Offset((tp.gx + 0.5f) * cellPx, (tp.gy + 0.5f) * cellPx)
                    )
                }
            }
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

        // Golden Crown "1" over the winner's yard just like Ludo King
        val winner = state.winner
        if (winner != null) {
            val crownAlignment = when (winner) {
                PlayerColor.RED -> Alignment.TopStart
                PlayerColor.GREEN -> Alignment.TopEnd
                PlayerColor.BLUE -> Alignment.BottomStart
                PlayerColor.YELLOW -> Alignment.BottomEnd
            }
            Box(
                modifier = Modifier
                    .align(crownAlignment)
                    .size(cellSize * 6f)
                    .zIndex(15f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(cellSize * 3.8f)) {
                    drawWinnerCrownBadge()
                }
                Text(
                    text = "1",
                    color = Color(0xFF1E293B),
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    modifier = Modifier.offset(y = 6.dp)
                )
            }
        }

        state.players.forEachIndexed { playerIndex, player ->
            val positions = state.tokenPositions.getOrNull(playerIndex) ?: List(4) { -1 }
            val tokenColor = playerBoardColor(player)
            positions.forEachIndexed { tokenIndex, storedProgress ->
                val isThisTokenAnimating = playerIndex == animPlayerIdx && tokenIndex == animTokenIdx
                val isThisTokenReturning = playerIndex == returnPlayerIdx && tokenIndex == returnTokenIdx
                val progress = when {
                    isThisTokenAnimating -> animProgress
                    isThisTokenReturning -> returnProgress
                    else -> storedProgress
                }
                val hopY = if (isThisTokenAnimating) animHopOffset.dp else 0.dp

                val coordinate = tokenGridCoord(player, progress, tokenIndex)
                val selectable = !isAnyAnimating && state.winner == null && playerIndex == state.currentPlayerIndex && tokenIndex in legalMoves
                val isFinishedToken = progress >= LudoRules.FINISHED_POSITION

                // Side-by-side offset when 2+ tokens share the exact same board cell
                val occupants = if (progress in 0 until LudoRules.FINISHED_POSITION) {
                    cellOccupants[coordinate.first.toInt() to coordinate.second.toInt()].orEmpty()
                } else emptyList()
                val slotIndex = occupants.indexOf(playerIndex to tokenIndex).coerceAtLeast(0)
                val occupantCount = occupants.size

                val sideOffsetX = if (occupantCount > 1) {
                    val spread = cellSize * 0.24f
                    if (slotIndex % 2 == 0) -spread else spread
                } else 0.dp

                val sideOffsetY = if (occupantCount > 2) {
                    val vSpread = cellSize * 0.14f
                    if (slotIndex < 2) -vSpread else vSpread
                } else 0.dp

                val crowdScale = when {
                    occupantCount >= 3 -> 0.74f
                    occupantCount == 2 -> 0.82f
                    else -> 1.0f
                }

                val scale = when {
                    isFinishedToken -> 0.70f
                    selectable -> pulseScale * crowdScale
                    isThisTokenAnimating -> 1.14f
                    isThisTokenReturning -> 0.95f
                    else -> 1.0f * crowdScale
                }

                val pinWidth = cellSize * 1.04f * scale
                val pinHeight = cellSize * 1.36f * scale

                // Exact tip-to-center alignment:
                // In yard (progress < 0), slightly lower (+0.16 * cellSize) so pin tip sits dead-center inside the colored circle
                // On track/lanes, +0.08 * cellSize so pin tip sits right in the middle of the square
                val verticalCenterNudge = if (progress < 0) cellSize * 0.16f else cellSize * 0.08f
                val cellCenterX = cellSize * (coordinate.first + 0.5f)
                val cellCenterY = cellSize * (coordinate.second + 0.5f) + verticalCenterNudge

                Box(
                    modifier = Modifier
                        .zIndex(
                            when {
                                isThisTokenAnimating || isThisTokenReturning -> 8f
                                selectable -> 5f
                                else -> 2f + slotIndex * 0.1f
                            }
                        )
                        .offset(
                            x = cellCenterX - (pinWidth / 2f) + sideOffsetX,
                            y = cellCenterY - (pinHeight * 0.94f) + sideOffsetY - hopY,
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
                        drawPinToken(
                            color = tokenColor,
                            highlighted = selectable || isThisTokenAnimating,
                            ringRotation = ringRotation
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawWinnerCrownBadge() {
    val w = size.width
    val h = size.height
    val crownPath = Path().apply {
        moveTo(w * 0.16f, h * 0.76f)
        lineTo(w * 0.10f, h * 0.34f)
        lineTo(w * 0.32f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.68f, h * 0.52f)
        lineTo(w * 0.90f, h * 0.34f)
        lineTo(w * 0.84f, h * 0.76f)
        close()
    }
    drawPath(
        crownPath,
        Brush.verticalGradient(listOf(Color(0xFFFFF066), Color(0xFFD97706)))
    )
    drawPath(crownPath, Color(0xFF78350F), style = Stroke(width = 4f))
    drawCircle(Color(0xFFFFF066), w * 0.045f, Offset(w * 0.10f, h * 0.32f))
    drawCircle(Color(0xFFFFF066), w * 0.055f, Offset(w * 0.50f, h * 0.20f))
    drawCircle(Color(0xFFFFF066), w * 0.045f, Offset(w * 0.90f, h * 0.32f))
}

private fun DrawScope.drawPinToken(color: Color, highlighted: Boolean, ringRotation: Float = 0f) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val headRadius = w * 0.43f
    val headCy = headRadius + h * 0.04f
    val tipY = h * 0.94f

    drawOval(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = Offset(cx - headRadius * 0.70f, tipY - h * 0.08f),
        size = Size(headRadius * 1.40f, h * 0.13f)
    )

    // Compact rotating dashed chakri ring right around the token base
    if (highlighted) {
        rotate(degrees = ringRotation, pivot = Offset(cx, tipY - h * 0.03f)) {
            drawCircle(
                color = Color(0xFF111827),
                radius = headRadius * 0.98f,
                center = Offset(cx, tipY - h * 0.03f),
                style = Stroke(
                    width = w * 0.075f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                )
            )
            drawCircle(
                color = Color(0xFFFFEA00),
                radius = headRadius * 0.98f,
                center = Offset(cx, tipY - h * 0.03f),
                style = Stroke(
                    width = w * 0.045f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 8f)
                )
            )
        }
    }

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
    drawCircle(
        color = Color.White.copy(alpha = 0.62f),
        radius = headRadius * 0.20f,
        center = Offset(cx - headRadius * 0.24f, headCy - headRadius * 0.24f)
    )
}

// Symmetrical, dead-center pin icon specifically proportioned for DicePod & Victory badges
private fun DrawScope.drawCenteredPinIcon(color: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val headR = w * 0.36f
    val headCy = h * 0.38f
    val tipY = h * 0.92f

    val pinPath = Path().apply {
        moveTo(cx, tipY)
        cubicTo(
            cx - headR * 1.18f, headCy + headR * 0.82f,
            cx - headR * 1.06f, headCy - headR * 0.20f,
            cx, headCy - headR
        )
        cubicTo(
            cx + headR * 1.06f, headCy - headR * 0.20f,
            cx + headR * 1.18f, headCy + headR * 0.82f,
            cx, tipY
        )
        close()
    }
    drawPath(pinPath, Color(0xFFF8FAFC))
    drawPath(pinPath, Color(0xFF1E293B), style = Stroke(width = w * 0.055f))
    drawCircle(color = color, radius = headR * 0.65f, center = Offset(cx, headCy))
    drawCircle(
        color = Color.White.copy(alpha = 0.62f),
        radius = headR * 0.20f,
        center = Offset(cx - headR * 0.24f, headCy - headR * 0.24f)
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
            drawCircle(c, cell * 0.44f, center)
            drawCircle(Color.Black.copy(alpha = 0.22f), cell * 0.44f, center, style = Stroke(width = cell * 0.04f))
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
        cells.forEachIndexed { laneIdx, (x, y) ->
            val fill = if (laneIdx == 0) Color.White else c
            drawRect(color = fill, topLeft = Offset(x * cell, y * cell), size = cellSize)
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
    previousValue: Int,
    diceTilt: Float,
    isActive: Boolean,
    canRoll: Boolean,
    podOnLeft: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isActive) Color(0xFFFFD166) else Color(0xFF94A3B8)
    val displayValue = diceValue ?: previousValue
    val dotAlpha = when {
        diceValue != null -> 1.0f
        isActive -> 0.72f
        else -> 0.45f
    }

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
                .rotate(diceTilt)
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
                drawDiceDots(displayValue, alpha = dotAlpha)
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
        Canvas(modifier = Modifier.size(width = 28.dp, height = 38.dp)) {
            drawCenteredPinIcon(color = color)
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

private fun DrawScope.drawDiceDots(value: Int?, alpha: Float = 1f) {
    val v = value ?: return
    val baseColor = if (v == 1 || v == 6) Color(0xFFDC2626) else Color(0xFF0F172A)
    val dotColor = baseColor.copy(alpha = alpha)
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
