package com.premium.ludo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import com.premium.ludo.game.PlayerColor

private enum class LobbyStep {
    HOME,
    MODE_SELECT,
    COLOR_NAME,
    PLAYING
}

@Composable
fun LudoApp() {
    var step by remember { mutableStateOf(LobbyStep.HOME) }
    var vsComputer by remember { mutableStateOf(true) }
    var selectedMode by remember { mutableStateOf("Classic") }
    var selectedTokenStyle by remember { mutableIntStateOf(0) }
    var playerCount by remember { mutableIntStateOf(2) }
    var useBlueGreenPair by remember { mutableStateOf(true) }
    var player1Name by remember { mutableStateOf("Player 1") }
    var player2Name by remember { mutableStateOf("Player 2") }
    var game by remember { mutableStateOf<LudoGameState?>(null) }

    val startMatch: (Boolean) -> Unit = { oneTokenOut ->
        val activeColors = when (playerCount) {
            2 -> if (useBlueGreenPair) listOf(PlayerColor.BLUE, PlayerColor.GREEN) else listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN)
            else -> listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
        }
        var created = LudoRules.newGame(
            players = activeColors,
            humanPlayerCount = if (vsComputer) 1 else playerCount,
        )
        if (oneTokenOut) {
            val updatedPositions = created.tokenPositions.map { tokens ->
                tokens.mapIndexed { idx, pos -> if (idx == 0) 0 else pos }
            }
            created = created.copy(tokenPositions = updatedPositions)
        }
        game = created
        step = LobbyStep.PLAYING
    }

    when (step) {
        LobbyStep.HOME -> LudoHomeLobby(
            onSelectMode = { isBot ->
                vsComputer = isBot
                step = LobbyStep.MODE_SELECT
            }
        )
        LobbyStep.MODE_SELECT -> SelectGameModeScreen(
            selectedTokenStyle = selectedTokenStyle,
            onTokenStyleChange = { selectedTokenStyle = it },
            selectedMode = selectedMode,
            onModeChange = { selectedMode = it },
            onNext = { step = LobbyStep.COLOR_NAME },
            onBack = { step = LobbyStep.HOME }
        )
        LobbyStep.COLOR_NAME -> ChooseColorAndNameScreen(
            useBlueGreenPair = useBlueGreenPair,
            onPairChange = { useBlueGreenPair = it },
            player1Name = player1Name,
            onPlayer1NameChange = { player1Name = it },
            player2Name = player2Name,
            onPlayer2NameChange = { player2Name = it },
            playerCount = playerCount,
            onPlayerCountChange = { playerCount = it },
            onPlayNormal = { startMatch(false) },
            onPlayOneTokenOut = { startMatch(true) },
            onBack = { step = LobbyStep.MODE_SELECT }
        )
        LobbyStep.PLAYING -> {
            val currentGame = game
            if (currentGame == null) {
                step = LobbyStep.HOME
            } else {
                GameScreen(
                    state = currentGame,
                    onRoll = { dice -> game = LudoRules.roll(currentGame, dice) },
                    onMove = { token -> game = LudoRules.moveToken(currentGame, token) },
                    onNewGame = {
                        game = null
                        step = LobbyStep.HOME
                    },
                )
            }
        }
    }
}

@Composable
private fun LudoHomeLobby(onSelectMode: (vsComputer: Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E4E8C), Color(0xFF0E294B), Color(0xFF163D6E))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B2240))
                    .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFF59E0B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("K", color = Color(0xFF0B2240), fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("LUDO KING", color = Color(0xFFFFD166), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CurrencyPill(symbol = "💎", amount = "162")
                    CurrencyPill(symbol = "🪙", amount = "12,600")
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(width = 74.dp, height = 38.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.1f, size.height)
                        lineTo(size.width * 0.05f, size.height * 0.25f)
                        lineTo(size.width * 0.32f, size.height * 0.6f)
                        lineTo(size.width * 0.5f, 0f)
                        lineTo(size.width * 0.68f, size.height * 0.6f)
                        lineTo(size.width * 0.95f, size.height * 0.25f)
                        lineTo(size.width * 0.9f, size.height)
                        close()
                    }
                    drawPath(path, Color(0xFFFBBF24))
                    drawPath(path, Color(0xFF78350F), style = Stroke(width = 3f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LogoLetterBadge("L", Color(0xFF1C8ADB))
                    LogoLetterBadge("U", Color(0xFFE52521))
                    LogoLetterBadge("D", Color(0xFF149447))
                    LogoLetterBadge("O", Color(0xFFFCD116))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "K I N G",
                    color = Color(0xFFFFD166),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = 4.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LobbyGoldCard("ONLINE", "🌐", "Players: 237,975", Modifier.weight(1f)) { onSelectMode(true) }
                    LobbyGoldCard("TEAM UP", "⚔️", "Players: 4,280", Modifier.weight(1f)) { onSelectMode(false) }
                    LobbyGoldCard("FRIENDS", "❤️", "Players: 23,148", Modifier.weight(1f)) { onSelectMode(false) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LobbyGoldCard("COMPUTER", "🤖", "Play vs AI", Modifier.weight(1f)) { onSelectMode(true) }
                    LobbyGoldCard("PASS N PLAY", "👥", "Offline Local", Modifier.weight(1f)) { onSelectMode(false) }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFFBBF24), Color(0xFFD97706))))
                        .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                        .clickable { onSelectMode(true) }
                        .padding(horizontal = 28.dp, vertical = 10.dp)
                ) {
                    Text("👑 TOURNAMENT", color = Color(0xFF1E1B4B), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A213E))
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BottomNavLabel("🏠 HOME", true)
                    BottomNavLabel("📅 EVENT", false)
                    BottomNavLabel("🎙️ ADDA", false)
                    BottomNavLabel("🎲 INVENTORY", false)
                    BottomNavLabel("💬 SOCIAL", false)
                }
            }
        }
    }
}

@Composable
private fun CurrencyPill(symbol: String, amount: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF163B6B))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(symbol, fontSize = 12.sp)
        Spacer(Modifier.width(4.dp))
        Text(amount, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun LogoLetterBadge(letter: String, color: Color) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .border(3.dp, Color(0xFFF59E0B), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
    }
}

@Composable
private fun LobbyGoldCard(
    title: String,
    icon: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B))))
            .border(2.dp, Color(0xFFFEF08A), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 26.sp)
        Spacer(Modifier.height(4.dp))
        Text(title, color = Color(0xFF1E293B), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, textAlign = TextAlign.Center)
        Text(subtitle, color = Color(0xFF065F46), fontWeight = FontWeight.Bold, fontSize = 9.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BottomNavLabel(label: String, selected: Boolean) {
    Text(
        text = label,
        color = if (selected) Color(0xFFFFD166) else Color(0xFF94A3B8),
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp
    )
}

@Composable
private fun SelectGameModeScreen(
    selectedTokenStyle: Int,
    onTokenStyleChange: (Int) -> Unit,
    selectedMode: String,
    onModeChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2545), Color(0xFF134074), Color(0xFF0B2545))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SELECT TOKEN", color = Color(0xFFFFD166), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF081B33))
                        .border(2.dp, Color(0xFFF59E0B), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val tokens = listOf("📍 Classic", "🪙 Coin", "⚡ Hammer", "🌪️ Tornado")
                    tokens.forEachIndexed { idx, label ->
                        val active = selectedTokenStyle == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1D4ED8) else Color(0xFF1E293B))
                                .border(2.dp, if (active) Color(0xFFFBBF24) else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { onTokenStyleChange(idx) }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("SELECT GAME", color = Color(0xFFFFD166), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                listOf("Classic", "Team Up", "QUICK").forEach { mode ->
                    val active = selectedMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(if (mode == "QUICK") Color(0xFF15803D) else Color(0xFF1E40AF))
                            .border(2.5.dp, if (active) Color(0xFFFBBF24) else Color(0xFF60A5FA), RoundedCornerShape(30.dp))
                            .clickable { onModeChange(mode) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (active) Color(0xFFFBBF24) else Color.Transparent)
                                .border(2.dp, Color(0xFFFBBF24), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Text("✓", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(mode, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                CircleBackButton(onClick = onBack)
                GoldActionButton(text = "Next", onClick = onNext)
                Spacer(Modifier.width(46.dp))
            }
        }
    }
}

@Composable
private fun ChooseColorAndNameScreen(
    useBlueGreenPair: Boolean,
    onPairChange: (Boolean) -> Unit,
    player1Name: String,
    onPlayer1NameChange: (String) -> Unit,
    player2Name: String,
    onPlayer2NameChange: (String) -> Unit,
    playerCount: Int,
    onPlayerCountChange: (Int) -> Unit,
    onPlayNormal: () -> Unit,
    onPlayOneTokenOut: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2545), Color(0xFF134074), Color(0xFF0B2545))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("CHOOSE COLOR AND NAME", color = Color(0xFFFFD166), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorPairRow(
                    selected = useBlueGreenPair,
                    color1 = Color(0xFF1C8ADB),
                    color2 = Color(0xFF149447),
                    p1Name = player1Name,
                    onP1Change = onPlayer1NameChange,
                    p2Name = player2Name,
                    onP2Change = onPlayer2NameChange,
                    onSelect = { onPairChange(true) }
                )
                ColorPairRow(
                    selected = !useBlueGreenPair,
                    color1 = Color(0xFFE52521),
                    color2 = Color(0xFFFCD116),
                    p1Name = if (!useBlueGreenPair) player1Name else "Player 1",
                    onP1Change = onPlayer1NameChange,
                    p2Name = if (!useBlueGreenPair) player2Name else "Player 2",
                    onP2Change = onPlayer2NameChange,
                    onSelect = { onPairChange(false) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(2, 3, 4).forEach { count ->
                    val active = playerCount == count
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFF1D4ED8) else Color(0xFF0F172A))
                            .border(2.5.dp, if (active) Color(0xFFFBBF24) else Color(0xFF475569), CircleShape)
                            .clickable { onPlayerCountChange(count) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${count}P", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GoldActionButton(text = "Play", onClick = onPlayNormal)
                GoldActionButton(text = "Play\n- One Token Out -", onClick = onPlayOneTokenOut)
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                CircleBackButton(onClick = onBack)
            }
        }
    }
}

@Composable
private fun ColorPairRow(
    selected: Boolean,
    color1: Color,
    color2: Color,
    p1Name: String,
    onP1Change: (String) -> Unit,
    p2Name: String,
    onP2Change: (String) -> Unit,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFF1E40AF) else Color(0xFF0F294A))
            .border(2.dp, if (selected) Color(0xFFFBBF24) else Color(0xFF334155), RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF22C55E) else Color.Transparent)
                .border(2.dp, Color(0xFF22C55E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp).clip(CircleShape).background(color1).border(1.5.dp, Color.White, CircleShape))
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = p1Name,
                    onValueChange = onP1Change,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp).clip(CircleShape).background(color2).border(1.5.dp, Color.White, CircleShape))
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = p2Name,
                    onValueChange = onP2Change,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }
        }
    }
}

@Composable
private fun GoldActionButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))))
            .border(2.5.dp, Color(0xFFFBBF24), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CircleBackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color(0xFFF59E0B))
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("↩", color = Color(0xFF1E3A8A), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
    }
}
