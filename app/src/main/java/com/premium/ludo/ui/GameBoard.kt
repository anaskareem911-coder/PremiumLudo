package com.premium.ludo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.premium.ludo.game.LudoGameState
import com.premium.ludo.game.LudoRules
import com.premium.ludo.game.PlayerColor

private val track = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6,
    0 to 7, 0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8,
    6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9,
    9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6,
    8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0, 7 to 0, 6 to 0,
)

private val homeLanes = mapOf(
    PlayerColor.RED to listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
    PlayerColor.GREEN to listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
    PlayerColor.YELLOW to listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9),
    PlayerColor.BLUE to listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
)

private val homeCells = mapOf(
    PlayerColor.RED to listOf(2 to 2, 4 to 2, 2 to 4, 4 to 4),
    PlayerColor.GREEN to listOf(10 to 2, 12 to 2, 10 to 4, 12 to 4),
    PlayerColor.YELLOW to listOf(10 to 10, 12 to 10, 10 to 12, 12 to 12),
    PlayerColor.BLUE to listOf(2 to 10, 4 to 10, 2 to 12, 4 to 12),
)

@Composable
fun GameBoard(
    state: LudoGameState,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val legalMoves = LudoRules.legalMoves(state)
    BoxWithConstraints(modifier = modifier) {
        val cellSize = maxWidth / 15f
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBoard()
        }

        state.players.forEachIndexed { playerIndex, player ->
            val positions = state.tokenPositions.getOrNull(playerIndex) ?: List(4) { -1 }
            positions.forEachIndexed { tokenIndex, progress ->
                val coordinate = when {
                    progress < 0 -> homeCells.getValue(player)[tokenIndex]
                    progress < 51 -> track[(player.startOffset + progress) % track.size]
                    progress < LudoRules.FINISHED_POSITION -> homeLanes.getValue(player)[progress - 51]
                    else -> 7 to 7
                }
                val selectable = playerIndex == state.currentPlayerIndex && tokenIndex in legalMoves
                val stackShift = (tokenIndex * 1.5f).dp
                Box(
                    modifier = Modifier
                        .zIndex(if (selectable) 2f else 1f)
                        .offset(
                            x = (cellSize * coordinate.first.toFloat()) + (if (progress >= 0) stackShift else 0.dp),
                            y = (cellSize * coordinate.second.toFloat()) + (if (progress >= 0) stackShift else 0.dp),
                        )
                        .size(cellSize)
                        .padding(2.dp)
                        .shadow(if (selectable) 4.dp else 2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(player.argb))
                        .border(
                            width = if (selectable) 2.5.dp else 1.5.dp,
                            color = if (selectable) Color.Yellow else Color.White,
                            shape = CircleShape,
                        )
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
                    Box(
                        modifier = Modifier
                            .size(cellSize * 0.42f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBoard() {
    val cell = size.width / 15f
    val colors = PlayerColor.entries.associateWith { Color(it.argb) }
    val cellSize = androidx.compose.ui.geometry.Size(cell, cell)
    drawRect(Color(0xFFF4EFE6))

    drawRect(colors.getValue(PlayerColor.RED).copy(alpha = 0.9f), size = androidx.compose.ui.geometry.Size(cell * 6, cell * 6))
    drawRect(colors.getValue(PlayerColor.GREEN).copy(alpha = 0.9f), topLeft = androidx.compose.ui.geometry.Offset(cell * 9, 0f), size = androidx.compose.ui.geometry.Size(cell * 6, cell * 6))
    drawRect(colors.getValue(PlayerColor.BLUE).copy(alpha = 0.9f), topLeft = androidx.compose.ui.geometry.Offset(0f, cell * 9), size = androidx.compose.ui.geometry.Size(cell * 6, cell * 6))
    drawRect(colors.getValue(PlayerColor.YELLOW).copy(alpha = 0.9f), topLeft = androidx.compose.ui.geometry.Offset(cell * 9, cell * 9), size = androidx.compose.ui.geometry.Size(cell * 6, cell * 6))

    homeCells.forEach { (player, cells) ->
        cells.forEach { (x, y) ->
            val center = androidx.compose.ui.geometry.Offset((x + 0.5f) * cell, (y + 0.5f) * cell)
            drawCircle(Color.White.copy(alpha = 0.96f), cell * 0.39f, center)
            drawCircle(
                color = colors.getValue(player).copy(alpha = 0.65f),
                radius = cell * 0.39f,
                center = center,
                style = Stroke(width = cell * 0.045f),
            )
        }
    }

    track.forEachIndexed { index, (x, y) ->
        drawRect(
            color = if (index in setOf(0, 13, 26, 39)) Color(0xFFFFEBA8) else Color.White,
            topLeft = androidx.compose.ui.geometry.Offset(x * cell, y * cell),
            size = cellSize,
        )
        drawRect(
            color = Color(0xFFD0D8CA),
            topLeft = androidx.compose.ui.geometry.Offset(x * cell, y * cell),
            size = cellSize,
            style = Stroke(width = cell * 0.025f),
        )
    }

    homeLanes.forEach { (player, cells) ->
        cells.forEach { (x, y) ->
            drawRect(
                colors.getValue(player).copy(alpha = 0.84f),
                topLeft = androidx.compose.ui.geometry.Offset(x * cell, y * cell),
                size = cellSize,
            )
            drawRect(
                Color.White.copy(alpha = 0.65f),
                topLeft = androidx.compose.ui.geometry.Offset(x * cell, y * cell),
                size = cellSize,
                style = Stroke(width = cell * 0.025f),
            )
        }
    }

    val centerLeft = cell * 6
    val centerTop = cell * 6
    val centerMid = cell * 7.5f
    val centerRight = cell * 9
    val centerBottom = cell * 9

    drawPath(
        Path().apply {
            moveTo(centerLeft, centerTop)
            lineTo(centerMid, centerMid)
            lineTo(centerLeft, centerBottom)
            close()
        },
        colors.getValue(PlayerColor.RED),
    )
    drawPath(
        Path().apply {
            moveTo(centerLeft, centerTop)
            lineTo(centerRight, centerTop)
            lineTo(centerMid, centerMid)
            close()
        },
        colors.getValue(PlayerColor.GREEN),
    )
    drawPath(
        Path().apply {
            moveTo(centerRight, centerTop)
            lineTo(centerRight, centerBottom)
            lineTo(centerMid, centerMid)
            close()
        },
        colors.getValue(PlayerColor.YELLOW),
    )
    drawPath(
        Path().apply {
            moveTo(centerLeft, centerBottom)
            lineTo(centerRight, centerBottom)
            lineTo(centerMid, centerMid)
            close()
        },
        colors.getValue(PlayerColor.BLUE),
    )
}
