package com.alialanbaki.jilka12

import kotlin.random.Random

object JilkaBoardTopology {
    const val NODE_COUNT = 24
    const val INITIAL_HAND = 12

    val coords: Array<Pair<Float, Float>> = run {
        val radii = floatArrayOf(0.39f, 0.265f, 0.14f)
        val c = 0.5f
        val list = Array(NODE_COUNT) { 0.5f to 0.5f }
        for (r in 0..2) {
            val rad = radii[r]
            val base = r * 8
            list[base + 0] = (c - rad) to (c - rad)
            list[base + 1] = c to (c - rad)
            list[base + 2] = (c + rad) to (c - rad)
            list[base + 3] = (c + rad) to c
            list[base + 4] = (c + rad) to (c + rad)
            list[base + 5] = c to (c + rad)
            list[base + 6] = (c - rad) to (c + rad)
            list[base + 7] = (c - rad) to c
        }
        list
    }

    val lines: List<IntArray> = run {
        val all = mutableListOf<IntArray>()
        for (r in 0..2) {
            val b = r * 8
            all.add(intArrayOf(b + 0, b + 1, b + 2))
            all.add(intArrayOf(b + 2, b + 3, b + 4))
            all.add(intArrayOf(b + 4, b + 5, b + 6))
            all.add(intArrayOf(b + 6, b + 7, b + 0))
        }
        for (i in 0..7) {
            all.add(intArrayOf(i, 8 + i, 16 + i))
        }
        all
    }

    val adjacency: Array<IntArray> = Array(NODE_COUNT) { idx ->
        val set = linkedSetOf<Int>()
        for (line in lines) {
            val pos = line.indexOf(idx)
            if (pos != -1) {
                if (pos - 1 >= 0) set.add(line[pos - 1])
                if (pos + 1 < line.size) set.add(line[pos + 1])
            }
        }
        set.toIntArray()
    }
}

enum class TurnPhase {
    PLACE_OR_MOVE,
    REMOVE_STONE,
    GAME_OVER
}

data class GameSnapshot(
    val board: IntArray,
    val hand: IntArray,
    val currentPlayer: Int,
    val phase: TurnPhase,
    val selectedNode: Int?,
    val lastMovedNode: Int?,
    val lastMillLine: IntArray?,
    val lastCapturedNode: Int?,
    val winner: Int?,
    val statusText: String
) {
    fun boardCount(player: Int): Int = board.count { it == player }
    fun totalStones(player: Int): Int = hand[player] + boardCount(player)
}

class JilkaGameEngine {
    private var board = IntArray(JilkaBoardTopology.NODE_COUNT) { 0 }
    private var hand = intArrayOf(0, JilkaBoardTopology.INITIAL_HAND, JilkaBoardTopology.INITIAL_HAND)
    private var currentPlayer = 1
    private var phase = TurnPhase.PLACE_OR_MOVE
    private var selectedNode: Int? = null
    private var lastMovedNode: Int? = null
    private var lastMillLine: IntArray? = null
    private var lastCapturedNode: Int? = null
    private var winner: Int? = null
    private var statusText: String = ""

    init {
        reset()
    }

    fun reset() {
        board = IntArray(JilkaBoardTopology.NODE_COUNT) { 0 }
        hand = intArrayOf(0, JilkaBoardTopology.INITIAL_HAND, JilkaBoardTopology.INITIAL_HAND)
        currentPlayer = 1
        phase = TurnPhase.PLACE_OR_MOVE
        selectedNode = null
        lastMovedNode = null
        lastMillLine = null
        lastCapturedNode = null
        winner = null
        statusText = "دور اللاعب الأحمر — أنزل حجراً من يدك"
    }

    fun snapshot(): GameSnapshot = GameSnapshot(
        board = board.copyOf(),
        hand = hand.copyOf(),
        currentPlayer = currentPlayer,
        phase = phase,
        selectedNode = selectedNode,
        lastMovedNode = lastMovedNode,
        lastMillLine = lastMillLine?.copyOf(),
        lastCapturedNode = lastCapturedNode,
        winner = winner,
        statusText = statusText
    )

    private fun opponentOf(player: Int): Int = if (player == 1) 2 else 1

    private fun playerName(player: Int): String = if (player == 1) "الأحمر" else "الأزرق"

    fun boardCount(player: Int): Int = board.count { it == player }

    fun hasAnyValidMove(player: Int): Boolean {
        if (hand[player] > 0) {
            return board.any { it == 0 }
        }
        val onBoard = boardCount(player)
        if (onBoard <= 0) return false
        if (onBoard == 3) {
            return board.any { it == 0 }
        }
        for (i in board.indices) {
            if (board[i] == player) {
                for (adj in JilkaBoardTopology.adjacency[i]) {
                    if (board[adj] == 0) return true
                }
            }
        }
        return false
    }

    fun getFormedMillLine(nodeIndex: Int, player: Int): IntArray? {
        for (line in JilkaBoardTopology.lines) {
            if (nodeIndex in line && line.all { board[it] == player }) {
                return line
            }
        }
        return null
    }

    fun tapNode(index: Int, actingPlayer: Int = currentPlayer): Pair<Boolean, String> {
        if (phase == TurnPhase.GAME_OVER || actingPlayer != currentPlayer) {
            return false to "none"
        }
        val opp = opponentOf(currentPlayer)

        if (phase == TurnPhase.REMOVE_STONE) {
            if (hand[opp] == 0 && board[index] == opp) {
                board[index] = 0
                lastCapturedNode = index
                lastMillLine = null
                selectedNode = null

                if (checkWinAfterRemoval(opp)) {
                    return true to "win"
                }

                advanceTurnOrKeepIfOpponentTrapped(currentPlayer)
                return true to "capture"
            }
            return false to "none"
        }

        if (hand[currentPlayer] > 0) {
            if (board[index] != 0) return false to "none"

            board[index] = currentPlayer
            hand[currentPlayer] -= 1
            lastMovedNode = index
            lastCapturedNode = null
            selectedNode = null

            val mill = getFormedMillLine(index, currentPlayer)
            if (mill != null) {
                lastMillLine = mill
                return onMillFormed(currentPlayer, opp)
            } else {
                lastMillLine = null
                advanceTurnOrKeepIfOpponentTrapped(currentPlayer)
                return true to "place"
            }
        } else {
            val onBoard = boardCount(currentPlayer)
            if (onBoard <= 0) {
                phase = TurnPhase.GAME_OVER
                winner = opp
                statusText = "انتهى اللعب — فوز اللاعب ${playerName(opp)}"
                return true to "win"
            }

            if (board[index] == currentPlayer) {
                selectedNode = index
                statusText = "تم اختيار حجر (${playerName(currentPlayer)}) — اختر نقطة فارغة"
                return true to "select"
            }

            val sel = selectedNode
            if (sel != null && board[sel] == currentPlayer && board[index] == 0) {
                val canFly = (onBoard == 3)
                val isAdjacent = index in JilkaBoardTopology.adjacency[sel]
                if (!canFly && !isAdjacent) {
                    return false to "none"
                }

                board[sel] = 0
                board[index] = currentPlayer
                selectedNode = null
                lastMovedNode = index
                lastCapturedNode = null

                val mill = getFormedMillLine(index, currentPlayer)
                if (mill != null) {
                    lastMillLine = mill
                    if (canFly) {
                        phase = TurnPhase.GAME_OVER
                        winner = opp
                        statusText = "رصّ اللاعب ${playerName(currentPlayer)} صفاً وهو بـ 3 حجرات — فوز ${playerName(opp)}!"
                        return true to "win"
                    }
                    return onMillFormed(currentPlayer, opp)
                } else {
                    lastMillLine = null
                    advanceTurnOrKeepIfOpponentTrapped(currentPlayer)
                    return true to "move"
                }
            }
        }

        return false to "none"
    }

    private fun onMillFormed(player: Int, opp: Int): Pair<Boolean, String> {
        if (hand[opp] > 0) {
            hand[opp] -= 1
            lastCapturedNode = null
            phase = TurnPhase.PLACE_OR_MOVE
            selectedNode = null
            statusText = "چلكة! رصّ ${playerName(player)} صفاً وأقصى حجراً من يد ${playerName(opp)} — أكمل دورك!"
            return true to "capture"
        } else {
            val oppStonesOnBoard = board.indices.filter { board[it] == opp }
            if (oppStonesOnBoard.isEmpty()) {
                phase = TurnPhase.GAME_OVER
                winner = player
                statusText = "فوز اللاعب ${playerName(player)}!"
                return true to "win"
            }
            phase = TurnPhase.REMOVE_STONE
            selectedNode = null
            statusText = "چلكة! رصّ ${playerName(player)} صفاً — اختر حجراً من الرقعة لإزالته"
            return true to "mill"
        }
    }

    private fun checkWinAfterRemoval(opp: Int): Boolean {
        val oppTotal = hand[opp] + boardCount(opp)
        if (oppTotal < 3) {
            phase = TurnPhase.GAME_OVER
            winner = currentPlayer
            statusText = "فوز اللاعب ${playerName(currentPlayer)} بعد إقصاء أحجار الخصم!"
            return true
        }
        return false
    }

    private fun advanceTurnOrKeepIfOpponentTrapped(justPlayed: Int) {
        val opp = opponentOf(justPlayed)
        if (hand[opp] == 0 && boardCount(opp) < 3) {
            phase = TurnPhase.GAME_OVER
            winner = justPlayed
            statusText = "فوز اللاعب ${playerName(justPlayed)}!"
            return
        }

        if (hasAnyValidMove(opp)) {
            currentPlayer = opp
            phase = TurnPhase.PLACE_OR_MOVE
            selectedNode = null
            val actionHint = if (hand[opp] > 0) "أنزل حجراً من يدك" else if (boardCount(opp) == 3) "يمكنك الطيران لأي نقطة فارغة" else "حرّك حجراً لنقطة مجاورة"
            statusText = "دور اللاعب ${playerName(opp)} — $actionHint"
        } else {
            currentPlayer = justPlayed
            phase = TurnPhase.PLACE_OR_MOVE
            selectedNode = null
            statusText = "اللاعب ${playerName(opp)} محصور! استمرار اللعب لـ ${playerName(justPlayed)}"
        }
    }

    fun computeAiMove(aiPlayer: Int, difficulty: Int): Int? {
        if (phase == TurnPhase.GAME_OVER || currentPlayer != aiPlayer) return null
        val opp = opponentOf(aiPlayer)

        if (phase == TurnPhase.REMOVE_STONE) {
            val candidates = board.indices.filter { board[it] == opp }
            if (candidates.isEmpty()) return null
            if (difficulty == 1) return candidates.random()
            return candidates.maxByOrNull { idx ->
                var score = 0
                for (line in JilkaBoardTopology.lines) {
                    if (idx in line) {
                        val oppCount = line.count { board[it] == opp }
                        val emptyCount = line.count { board[it] == 0 }
                        if (oppCount == 2 && emptyCount == 1) score += 20
                        score += oppCount * 4
                    }
                }
                score
            }
        }

        if (hand[aiPlayer] > 0) {
            val empties = board.indices.filter { board[it] == 0 }
            if (empties.isEmpty()) return null
            if (difficulty == 1 && Random.nextFloat() < 0.55f) {
                return empties.random()
            }
            return empties.maxByOrNull { idx ->
                scorePlacement(idx, aiPlayer, opp, difficulty)
            }
        } else {
            val onBoard = boardCount(aiPlayer)
            val canFly = (onBoard == 3)
            val moves = mutableListOf<Pair<Int, Int>>()
            for (from in board.indices) {
                if (board[from] == aiPlayer) {
                    val targets = if (canFly) board.indices.filter { board[it] == 0 }
                    else JilkaBoardTopology.adjacency[from].filter { board[it] == 0 }
                    for (to in targets) {
                        moves.add(from to to)
                    }
                }
            }
            if (moves.isEmpty()) return null

            if (selectedNode != null) {
                val chosen = moves.firstOrNull { it.first == selectedNode } ?: moves.random()
                return chosen.second
            }

            if (difficulty == 1 && Random.nextFloat() < 0.5f) {
                val chosen = moves.random()
                selectedNode = chosen.first
                return chosen.first
            }

            val bestMove = moves.maxByOrNull { (from, to) ->
                scoreMove(from, to, aiPlayer, opp, canFly, difficulty)
            } ?: moves.random()

            selectedNode = bestMove.first
            return bestMove.first
        }
    }

    private fun scorePlacement(idx: Int, ai: Int, opp: Int, difficulty: Int): Int {
        board[idx] = ai
        val formsMill = getFormedMillLine(idx, ai) != null
        board[idx] = 0

        var score = if (formsMill) 100 else 0

        for (line in JilkaBoardTopology.lines) {
            if (idx in line) {
                val oppC = line.count { board[it] == opp }
                val emptyC = line.count { board[it] == 0 }
                if (oppC == 2 && emptyC == 1) score += if (difficulty == 3) 75 else 45
                val aiC = line.count { board[it] == ai }
                if (aiC == 1 && emptyC == 2) score += 8
            }
        }
        score += JilkaBoardTopology.adjacency[idx].size * 2 + Random.nextInt(0, 6)
        return score
    }

    private fun scoreMove(from: Int, to: Int, ai: Int, opp: Int, canFly: Boolean, difficulty: Int): Int {
        val origFrom = board[from]
        val origTo = board[to]
        board[from] = 0
        board[to] = ai
        val formsMill = getFormedMillLine(to, ai) != null
        board[from] = origFrom
        board[to] = origTo

        var score = 0
        if (formsMill) {
            score += if (canFly) -500 else 110
        }

        for (line in JilkaBoardTopology.lines) {
            if (to in line) {
                val oppC = line.count { board[it] == opp }
                val emptyC = line.count { board[it] == 0 }
                if (oppC == 2 && emptyC == 1) score += if (difficulty == 3) 65 else 35
            }
        }
        score += Random.nextInt(0, 8)
        return score
    }
}
