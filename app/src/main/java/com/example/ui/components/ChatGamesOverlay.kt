package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.game.BoardSquare
import com.example.domain.game.ChessGameState
import com.example.domain.game.OrynChessEngine
import com.example.domain.game.ValuesAlignmentQuizCatalog
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynInk
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynOutline
import com.example.ui.theme.OrynSage
import com.example.ui.theme.OrynSageSoft
import com.example.ui.theme.OrynSand
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTerracottaSoft
import com.example.ui.theme.OrynUmber
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChessBoardModalSheet(
    partnerName: String,
    gameState: ChessGameState,
    onMakeMove: (BoardSquare, BoardSquare) -> Unit,
    onResetBoard: () -> Unit,
    onDismiss: () -> Unit
) {
    val board = remember(gameState.fen) { OrynChessEngine.parseFenBoard(gameState.fen) }
    var selectedSquare by remember(gameState.fen) { mutableStateOf<BoardSquare?>(null) }
    val legalTargets = remember(selectedSquare, gameState.fen) {
        selectedSquare?.let { OrynChessEngine.legalMovesFor(board, it).toSet() }.orEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CORRESPONDENCE CHESS", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
                    Text("Game with $partnerName", style = MaterialTheme.typography.headlineSmall, color = OrynInk)
                }
                IconButton(onClick = onResetBoard, modifier = Modifier.testTag("chess_reset_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset board", tint = OrynEspresso)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OrynLinen,
                border = BorderStroke(1.dp, OrynOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = gameState.statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = OrynEspresso,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 8x8 Chess Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, OrynEspresso, RoundedCornerShape(16.dp))
            ) {
                for (r in 0..7) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..7) {
                            val sq = BoardSquare(r, c)
                            val piece = board[r][c]
                            val isLight = (r + c) % 2 == 0
                            val isSelected = selectedSquare == sq
                            val isTarget = sq in legalTargets
                            val isLastMove = gameState.lastMoveSquares?.let { it.first == sq || it.second == sq } == true

                            val bgColor = when {
                                isSelected -> OrynTerracotta.copy(alpha = 0.55f)
                                isTarget -> OrynSageSoft
                                isLastMove -> OrynTerracottaSoft
                                isLight -> OrynCream
                                else -> OrynSand
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(bgColor)
                                    .clickable {
                                        val currentSel = selectedSquare
                                        if (currentSel != null && sq in legalTargets) {
                                            onMakeMove(currentSel, sq)
                                            selectedSquare = null
                                        } else if (piece != null && piece.color == gameState.turn) {
                                            selectedSquare = sq
                                        } else {
                                            selectedSquare = null
                                        }
                                    }
                                    .testTag("chess_sq_${r}_$c"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (piece != null) {
                                    Text(
                                        text = piece.symbol,
                                        fontSize = 24.sp,
                                        color = OrynInk
                                    )
                                } else if (isTarget) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(OrynSage.copy(alpha = 0.7f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (gameState.moveHistory.isNotEmpty()) {
                Text("RECENT MOVES", style = MaterialTheme.typography.labelSmall, color = OrynUmber)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    gameState.moveHistory.forEach { mv ->
                        OrynTagPill(text = mv, containerColor = OrynAlabaster)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindfulPongModalSheet(
    partnerName: String,
    onDismiss: () -> Unit
) {
    var playerPaddleX by remember { mutableFloatStateOf(0.5f) }
    var aiPaddleX by remember { mutableFloatStateOf(0.5f) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.5f) }
    var velX by remember { mutableFloatStateOf(0.011f) }
    var velY by remember { mutableFloatStateOf(0.014f) }
    var myScore by remember { mutableIntStateOf(0) }
    var partnerScore by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            ballX += velX
            ballY += velY
            if (ballX <= 0.04f || ballX >= 0.96f) velX = -velX
            aiPaddleX += (ballX - aiPaddleX) * 0.08f

            if (ballY <= 0.11f && kotlin.math.abs(ballX - aiPaddleX) < 0.14f && velY < 0f) {
                velY = -velY
            } else if (ballY >= 0.89f && kotlin.math.abs(ballX - playerPaddleX) < 0.15f && velY > 0f) {
                velY = -velY
            } else if (ballY < 0.02f) {
                myScore += 1
                ballX = 0.5f; ballY = 0.5f; velY = 0.014f
            } else if (ballY > 0.98f) {
                partnerScore += 1
                ballX = 0.5f; ballY = 0.5f; velY = -0.014f
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("MINDFUL PONG RALLY", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            Text("Unwind together — $partnerName $partnerScore : $myScore You", style = MaterialTheme.typography.headlineSmall, color = OrynInk)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Drag horizontally below to guide your terracotta paddle.", style = MaterialTheme.typography.bodySmall, color = OrynUmber)
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(OrynLinen)
                    .border(1.dp, OrynOutline, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            playerPaddleX = (playerPaddleX + dragAmount / size.width).coerceIn(0.12f, 0.88f)
                        }
                    }
                    .testTag("mindful_pong_canvas")
            ) {
                val w = size.width
                val h = size.height
                drawLine(OrynSand, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2.dp.toPx())
                val pw = w * 0.24f
                val ph = 12.dp.toPx()
                // Partner paddle (top)
                drawRoundRect(
                    color = OrynTerracotta,
                    topLeft = Offset((aiPaddleX * w - pw / 2f).coerceIn(8f, w - pw - 8f), h * 0.07f),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                // Player paddle (bottom)
                drawRoundRect(
                    color = OrynEspresso,
                    topLeft = Offset((playerPaddleX * w - pw / 2f).coerceIn(8f, w - pw - 8f), h * 0.89f),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawCircle(color = OrynInk, radius = 9.dp.toPx(), center = Offset(ballX * w, ballY * h))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValuesAlignmentQuizSheet(
    partnerName: String,
    myAnswers: Map<String, Int>,
    onAnswerQuestion: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("VALUES ALIGNMENT QUIZ", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            Text("Explore shared rhythms with $partnerName", style = MaterialTheme.typography.headlineSmall, color = OrynInk)

            ValuesAlignmentQuizCatalog.questions.forEach { q ->
                val picked = myAnswers[q.id]
                OrynEditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall, color = OrynInk)
                        q.options.forEachIndexed { idx, opt ->
                            val isSelected = picked == idx
                            val partnerPicked = picked != null && q.partnerAnswerIndex == idx
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) OrynEspresso else OrynAlabaster,
                                border = BorderStroke(1.dp, if (partnerPicked) OrynSage else OrynOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onAnswerQuestion(q.id, idx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) OrynCream else OrynInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (partnerPicked) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = partnerName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) OrynSageSoft else OrynSage,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KindClosureModalSheet(
    partnerName: String,
    onConfirmClosure: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val templates = listOf(
        "Thank you for sharing thoughtful conversation, $partnerName. I sense we're looking for slightly different rhythms right now and wish you every warmth.",
        "I genuinely appreciated getting to know you, $partnerName, though I don't feel the right spark to continue. Wishing you meaningful connections ahead.",
        "Thank you for your openness and time. I'm stepping back kindly to focus on other life commitments — all the very best to you."
    )
    var selectedIdx by remember { mutableIntStateOf(0) }
    var customNote by remember { mutableStateOf(templates.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OrynCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = OrynTerracotta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("KIND CLOSURE • ZERO GHOSTING", style = MaterialTheme.typography.labelSmall, color = OrynTerracotta)
            }
            Text("Close warmly with $partnerName", style = MaterialTheme.typography.headlineSmall, color = OrynInk)
            Text(
                text = "Leaving with honesty honors both people's time and emotional clarity.",
                style = MaterialTheme.typography.bodySmall,
                color = OrynUmber
            )

            templates.forEachIndexed { idx, tpl ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selectedIdx == idx) OrynTerracottaSoft else OrynAlabaster,
                    border = BorderStroke(1.dp, if (selectedIdx == idx) OrynEspresso else OrynOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            selectedIdx = idx
                            customNote = tpl
                        }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (selectedIdx == idx) OrynEspresso else OrynOutline,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(tpl, style = MaterialTheme.typography.bodySmall, color = OrynInk)
                    }
                }
            }

            OrynInputField(
                label = "Personalize Your Closure Note",
                value = customNote,
                onValueChange = { customNote = it.take(360) },
                placeholder = "Write a warm, sincere parting message...",
                singleLine = false,
                testTag = "kind_closure_input"
            )

            OrynPrimaryButton(
                text = "Send Kind Closure",
                onClick = {
                    onConfirmClosure(customNote.trim().ifBlank { templates.first() })
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_kind_closure_button")
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
