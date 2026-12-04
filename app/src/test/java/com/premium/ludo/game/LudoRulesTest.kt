package com.premium.ludo.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoRulesTest {
    @Test
    fun onlySixCanBringATokenOut() {
        val initial = LudoRules.newGame(listOf(PlayerColor.RED, PlayerColor.GREEN))
        val rolled = LudoRules.roll(initial, 5)

        assertEquals(1, rolled.currentPlayerIndex)
        assertTrue(LudoRules.legalMoves(rolled).isEmpty())
    }

    @Test
    fun aSixBringsATokenOutAndKeepsTheTurn() {
        val initial = LudoRules.newGame(listOf(PlayerColor.RED, PlayerColor.GREEN))
        val rolled = LudoRules.roll(initial, 6)
        val moved = LudoRules.moveToken(rolled, 0)

        assertEquals(0, moved.tokenPositions[0][0])
        assertEquals(0, moved.currentPlayerIndex)
    }

    @Test
    fun landingOnAnUnprotectedOpponentCapturesIt() {
        val state = LudoGameState(
            players = listOf(PlayerColor.RED, PlayerColor.GREEN),
            tokenPositions = listOf(listOf(14, -1, -1, -1), listOf(2, -1, -1, -1)),
            diceValue = 1,
        )

        val moved = LudoRules.moveToken(state, 0)

        assertEquals(15, moved.tokenPositions[0][0])
        assertEquals(-1, moved.tokenPositions[1][0])
    }

    @Test
    fun landingOnAPlayerStartCellDoesNotCapture() {
        val state = LudoGameState(
            players = listOf(PlayerColor.RED, PlayerColor.GREEN),
            tokenPositions = listOf(listOf(-1, -1, -1, -1), listOf(39, -1, -1, -1)),
            diceValue = 6,
        )

        val moved = LudoRules.moveToken(state, 0)

        assertEquals(39, moved.tokenPositions[1][0])
    }

    @Test
    fun aThirdConsecutiveSixPassesTheTurn() {
        var state = LudoRules.newGame(listOf(PlayerColor.RED, PlayerColor.GREEN))
        repeat(2) {
            state = LudoRules.roll(state, 6)
            state = LudoRules.moveToken(state, 0)
        }

        state = LudoRules.roll(state, 6)

        assertEquals(1, state.currentPlayerIndex)
        assertNull(state.diceValue)
        assertEquals(0, state.consecutiveSixes)
    }

    @Test
    fun tokensNeedAnExactRollToFinish() {
        val state = LudoGameState(
            players = listOf(PlayerColor.RED, PlayerColor.GREEN),
            tokenPositions = listOf(listOf(56, -1, -1, -1), listOf(-1, -1, -1, -1)),
            diceValue = 2,
        )

        assertTrue(LudoRules.legalMoves(state).isEmpty())
    }

    @Test
    fun botPrioritizesFinishingAWinningToken() {
        val state = LudoGameState(
            players = listOf(PlayerColor.RED, PlayerColor.GREEN),
            tokenPositions = listOf(listOf(56, 20, -1, -1), listOf(-1, -1, -1, -1)),
            diceValue = 1,
        )

        assertEquals(0, LudoBot.chooseMove(state))
    }
}
