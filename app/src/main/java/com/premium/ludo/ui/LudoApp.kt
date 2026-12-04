package com.premium.ludo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import com.premium.ludo.game.PlayerColor

@Composable
fun LudoApp() {
    var game by remember { mutableStateOf<LudoGameState?>(null) }
    val currentGame = game

    if (currentGame == null) {
        GameSetupScreen(onStart = { playerCount, useBots ->
            game = LudoRules.newGame(
                players = PlayerColor.entries.take(playerCount),
                humanPlayerCount = if (useBots) 1 else playerCount,
            )
        })
    } else {
        GameScreen(
            state = currentGame,
            onRoll = { dice -> game = LudoRules.roll(currentGame, dice) },
            onMove = { token -> game = LudoRules.moveToken(currentGame, token) },
            onNewGame = { game = null },
        )
    }
}
