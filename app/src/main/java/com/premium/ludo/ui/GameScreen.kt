package com.premium.ludo.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.premium.ludo.game.LudoBot
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    state: LudoGameState,
    onRoll: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onNewGame: () -> Unit,
) {
    val activePlayer = state.currentPlayer
    val activeColor = Color(activePlayer.argb)
    val legalMoves = LudoRules.legalMoves(state)
    val isFinished = state.winner != null
    val isBotTurn = state.currentPlayerIndex >= state.humanPlayerCount && !isFinished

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
                onRoll(Random.nextInt(1, 7))
            } else if (legalMoves.isNotEmpty()) {
                delay(450)
                onMove(LudoBot.chooseMove(state))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F2))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("PREMIUM LUDO", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9B8178))
                Text("Game night", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(onClick = onNewGame) {
                Text("New game")
            }
        }

        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (isFinished) Color(0xFFF2B93B) else activeColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            isFinished -> "${state.winner?.label} wins!"
                            isBotTurn -> "${activePlayer.label} - AI turn"
                            else -> "${activePlayer.label}'s turn"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (isFinished) "All four tokens made it home." else turnHint(state, isBotTurn),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF877873),
                    )
                }
                Text(
                    "${state.tokenPositions[state.currentPlayerIndex].count { it == LudoRules.FINISHED_POSITION }}/4",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = activeColor,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        GameBoard(
            state = state,
            onMove = onMove,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.size(66.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        state.diceValue?.toString() ?: "-",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Button(
                onClick = { onRoll(Random.nextInt(1, 7)) },
                enabled = !isFinished && !isBotTurn && state.diceValue == null,
                modifier = Modifier.weight(1f).height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = activeColor),
            ) {
                Text(
                    when {
                        isFinished -> "Game over"
                        isBotTurn -> "Bot is thinking..."
                        state.diceValue == null -> "Roll the dice"
                        else -> "Choose a token"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Roll a 6 to bring a token onto the board - exact roll to finish",
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9B8178),
            textAlign = TextAlign.Center,
        )
    }
}

private fun turnHint(state: LudoGameState, isBotTurn: Boolean): String = when {
    isBotTurn -> "The bot is choosing its move."
    state.diceValue != null -> "Tap a highlighted token to move."
    state.consecutiveSixes == 1 -> "Six! Roll again."
    state.consecutiveSixes == 2 -> "One more six in a row ends your turn."
    else -> "Roll a 6 to bring a token out."
}
