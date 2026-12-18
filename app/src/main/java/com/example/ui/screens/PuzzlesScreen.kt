package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.AnnotationColor
import com.example.chess.BoardTheme
import com.example.chess.PieceColor
import com.example.chess.Square
import com.example.puzzles.PuzzleRepository
import com.example.ui.components.BoardArrowToolbar
import com.example.ui.components.ChessBoardView
import com.example.viewmodel.CoachUiState
import com.example.viewmodel.PuzzleSessionState

@Composable
fun PuzzlesScreen(
    puzzleState: PuzzleSessionState,
    coachState: CoachUiState,
    boardTheme: BoardTheme,
    isAiEnabled: Boolean,
    onSquareClick: (Square) -> Unit,
    onShowHint: () -> Unit,
    onResetPuzzle: () -> Unit,
    onNextPuzzle: () -> Unit,
    onAskCoachExplain: (() -> Unit)?,
    onToggleArrowMode: () -> Unit = {},
    onSelectAnnotationColor: (AnnotationColor) -> Unit = {},
    onToggleArrow: (Square, Square, AnnotationColor) -> Unit = { _, _, _ -> },
    onToggleHighlight: (Square, AnnotationColor) -> Unit = { _, _ -> },
    onClearAnnotations: () -> Unit = {}
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1160.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ChessBoardView(
                            position = puzzleState.position,
                            boardTheme = boardTheme,
                            flipped = false,
                            selectedSquare = puzzleState.selectedSquare,
                            legalTargets = puzzleState.legalMovesForSelection,
                            lastMoveFrom = puzzleState.lastMoveFrom,
                            lastMoveTo = puzzleState.lastMoveTo,
                            interactive = !puzzleState.isSolved,
                            onSquareClick = onSquareClick,
                            annotations = puzzleState.annotations,
                            arrowModeEnabled = puzzleState.arrowModeEnabled,
                            activeAnnotationColor = puzzleState.activeAnnotationColor,
                            onToggleArrow = onToggleArrow,
                            onToggleHighlight = onToggleHighlight,
                            onClearAnnotations = onClearAnnotations
                        )
                    }
                    BoardArrowToolbar(
                        arrowModeEnabled = puzzleState.arrowModeEnabled,
                        activeColor = puzzleState.activeAnnotationColor,
                        hasAnnotations = !puzzleState.annotations.isEmpty,
                        onToggleArrowMode = onToggleArrowMode,
                        onSelectColor = onSelectAnnotationColor,
                        onClearAnnotations = onClearAnnotations
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PuzzleHeaderSection(puzzleState = puzzleState)
                    PuzzleStatusBanner(puzzleState = puzzleState)
                    PuzzleControlsSection(
                        puzzleState = puzzleState,
                        coachState = coachState,
                        isAiEnabled = isAiEnabled,
                        onShowHint = onShowHint,
                        onResetPuzzle = onResetPuzzle,
                        onNextPuzzle = onNextPuzzle,
                        onAskCoachExplain = onAskCoachExplain
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PuzzleHeaderSection(puzzleState = puzzleState)
                PuzzleStatusBanner(puzzleState = puzzleState)

                ChessBoardView(
                    position = puzzleState.position,
                    boardTheme = boardTheme,
                    flipped = false,
                    selectedSquare = puzzleState.selectedSquare,
                    legalTargets = puzzleState.legalMovesForSelection,
                    lastMoveFrom = puzzleState.lastMoveFrom,
                    lastMoveTo = puzzleState.lastMoveTo,
                    interactive = !puzzleState.isSolved,
                    onSquareClick = onSquareClick,
                    annotations = puzzleState.annotations,
                    arrowModeEnabled = puzzleState.arrowModeEnabled,
                    activeAnnotationColor = puzzleState.activeAnnotationColor,
                    onToggleArrow = onToggleArrow,
                    onToggleHighlight = onToggleHighlight,
                    onClearAnnotations = onClearAnnotations
                )

                BoardArrowToolbar(
                    arrowModeEnabled = puzzleState.arrowModeEnabled,
                    activeColor = puzzleState.activeAnnotationColor,
                    hasAnnotations = !puzzleState.annotations.isEmpty,
                    onToggleArrowMode = onToggleArrowMode,
                    onSelectColor = onSelectAnnotationColor,
                    onClearAnnotations = onClearAnnotations
                )

                PuzzleControlsSection(
                    puzzleState = puzzleState,
                    coachState = coachState,
                    isAiEnabled = isAiEnabled,
                    onShowHint = onShowHint,
                    onResetPuzzle = onResetPuzzle,
                    onNextPuzzle = onNextPuzzle,
                    onAskCoachExplain = onAskCoachExplain
                )
            }
        }
    }
}

@Composable
private fun PuzzleHeaderSection(puzzleState: PuzzleSessionState) {
    val puzzle = puzzleState.puzzle
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_tactics),
            contentDescription = "Tactical Puzzle Arena",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = puzzle.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${puzzle.theme} • Rated ${puzzle.rating} • Puzzle ${puzzleState.currentIndex + 1}/${PuzzleRepository.puzzles.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Puzzle streak",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${puzzleState.localStreak} • ${puzzleState.localPuzzleRating}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun PuzzleStatusBanner(puzzleState: PuzzleSessionState) {
    val turnLabel = if (puzzleState.position.turn == PieceColor.WHITE) "White to move" else "Black to move"
    val bannerBg = when {
        puzzleState.isSolved -> MaterialTheme.colorScheme.primaryContainer
        puzzleState.isWrongAttempt -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val bannerFg = when {
        puzzleState.isSolved -> MaterialTheme.colorScheme.onPrimaryContainer
        puzzleState.isWrongAttempt -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bannerBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (puzzleState.isSolved) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = turnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = bannerFg.copy(alpha = 0.78f)
                )
                Text(
                    text = puzzleState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bannerFg
                )
            }
        }
    }
}

@Composable
private fun PuzzleControlsSection(
    puzzleState: PuzzleSessionState,
    coachState: CoachUiState,
    isAiEnabled: Boolean,
    onShowHint: () -> Unit,
    onResetPuzzle: () -> Unit,
    onNextPuzzle: () -> Unit,
    onAskCoachExplain: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onShowHint,
            enabled = !puzzleState.isSolved,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("puzzle_hint_button")
        ) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Hint")
        }

        OutlinedButton(
            onClick = onResetPuzzle,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("puzzle_reset_button")
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Retry")
        }

        Button(
            onClick = onNextPuzzle,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("puzzle_next_button")
        ) {
            Text("Next")
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }

    if (isAiEnabled && onAskCoachExplain != null) {
        OutlinedButton(
            onClick = onAskCoachExplain,
            enabled = !coachState.isPuzzleExplainLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("puzzle_coach_explain_button")
        ) {
            if (coachState.isPuzzleExplainLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Asking ${coachState.activeCoach.name}...")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ask ${coachState.activeCoach.name} to Explain Tactic")
            }
        }
    }

    if (coachState.puzzleExplanation != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = coachState.activeCoach.avatarRes),
                        contentDescription = coachState.activeCoach.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${coachState.activeCoach.name} • Tactical Insight",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = coachState.puzzleExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
