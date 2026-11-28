package com.example.domain.game

import kotlin.math.abs

enum class ChessColor { WHITE, BLACK }

enum class ChessPieceType(val whiteSymbol: String, val blackSymbol: String) {
    KING("♔", "♚"),
    QUEEN("♕", "♛"),
    ROOK("♖", "♜"),
    BISHOP("♗", "♝"),
    KNIGHT("♘", "♞"),
    PAWN("♙", "♟")
}

data class ChessPiece(
    val type: ChessPieceType,
    val color: ChessColor
) {
    val symbol: String get() = if (color == ChessColor.WHITE) type.whiteSymbol else type.blackSymbol
}

data class BoardSquare(val row: Int, val col: Int) {
    fun algebraic(): String {
        val file = ('a' + col)
        val rank = (8 - row)
        return "$file$rank"
    }
}

data class ChessGameState(
    val fen: String = OPENING_RALLY_FEN,
    val turn: ChessColor = ChessColor.WHITE,
    val moveHistory: List<String> = listOf("1. e4 c5", "2. Nf3"),
    val capturedByWhite: List<String> = emptyList(),
    val capturedByBlack: List<String> = emptyList(),
    val statusLabel: String = "Your move (White)",
    val lastMoveSquares: Pair<BoardSquare, BoardSquare>? = BoardSquare(7, 6) to BoardSquare(5, 5)
) {
    companion object {
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        const val OPENING_RALLY_FEN = "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2"
    }
}

object OrynChessEngine {
    fun parseFenBoard(fen: String): Array<Array<ChessPiece?>> {
        val board = Array(8) { arrayOfNulls<ChessPiece>(8) }
        val placement = fen.substringBefore(" ")
        val ranks = placement.split("/")
        for (r in 0 until minOf(8, ranks.size)) {
            var c = 0
            for (ch in ranks[r]) {
                if (ch.isDigit()) {
                    c += ch.digitToInt()
                } else if (c < 8) {
                    board[r][c] = charToPiece(ch)
                    c++
                }
            }
        }
        return board
    }

    fun boardToFen(board: Array<Array<ChessPiece?>>, nextTurn: ChessColor): String {
        val rows = (0 until 8).map { r ->
            val sb = StringBuilder()
            var empty = 0
            for (c in 0 until 8) {
                val p = board[r][c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(pieceToChar(p))
                }
            }
            if (empty > 0) sb.append(empty)
            sb.toString()
        }
        val turnChar = if (nextTurn == ChessColor.WHITE) "w" else "b"
        return "${rows.joinToString("/")} $turnChar KQkq - 0 1"
    }

    fun legalMovesFor(board: Array<Array<ChessPiece?>>, from: BoardSquare): List<BoardSquare> {
        val piece = board[from.row][from.col] ?: return emptyList()
        val moves = mutableListOf<BoardSquare>()
        val inBounds = { r: Int, c: Int -> r in 0..7 && c in 0..7 }

        when (piece.type) {
            ChessPieceType.PAWN -> {
                val dir = if (piece.color == ChessColor.WHITE) -1 else 1
                val startRow = if (piece.color == ChessColor.WHITE) 6 else 1
                val oneStep = from.row + dir
                if (inBounds(oneStep, from.col) && board[oneStep][from.col] == null) {
                    moves.add(BoardSquare(oneStep, from.col))
                    val twoStep = from.row + 2 * dir
                    if (from.row == startRow && inBounds(twoStep, from.col) && board[twoStep][from.col] == null) {
                        moves.add(BoardSquare(twoStep, from.col))
                    }
                }
                for (dc in listOf(-1, 1)) {
                    val cr = from.row + dir
                    val cc = from.col + dc
                    if (inBounds(cr, cc)) {
                        val target = board[cr][cc]
                        if (target != null && target.color != piece.color) {
                            moves.add(BoardSquare(cr, cc))
                        }
                    }
                }
            }

            ChessPieceType.KNIGHT -> {
                val jumps = listOf(
                    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                    1 to -2, 1 to 2, 2 to -1, 2 to 1
                )
                for ((dr, dc) in jumps) {
                    val nr = from.row + dr
                    val nc = from.col + dc
                    if (inBounds(nr, nc) && board[nr][nc]?.color != piece.color) {
                        moves.add(BoardSquare(nr, nc))
                    }
                }
            }

            ChessPieceType.BISHOP -> addSlidingMoves(board, from, piece.color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            ChessPieceType.ROOK -> addSlidingMoves(board, from, piece.color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            ChessPieceType.QUEEN -> addSlidingMoves(
                board,
                from,
                piece.color,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )

            ChessPieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = from.row + dr
                        val nc = from.col + dc
                        if (inBounds(nr, nc) && board[nr][nc]?.color != piece.color) {
                            moves.add(BoardSquare(nr, nc))
                        }
                    }
                }
            }
        }
        return moves
    }

    fun applyMove(
        state: ChessGameState,
        from: BoardSquare,
        to: BoardSquare,
        actorName: String
    ): ChessGameState? {
        val board = parseFenBoard(state.fen)
        val piece = board[from.row][from.col] ?: return null
        if (piece.color != state.turn) return null
        val legal = legalMovesFor(board, from)
        if (to !in legal) return null

        val captured = board[to.row][to.col]
        board[from.row][from.col] = null
        // Auto-promote pawns to Queen on back rank
        val finalPiece = if (piece.type == ChessPieceType.PAWN && (to.row == 0 || to.row == 7)) {
            piece.copy(type = ChessPieceType.QUEEN)
        } else {
            piece
        }
        board[to.row][to.col] = finalPiece

        val nextTurn = if (state.turn == ChessColor.WHITE) ChessColor.BLACK else ChessColor.WHITE
        val captureMark = if (captured != null) "x" else "→"
        val notation = "${from.algebraic()}$captureMark${to.algebraic()}"

        val newWhiteCaps = if (captured != null && state.turn == ChessColor.WHITE) {
            state.capturedByWhite + captured.symbol
        } else state.capturedByWhite

        val newBlackCaps = if (captured != null && state.turn == ChessColor.BLACK) {
            state.capturedByBlack + captured.symbol
        } else state.capturedByBlack

        val gameFinished = captured?.type == ChessPieceType.KING
        val status = when {
            gameFinished -> "$actorName wins thoughtfully!"
            nextTurn == ChessColor.WHITE -> "White's turn ($notation)"
            else -> "Partner's turn ($notation)"
        }

        return ChessGameState(
            fen = boardToFen(board, nextTurn),
            turn = nextTurn,
            moveHistory = (state.moveHistory + notation).takeLast(10),
            capturedByWhite = newWhiteCaps,
            capturedByBlack = newBlackCaps,
            statusLabel = status,
            lastMoveSquares = from to to
        )
    }

    fun pickSimulatedPartnerMove(state: ChessGameState): Pair<BoardSquare, BoardSquare>? {
        val board = parseFenBoard(state.fen)
        val allMoves = mutableListOf<Triple<BoardSquare, BoardSquare, Int>>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.color != state.turn) continue
                val from = BoardSquare(r, c)
                for (to in legalMovesFor(board, from)) {
                    val target = board[to.row][to.col]
                    val captureScore = when (target?.type) {
                        ChessPieceType.QUEEN -> 90
                        ChessPieceType.ROOK -> 50
                        ChessPieceType.BISHOP, ChessPieceType.KNIGHT -> 35
                        ChessPieceType.PAWN -> 15
                        else -> 0
                    }
                    val centerControl = 8 - (abs(3.5 - to.row) + abs(3.5 - to.col)).toInt()
                    allMoves.add(Triple(from, to, captureScore + centerControl))
                }
            }
        }
        return allMoves.maxByOrNull { it.third }?.let { it.first to it.second }
    }

    private fun addSlidingMoves(
        board: Array<Array<ChessPiece?>>,
        from: BoardSquare,
        color: ChessColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<BoardSquare>
    ) {
        for ((dr, dc) in dirs) {
            var nr = from.row + dr
            var nc = from.col + dc
            while (nr in 0..7 && nc in 0..7) {
                val occ = board[nr][nc]
                if (occ == null) {
                    out.add(BoardSquare(nr, nc))
                } else {
                    if (occ.color != color) out.add(BoardSquare(nr, nc))
                    break
                }
                nr += dr
                nc += dc
            }
        }
    }

    private fun charToPiece(ch: Char): ChessPiece? {
        val color = if (ch.isUpperCase()) ChessColor.WHITE else ChessColor.BLACK
        val type = when (ch.lowercaseChar()) {
            'k' -> ChessPieceType.KING
            'q' -> ChessPieceType.QUEEN
            'r' -> ChessPieceType.ROOK
            'b' -> ChessPieceType.BISHOP
            'n' -> ChessPieceType.KNIGHT
            'p' -> ChessPieceType.PAWN
            else -> return null
        }
        return ChessPiece(type, color)
    }

    private fun pieceToChar(p: ChessPiece): Char {
        val base = when (p.type) {
            ChessPieceType.KING -> 'k'
            ChessPieceType.QUEEN -> 'q'
            ChessPieceType.ROOK -> 'r'
            ChessPieceType.BISHOP -> 'b'
            ChessPieceType.KNIGHT -> 'n'
            ChessPieceType.PAWN -> 'p'
        }
        return if (p.color == ChessColor.WHITE) base.uppercaseChar() else base
    }
}

data class AlignmentQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val partnerAnswerIndex: Int
)

object ValuesAlignmentQuizCatalog {
    val questions: List<AlignmentQuestion> = listOf(
        AlignmentQuestion(
            id = "vq_1",
            prompt = "How do you recharge after an intense week?",
            options = listOf(
                "Quiet morning espresso & creative sketching",
                "Long botanical walk & deep conversation",
                "Hosting an unhurried dinner for close friends"
            ),
            partnerAnswerIndex = 0
        ),
        AlignmentQuestion(
            id = "vq_2",
            prompt = "What anchors a lasting partnership most for you?",
            options = listOf(
                "Shared faith/values rhythm & emotional safety",
                "Curiosity, kindness & consistent honesty",
                "Mutual encouragement & peaceful companionship"
            ),
            partnerAnswerIndex = 0
        ),
        AlignmentQuestion(
            id = "vq_3",
            prompt = "How should two people handle a disagreement?",
            options = listOf(
                "Pause calmly, listen first, return with warmth",
                "Talk through it the same evening over tea",
                "Write down our perspectives before speaking"
            ),
            partnerAnswerIndex = 1
        )
    )
}
