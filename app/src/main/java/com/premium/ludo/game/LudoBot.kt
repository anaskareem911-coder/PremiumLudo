package com.premium.ludo.game

object LudoBot {
    fun chooseMove(state: LudoGameState): Int {
        val player = state.currentPlayer
        val dice = checkNotNull(state.diceValue)
        return LudoRules.legalMoves(state).maxByOrNull { tokenIndex ->
            val position = state.tokenPositions[state.currentPlayerIndex][tokenIndex]
            val destination = if (position == -1) 0 else position + dice
            var score = when {
                destination == LudoRules.FINISHED_POSITION -> 1_000
                position == -1 -> 40
                destination >= 52 -> 45 + destination
                else -> destination.toDouble().toInt()
            }

            if (destination in 0..51) {
                val globalDestination = (player.startOffset + destination) % 52
                if (state.players.indices.any { opponentIndex ->
                        opponentIndex != state.currentPlayerIndex &&
                            state.tokenPositions[opponentIndex].any { enemy ->
                                enemy in 0..51 &&
                                    (state.players[opponentIndex].startOffset + enemy) % 52 == globalDestination
                            }
                    }
                ) {
                    score += 150
                }
                if (globalDestination !in setOf(0, 8, 13, 21, 26, 34, 39, 47)) {
                    val threatened = state.players.indices.any { opponentIndex ->
                        opponentIndex != state.currentPlayerIndex &&
                            state.tokenPositions[opponentIndex].any { enemy ->
                                if (enemy !in 0..51) {
                                    false
                                } else {
                                    val enemyGlobal =
                                        (state.players[opponentIndex].startOffset + enemy) % 52
                                    (globalDestination - enemyGlobal + 52) % 52 in 1..6
                                }
                            }
                    }
                    if (threatened) score -= 18
                }
            }
            score
        } ?: error("The bot was asked to move without a legal move.")
    }
}
