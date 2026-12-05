package com.premium.ludo.game

enum class PlayerColor(
    val label: String,
    val startOffset: Int,
    val argb: Long,
) {
    RED("Ruby", 0, 0xFFE85D4A),
    GREEN("Jade", 13, 0xFF39A879),
    YELLOW("Sunshine", 26, 0xFFF2B93B),
    BLUE("Ocean", 39, 0xFF4F83D1),
}

data class LudoGameState(
    val players: List<PlayerColor>,
    val tokenPositions: List<List<Int>>,
    val humanPlayerCount: Int = players.size,
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val winner: PlayerColor? = null,
) {
    val currentPlayer: PlayerColor
        get() = players[currentPlayerIndex]
}

object LudoRules {
    const val TOKENS_PER_PLAYER = 4
    const val FINISHED_POSITION = 57
    private const val LAST_TRACK_POSITION = 51
    val safeCells = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    fun newGame(players: List<PlayerColor>, humanPlayerCount: Int = players.size): LudoGameState {
        require(players.size in 2..4) { "A Ludo game needs 2 to 4 players." }
        require(players.distinct().size == players.size) { "Players must have distinct colors." }
        require(humanPlayerCount in 1..players.size) { "There must be at least one human player." }
        return LudoGameState(
            players = players.toList(),
            tokenPositions = players.map { List(TOKENS_PER_PLAYER) { -1 } },
            humanPlayerCount = humanPlayerCount,
        )
    }

    fun legalMoves(state: LudoGameState): List<Int> {
        val dice = state.diceValue ?: return emptyList()
        if (state.winner != null) return emptyList()
        return state.tokenPositions[state.currentPlayerIndex]
            .indices
            .filter { tokenIndex ->
                val position = state.tokenPositions[state.currentPlayerIndex][tokenIndex]
                if (position == -1) dice == 6 else position + dice <= FINISHED_POSITION
            }
    }

    fun roll(state: LudoGameState, dice: Int): LudoGameState {
        require(dice in 1..6) { "A die roll must be between 1 and 6." }
        require(state.diceValue == null) { "Move the selected token before rolling again." }
        require(state.winner == null) { "The game has already ended." }

        val sixes = if (dice == 6) state.consecutiveSixes + 1 else 0
        if (sixes == 3) return advanceTurn(state.copy(consecutiveSixes = 0))

        val rolled = state.copy(diceValue = dice, consecutiveSixes = sixes)
        if (legalMoves(rolled).isNotEmpty()) return rolled
        return if (dice == 6) rolled.copy(diceValue = null) else advanceTurn(rolled.copy(diceValue = null))
    }

    fun moveToken(state: LudoGameState, tokenIndex: Int): LudoGameState {
        require(tokenIndex in legalMoves(state)) { "That token cannot be moved with the current roll." }
        val dice = checkNotNull(state.diceValue)
        val playerIndex = state.currentPlayerIndex
        val player = state.currentPlayer
        val oldPosition = state.tokenPositions[playerIndex][tokenIndex]
        val newPosition = if (oldPosition == -1) 0 else oldPosition + dice
        val tokenPositions = state.tokenPositions.map { it.toMutableList() }.toMutableList()
        tokenPositions[playerIndex][tokenIndex] = newPosition

        var capturedAny = false
        if (newPosition in 0..LAST_TRACK_POSITION) {
            val landingCell = (player.startOffset + newPosition) % 52
            if (landingCell !in safeCells) {
                state.players.forEachIndexed { opponentIndex, opponent ->
                    if (opponentIndex != playerIndex) {
                        tokenPositions[opponentIndex].indices.forEach { opponentToken ->
                            val opponentPosition = tokenPositions[opponentIndex][opponentToken]
                            if (
                                opponentPosition in 0..LAST_TRACK_POSITION &&
                                (opponent.startOffset + opponentPosition) % 52 == landingCell
                            ) {
                                tokenPositions[opponentIndex][opponentToken] = -1
                                capturedAny = true
                            }
                        }
                    }
                }
            }
        }

        val reachedHome = oldPosition < FINISHED_POSITION && newPosition == FINISHED_POSITION
        val won = tokenPositions[playerIndex].all { it == FINISHED_POSITION }
        val moved = state.copy(
            tokenPositions = tokenPositions.map { it.toList() },
            diceValue = null,
            winner = if (won) player else null,
        )
        val earnsBonusTurn = won || dice == 6 || capturedAny || reachedHome
        return if (earnsBonusTurn) moved else advanceTurn(moved)
    }

    private fun advanceTurn(state: LudoGameState): LudoGameState = state.copy(
        currentPlayerIndex = (state.currentPlayerIndex + 1) % state.players.size,
        diceValue = null,
        consecutiveSixes = 0,
    )
}
