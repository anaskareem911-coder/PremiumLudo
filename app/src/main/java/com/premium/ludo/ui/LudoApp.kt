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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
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

private val RoyalBlueTop = Color(0xFF1A4B8C)
private val RoyalBlueMid = Color(0xFF0E3266)
private val RoyalBlueDark = Color(0xFF092247)
private val GoldBright = Color(0xFFFFEA00)
private val GoldMid = Color(0xFFF59E0B)
private val GoldDark = Color(0xFFB45309)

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
    var player3Name by remember { mutableStateOf("Player 3") }
    var player4Name by remember { mutableStateOf("Player 4") }
    var game by remember { mutableStateOf<LudoGameState?>(null) }

    val startMatch: (Boolean) -> Unit = { oneTokenOut ->
        val effectiveCount = playerCount.coerceIn(2, 4)
        val activeColors = when (effectiveCount) {
            2 -> if (useBlueGreenPair) listOf(PlayerColor.BLUE, PlayerColor.GREEN) else listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN)
            else -> listOf(PlayerColor.BLUE, PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
        }
        var created = LudoRules.newGame(
            players = activeColors,
            humanPlayerCount = if (vsComputer) 1 else effectiveCount,
        )
        if (oneTokenOut || selectedMode == "QUICK") {
            val updatedPositions = created.tokenPositions.map { tokens ->
                tokens.mapIndexed { idx, pos -> if (idx == 0) 0 else pos }
            }
            created = created.copy(tokenPositions = updatedPositions)
        }
        game = created
        step = LobbyStep.PLAYING
    }

    if (step == LobbyStep.PLAYING) {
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
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(RoyalBlueTop, RoyalBlueMid, RoyalBlueDark)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLobbyDiceWallpaper()
            }

            LudoHomeLobby(
                onSelectMode = { isBot, defaultMode ->
                    vsComputer = isBot
                    if (defaultMode != null) selectedMode = defaultMode
                    step = LobbyStep.MODE_SELECT
                }
            )

            if (step == LobbyStep.MODE_SELECT) {
                SelectGameModeOverlay(
                    selectedTokenStyle = selectedTokenStyle,
                    onTokenStyleChange = { selectedTokenStyle = it },
                    selectedMode = selectedMode,
                    onModeChange = { selectedMode = it },
                    onNext = { step = LobbyStep.COLOR_NAME },
                    onBack = { step = LobbyStep.HOME }
                )
            } else if (step == LobbyStep.COLOR_NAME) {
                ChooseColorAndNameOverlay(
                    useBlueGreenPair = useBlueGreenPair,
                    onPairChange = { useBlueGreenPair = it },
                    player1Name = player1Name,
                    onPlayer1NameChange = { player1Name = it },
                    player2Name = player2Name,
                    onPlayer2NameChange = { player2Name = it },
                    player3Name = player3Name,
                    onPlayer3NameChange = { player3Name = it },
                    player4Name = player4Name,
                    onPlayer4NameChange = { player4Name = it },
                    playerCount = playerCount,
                    onPlayerCountChange = { playerCount = it },
                    onPlayNormal = { startMatch(false) },
                    onPlayOneTokenOut = { startMatch(true) },
                    onBack = { step = LobbyStep.MODE_SELECT }
                )
            }
        }
    }
}

@Composable
private fun LudoHomeLobby(onSelectMode: (vsComputer: Boolean, defaultMode: String?) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Bar with Avatar, Settings, Mail, 162 Gems, 12,600 Coins, Cart
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF0A2244), Color(0xFF133A6E))))
                    .border(1.5.dp, GoldMid)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .border(2.dp, GoldBright, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("😎", fontSize = 18.sp)
                    }
                    HeaderIconCircle("⚙️")
                    HeaderIconCircle("✉️")
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopCurrencyCounter(icon = "💎", amount = "162")
                    TopCurrencyCounter(icon = "🪙", amount = "12,600")
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF16A34A))
                            .border(1.dp, GoldBright, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🛒", fontSize = 13.sp)
                    }
                }
            }

            // Sub-header badges (₹25 Only, KING Free Dice, K badge, LIVE, FREE chest, Spin)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("₹25", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text("Only", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("KING", color = Color(0xFFEF4444), fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Free Dice", color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }
                    SideRoundBadge(topText = "👑", mainText = "K", subText = "")
                    SideRoundBadge(topText = "LUDO", mainText = "▶", subText = "LIVE")
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SideRoundBadge(topText = "🎁", mainText = "FREE", subText = "")
                    SideRoundBadge(topText = "🎯", mainText = "SPIN", subText = "")
                }
            }
        }

        // Centerpiece LUDO KING Logo + 3D Board + 4 Pawns Illustration
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = (-8).dp)
        ) {
            Box(contentAlignment = Alignment.TopStart) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    LogoLetterOrb("L", Color(0xFF1C8ADB))
                    LogoLetterOrb("U", Color(0xFFE52521))
                    LogoLetterOrb("D", Color(0xFF149447))
                    LogoLetterOrb("O", Color(0xFFFCD116))
                }
                // Crown tilted over "L"
                Canvas(
                    modifier = Modifier
                        .size(width = 58.dp, height = 34.dp)
                        .offset(x = (-10).dp, y = (-2).dp)
                        .rotate(-18f)
                ) {
                    drawLobbyCrown()
                }
                Text(
                    text = "KING",
                    color = GoldBright,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = 2.dp)
                )
            }

            // 3D Isometric Board & 4 Colored Pawns Illustration
            Canvas(
                modifier = Modifier
                    .width(240.dp)
                    .height(82.dp)
            ) {
                drawCenterpieceBoardAndPawns()
            }
        }

        // 5 Gold Mode Cards (ONLINE, TEAM UP, FRIENDS on row 1; COMPUTER, PASS N PLAY on row 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LudoKingModeCard(
                    title = "ONLINE",
                    icon = "🌐",
                    playersText = "Players: 237,975",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(true, "Classic") }
                )
                LudoKingModeCard(
                    title = "TEAM UP",
                    icon = "⚔️",
                    playersText = "Players: 4,280",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(false, "Team Up") }
                )
                LudoKingModeCard(
                    title = "FRIENDS",
                    icon = "❤️",
                    playersText = "Players: 23,148",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(false, "Classic") }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LudoKingModeCard(
                    title = "COMPUTER",
                    icon = "🆚",
                    playersText = null,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(true, "Classic") }
                )
                LudoKingModeCard(
                    title = "PASS N PLAY",
                    icon = "👥",
                    playersText = null,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectMode(false, "Classic") }
                )
            }
        }

        // Tournament + Season 28 Claim + Bottom Navigation Bar
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniRoundIcon(symbol = "🎲")
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👑", fontSize = 16.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))))
                            .border(2.dp, GoldBright, RoundedCornerShape(10.dp))
                            .clickable { onSelectMode(true, "Classic") }
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "TOURNAMENT",
                            color = GoldBright,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }
                MiniRoundIcon(symbol = "🐍")
            }

            // SEASON 28 CLAIM Banner
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(GoldDark, GoldBright, GoldDark)))
                    .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                    .clickable { onSelectMode(true, "Classic") }
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF6B21A8))
                        .border(1.5.dp, GoldBright, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SEASON", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Text("28", color = GoldBright, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text(
                    "CLAIM",
                    color = Color(0xFF7C2D12),
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }

            // Bottom Navigation Bar (HOME, EVENT, ADDA, INVENTORY, SOCIAL)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A2344))
                    .border(1.dp, Color(0xFF2563EB)),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabItem(icon = "🏠", label = "HOME", selected = true)
                BottomTabItem(icon = "📅", label = "EVENT", selected = false)
                BottomTabItem(icon = "🎙️", label = "ADDA", selected = false, badge = "NEW")
                BottomTabItem(icon = "🎲", label = "INVENTORY", selected = false)
                BottomTabItem(icon = "💬", label = "SOCIAL", selected = false)
            }
        }
    }
}

@Composable
private fun SelectGameModeOverlay(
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
            .background(Color.Black.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // SELECT THEME Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF1E40AF), Color(0xFF2563EB))))
                        .border(2.dp, GoldBright, RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text("SELECT THEME", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }

                Spacer(Modifier.height(6.dp))

                // SELECT TOKEN Band (Full width royal blue panel with gold top/bottom border)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A2E66), Color(0xFF144A9C), Color(0xFF0A2E66))))
                        .border(2.dp, GoldBright)
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("SELECT TOKEN", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◀", color = GoldBright, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        val tokenItems = listOf("PIN", "COIN", "HAMMER", "TORNADO", "HERO")
                        tokenItems.forEachIndexed { idx, kind ->
                            val isSelected = selectedTokenStyle == idx
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { onTokenStyleChange(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (kind == "PIN") {
                                    Canvas(modifier = Modifier.size(30.dp, 38.dp)) {
                                        drawLobbyPinIcon(Color(0xFF1C8ADB))
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1E3A8A))
                                            .border(1.5.dp, Color(0xFF60A5FA), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (kind) {
                                                "COIN" -> "🪙"
                                                "HAMMER" -> "🔨"
                                                "TORNADO" -> "🌪️"
                                                else -> "🎭"
                                            },
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF1E3A8A))
                                            .border(1.dp, GoldBright, RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("✓", color = GoldBright, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                    }
                                } else if (idx >= 2) {
                                    Text(
                                        "🔒",
                                        fontSize = 11.sp,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                }
                            }
                        }
                        Text("▶", color = GoldBright, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // SELECT GAME Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A2E66), Color(0xFF134896), Color(0xFF08224A))))
                        .border(2.dp, GoldBright)
                        .padding(vertical = 14.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SELECT GAME", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 17.sp)
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, GoldBright, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("?", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }

                    GameModeOptionRow(
                        iconLabel = "👥vs👥",
                        topSub = null,
                        title = "Classic",
                        selected = selectedMode == "Classic",
                        pillBrush = Brush.horizontalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))),
                        onClick = { onModeChange("Classic") }
                    )

                    GameModeOptionRow(
                        iconLabel = "2 vs 2",
                        topSub = "Classic",
                        title = "Team Up",
                        selected = selectedMode == "Team Up",
                        pillBrush = Brush.horizontalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))),
                        onClick = { onModeChange("Team Up") }
                    )

                    GameModeOptionRow(
                        iconLabel = "⏱️",
                        topSub = null,
                        title = "QUICK",
                        selected = selectedMode == "QUICK",
                        pillBrush = Brush.horizontalGradient(listOf(Color(0xFF15803D), Color(0xFF22C55E))),
                        onClick = { onModeChange("QUICK") }
                    )

                    Spacer(Modifier.height(4.dp))

                    // Glowing Next Button
                    LudoKingPillButton(
                        mainText = "Next",
                        subText = null,
                        onClick = onNext
                    )
                }
            }

            // Bottom Left Round Gold Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                GoldRoundBackButton(onClick = onBack)
            }
        }
    }
}

@Composable
private fun ChooseColorAndNameOverlay(
    useBlueGreenPair: Boolean,
    onPairChange: (Boolean) -> Unit,
    player1Name: String,
    onPlayer1NameChange: (String) -> Unit,
    player2Name: String,
    onPlayer2NameChange: (String) -> Unit,
    player3Name: String,
    onPlayer3NameChange: (String) -> Unit,
    player4Name: String,
    onPlayer4NameChange: (String) -> Unit,
    playerCount: Int,
    onPlayerCountChange: (Int) -> Unit,
    onPlayNormal: () -> Unit,
    onPlayOneTokenOut: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Load Saved Games Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF1E40AF), Color(0xFF2563EB))))
                        .border(2.dp, GoldBright, RoundedCornerShape(18.dp))
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text("Load Saved Games", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }

                Spacer(Modifier.height(8.dp))

                // Main Royal Blue CHOOSE COLOR AND NAME Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A2E66), Color(0xFF144A9C), Color(0xFF08224A))))
                        .border(2.dp, GoldBright)
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "CHOOSE COLOR AND NAME",
                        color = GoldBright,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )

                    if (playerCount == 2) {
                        // Pair 1: Blue & Green
                        ColorPairBand(
                            selected = useBlueGreenPair,
                            pinColor1 = Color(0xFF1C8ADB),
                            pinColor2 = Color(0xFF149447),
                            name1 = player1Name,
                            onName1Change = onPlayer1NameChange,
                            name2 = player2Name,
                            onName2Change = onPlayer2NameChange,
                            onSelect = { onPairChange(true) }
                        )

                        // Pair 2: Red & Yellow
                        ColorPairBand(
                            selected = !useBlueGreenPair,
                            pinColor1 = Color(0xFFE52521),
                            pinColor2 = Color(0xFFFCD116),
                            name1 = if (!useBlueGreenPair) player1Name else "Player 1",
                            onName1Change = onPlayer1NameChange,
                            name2 = if (!useBlueGreenPair) player2Name else "Player 2",
                            onName2Change = onPlayer2NameChange,
                            onSelect = { onPairChange(false) }
                        )
                    } else {
                        // 3P or 4P individual name inputs
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1D4ED8).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerInputRow(Color(0xFF1C8ADB), player1Name, onPlayer1NameChange, true)
                            PlayerInputRow(Color(0xFFE52521), player2Name, onPlayer2NameChange, true)
                            PlayerInputRow(Color(0xFF149447), player3Name, onPlayer3NameChange, true)
                            if (playerCount >= 4) {
                                PlayerInputRow(Color(0xFFFCD116), player4Name, onPlayer4NameChange, true)
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // 2P, 3P, 4P, 5P, 6P Gold Circle Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(2, 3, 4, 5, 6).forEach { count ->
                            val isSelected = playerCount == count
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .shadow(if (isSelected) 8.dp else 2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1E3A8A)))
                                        else Brush.verticalGradient(listOf(Color(0xFF0F294A), Color(0xFF091B34)))
                                    )
                                    .border(
                                        width = if (isSelected) 3.dp else 1.5.dp,
                                        color = if (isSelected) GoldBright else GoldDark,
                                        shape = CircleShape
                                    )
                                    .clickable { onPlayerCountChange(count.coerceAtMost(4)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${count}P",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Play Button
                LudoKingPillButton(
                    mainText = "Play",
                    subText = null,
                    onClick = onPlayNormal
                )

                Spacer(Modifier.height(10.dp))

                // Play - One Token Out - Button
                LudoKingPillButton(
                    mainText = "Play",
                    subText = "- One Token Out -",
                    onClick = onPlayOneTokenOut
                )
            }

            // Bottom Left Round Gold Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                GoldRoundBackButton(onClick = onBack)
            }
        }
    }
}

@Composable
private fun ColorPairBand(
    selected: Boolean,
    pinColor1: Color,
    pinColor2: Color,
    name1: String,
    onName1Change: (String) -> Unit,
    name2: String,
    onName2Change: (String) -> Unit,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF1D4ED8).copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Green Check Circle
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF22C55E) else Color.Transparent)
                .border(2.5.dp, if (selected) Color.White else Color(0xFF22C55E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Text("✓", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlayerInputRow(pinColor1, name1, onName1Change, selected)
            PlayerInputRow(pinColor2, name2, onName2Change, selected)
        }
    }
}

@Composable
private fun PlayerInputRow(
    pinColor: Color,
    name: String,
    onNameChange: (String) -> Unit,
    enabled: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(20.dp, 26.dp)) {
            drawLobbyPinIcon(pinColor)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (enabled) Color.White else Color(0xFF94A3B8))
                .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = name,
                onValueChange = onNameChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                cursorBrush = SolidColor(Color(0xFF1D4ED8)),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("🎲", fontSize = 18.sp)
    }
}

@Composable
private fun GameModeOptionRow(
    iconLabel: String,
    topSub: String?,
    title: String,
    selected: Boolean,
    pillBrush: Brush,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Square Mode Icon Box
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1E40AF), Color(0xFF0F294A))))
                .border(2.dp, GoldBright, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(iconLabel, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }

        // Right Pill with Gold Radio Ring
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(pillBrush)
                .border(2.5.dp, GoldBright, RoundedCornerShape(24.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A2540))
                    .border(2.dp, GoldBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Text("✓", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (topSub != null) {
                    Text(topSub, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Composable
private fun LudoKingPillButton(
    mainText: String,
    subText: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(190.dp)
            .shadow(10.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF1E3A8A))))
            .border(3.dp, GoldBright, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(vertical = if (subText == null) 10.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(mainText, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
        if (subText != null) {
            Text(subText, color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun GoldRoundBackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(GoldBright, GoldMid)))
            .border(2.5.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E3A8A)),
            contentAlignment = Alignment.Center
        ) {
            Text("↩", color = GoldBright, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}

@Composable
private fun HeaderIconCircle(symbol: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(0xFF1E40AF))
            .border(1.dp, Color(0xFF60A5FA), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontSize = 13.sp)
    }
}

@Composable
private fun TopCurrencyCounter(icon: String, amount: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF071936))
            .border(1.dp, Color(0xFF2563EB), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(icon, fontSize = 12.sp)
        Text(amount, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF22C55E)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Color.White, fontWeight = FontWeight.Black, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SideRoundBadge(topText: String, mainText: String, subText: String) {
    Column(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))))
            .border(1.5.dp, GoldBright, CircleShape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (topText.isNotEmpty()) Text(topText, fontSize = 9.sp, color = GoldBright, fontWeight = FontWeight.Bold)
        Text(mainText, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Black)
        if (subText.isNotEmpty()) Text(subText, fontSize = 7.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.Black)
    }
}

@Composable
private fun MiniRoundIcon(symbol: String) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1E40AF), Color(0xFF0F294A))))
            .border(2.dp, GoldBright, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontSize = 20.sp)
    }
}

@Composable
private fun LogoLetterOrb(letter: String, color: Color) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .border(3.dp, GoldMid, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = color, fontWeight = FontWeight.Black, fontSize = 23.sp)
    }
}

@Composable
private fun LudoKingModeCard(
    title: String,
    icon: String,
    playersText: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))))
                .border(2.dp, Color(0xFFFEF08A), RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 28.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = Color(0xFF1E293B),
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
        if (playersText != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = "● $playersText",
                color = Color(0xFF86EFAC),
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BottomTabItem(icon: String, label: String, selected: Boolean, badge: String? = null) {
    Column(
        modifier = Modifier
            .background(if (selected) Color(0xFF2563EB) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Text(icon, fontSize = 18.sp)
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .offset(x = (-10).dp, y = (-2).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFDC2626))
                        .padding(horizontal = 3.dp)
                ) {
                    Text(badge, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFCBD5E1),
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp
        )
    }
}

private fun DrawScope.drawLobbyDiceWallpaper() {
    val tile = size.width / 2.6f
    rotate(degrees = -28f, pivot = center) {
        for (c in 0..6) {
            for (r in 0..10) {
                val x = -tile * 1.5f + c * tile
                val y = -tile * 2.0f + r * tile
                val tint = if ((c + r) % 2 == 0) Color(0xFF2B7BBB) else Color(0xFF1A5B96)
                drawRect(tint.copy(alpha = 0.25f), Offset(x, y), Size(tile * 0.94f, tile * 0.94f))
                drawRect(Color.White.copy(alpha = 0.06f), Offset(x, y), Size(tile * 0.94f, tile * 0.94f), style = Stroke(3f))
            }
        }
    }
}

private fun DrawScope.drawLobbyCrown() {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.12f, h * 0.9f)
        lineTo(w * 0.05f, h * 0.25f)
        lineTo(w * 0.32f, h * 0.55f)
        lineTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.68f, h * 0.55f)
        lineTo(w * 0.95f, h * 0.25f)
        lineTo(w * 0.88f, h * 0.9f)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFF066), Color(0xFFD97706))))
    drawPath(path, Color(0xFF78350F), style = Stroke(width = 3f))
}

private fun DrawScope.drawCenterpieceBoardAndPawns() {
    val w = size.width
    val h = size.height
    val boardPath = Path().apply {
        moveTo(w * 0.28f, h * 0.28f)
        lineTo(w * 0.72f, h * 0.28f)
        lineTo(w * 0.84f, h * 0.76f)
        lineTo(w * 0.16f, h * 0.76f)
        close()
    }
    drawPath(boardPath, Color.White)
    drawPath(boardPath, Color(0xFF1E3A8A), style = Stroke(width = 4f))

    // 4 Colored Quadrants on Perspective Board
    drawRect(Color(0xFFE52521), Offset(w * 0.30f, h * 0.31f), Size(w * 0.15f, h * 0.16f))
    drawRect(Color(0xFF149447), Offset(w * 0.55f, h * 0.31f), Size(w * 0.15f, h * 0.16f))
    drawRect(Color(0xFF1C8ADB), Offset(w * 0.22f, h * 0.54f), Size(w * 0.21f, h * 0.19f))
    drawRect(Color(0xFFFCD116), Offset(w * 0.57f, h * 0.54f), Size(w * 0.21f, h * 0.19f))

    // Center White Dice
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.43f, h * 0.22f),
        size = Size(w * 0.14f, h * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(w * 0.43f, h * 0.22f),
        size = Size(w * 0.14f, h * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
        style = Stroke(width = 3f)
    )
    drawCircle(Color(0xFF1E293B), 4f, Offset(w * 0.47f, h * 0.32f))
    drawCircle(Color(0xFF1E293B), 4f, Offset(w * 0.53f, h * 0.32f))
    drawCircle(Color(0xFF1E293B), 4f, Offset(w * 0.50f, h * 0.39f))
    drawCircle(Color(0xFF1E293B), 4f, Offset(w * 0.47f, h * 0.46f))
    drawCircle(Color(0xFF1E293B), 4f, Offset(w * 0.53f, h * 0.46f))

    // 4 Classic 3D Pawns (Red back-left, Green back-right, Blue front-left, Yellow front-right)
    drawClassicPawn(Offset(w * 0.26f, h * 0.36f), h * 0.32f, Color(0xFFE52521))
    drawClassicPawn(Offset(w * 0.74f, h * 0.36f), h * 0.32f, Color(0xFF149447))
    drawClassicPawn(Offset(w * 0.14f, h * 0.66f), h * 0.46f, Color(0xFF1C8ADB))
    drawClassicPawn(Offset(w * 0.86f, h * 0.66f), h * 0.46f, Color(0xFFFCD116))
}

private fun DrawScope.drawClassicPawn(baseCenter: Offset, height: Float, color: Color) {
    val body = Path().apply {
        moveTo(baseCenter.x - height * 0.34f, baseCenter.y + height * 0.32f)
        quadraticTo(baseCenter.x, baseCenter.y + height * 0.42f, baseCenter.x + height * 0.34f, baseCenter.y + height * 0.32f)
        lineTo(baseCenter.x + height * 0.14f, baseCenter.y - height * 0.24f)
        lineTo(baseCenter.x - height * 0.14f, baseCenter.y - height * 0.24f)
        close()
    }
    drawPath(body, color)
    drawPath(body, Color(0xFF0F172A), style = Stroke(width = 2.5f))
    drawCircle(color, height * 0.22f, Offset(baseCenter.x, baseCenter.y - height * 0.36f))
    drawCircle(Color(0xFF0F172A), height * 0.22f, Offset(baseCenter.x, baseCenter.y - height * 0.36f), style = Stroke(width = 2.5f))
    drawCircle(Color.White.copy(alpha = 0.55f), height * 0.06f, Offset(baseCenter.x - height * 0.07f, baseCenter.y - height * 0.42f))
}

private fun DrawScope.drawLobbyPinIcon(color: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val headR = w * 0.38f
    val headCy = h * 0.36f
    val tipY = h * 0.94f
    val pinPath = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx - headR * 1.18f, headCy + headR * 0.82f, cx - headR * 1.06f, headCy - headR * 0.20f, cx, headCy - headR)
        cubicTo(cx + headR * 1.06f, headCy - headR * 0.20f, cx + headR * 1.18f, headCy + headR * 0.82f, cx, tipY)
        close()
    }
    drawPath(pinPath, Color.White)
    drawPath(pinPath, Color(0xFF1E293B), style = Stroke(width = 2f))
    drawCircle(color, headR * 0.65f, Offset(cx, headCy))
}
