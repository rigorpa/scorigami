package com.scorigami.wear.ui

import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.wear.compose.material.Scaffold
import com.scorigami.shared.sync.RoundState

@Composable
fun WearScorecardScreen(
    roundState: RoundState,
    currentHole: Int,
    onNextHole: () -> Unit,
    onScoreChange: (playerId: Long, throws: Int) -> Unit,
    onStatChange: (playerId: Long, stat: String, count: Int) -> Unit,
    onJumpToHole: (Int) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    var showHoleJump by remember { mutableStateOf(false) }
    var showTeeOrder by remember { mutableStateOf(false) }
    var showPuttStats by remember { mutableStateOf(false) }
    var showPenalties by remember { mutableStateOf(false) }
    var showEndRoundPrompt by remember { mutableStateOf(false) }

    // Mirror the phone's honor-system sort: primary key is score on the previous hole,
    // ties broken by the hole before that, cascading back to hole 1, then DB order.
    val players = remember(roundState.players, currentHole) {
        if (currentHole <= 1) roundState.players
        else roundState.players.sortedWith(
            Comparator { a, b ->
                for (h in currentHole - 1 downTo 1) {
                    val sa = a.holeScores[h] ?: Int.MAX_VALUE
                    val sb = b.holeScores[h] ?: Int.MAX_VALUE
                    if (sa != sb) return@Comparator sa - sb
                }
                0
            }
        )
    }

    var currentPlayerIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentHole) { currentPlayerIndex = 0 }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val currentPlayer = players.getOrNull(currentPlayerIndex) ?: return
    val holePar = roundState.holePars[currentHole] ?: 3
    val isLastPlayer = currentPlayerIndex == players.lastIndex

    // Key on player ID (not index) so pendingScore resets correctly if the list reorders.
    // Also key on knownScore so an externally pushed score (from phone) is reflected immediately.
    val knownScore = currentPlayer.holeScores[currentHole] ?: 0
    var pendingScore by remember(currentPlayer.playerId, currentHole, knownScore) {
        mutableIntStateOf(knownScore)
    }

    // Stat counters stage locally like pendingScore and are sent on Enter / Next Hole,
    // so score and stats commit together (same keying rules as pendingScore).
    val knownOb = currentPlayer.obCounts[currentHole] ?: 0
    var pendingOb by remember(currentPlayer.playerId, currentHole, knownOb) {
        mutableIntStateOf(knownOb)
    }
    val knownMm = currentPlayer.mmCounts[currentHole] ?: 0
    var pendingMm by remember(currentPlayer.playerId, currentHole, knownMm) {
        mutableIntStateOf(knownMm)
    }
    val knownC1x = currentPlayer.c1xCounts[currentHole] ?: 0
    var pendingC1x by remember(currentPlayer.playerId, currentHole, knownC1x) {
        mutableIntStateOf(knownC1x)
    }

    // C2 (made circle-2 putt) is an on/off toggle: pending is 0 or 1, same keying rules.
    val knownC2 = currentPlayer.c2Counts[currentHole] ?: 0
    var pendingC2 by remember(currentPlayer.playerId, currentHole, knownC2) {
        mutableIntStateOf(knownC2)
    }

    fun commitAndAdvance() {
        if (pendingScore > 0) onScoreChange(currentPlayer.playerId, pendingScore)
        // Only send stats that changed vs. what the phone already knows (0 is a valid
        // send — it clears a previously synced count).
        if (pendingOb != knownOb) onStatChange(currentPlayer.playerId, "ob", pendingOb)
        if (pendingMm != knownMm) onStatChange(currentPlayer.playerId, "mm", pendingMm)
        if (pendingC1x != knownC1x) onStatChange(currentPlayer.playerId, "c1x", pendingC1x)
        if (pendingC2 != knownC2) onStatChange(currentPlayer.playerId, "c2", pendingC2)
        if (isLastPlayer) {
            if (currentHole >= roundState.totalHoles) {
                showEndRoundPrompt = true
            } else {
                onNextHole()
            }
        } else {
            currentPlayerIndex++
        }
    }

    val incompleteHoles = remember(roundState.players) {
        (1..roundState.totalHoles).filter { holeNum ->
            roundState.players.any { player -> (player.holeScores[holeNum] ?: 0) == 0 }
        }.toSet()
    }

    Scaffold {
        if (showHoleJump) {
            WearHoleJumpGrid(
                totalHoles = roundState.totalHoles,
                currentHole = currentHole,
                incompleteHoles = incompleteHoles,
                onHoleSelected = { holeNum ->
                    onJumpToHole(holeNum)
                    showHoleJump = false
                }
            )
        } else if (showTeeOrder) {
            // Inline branch (not a Dialog) — same instant swap as the hole-jump grid.
            TeeOrderScreen(
                players = players,
                onDismiss = { showTeeOrder = false }
            )
        } else if (showPenalties) {
            // PX button → step OB or MM; either returns here.
            PenaltyStatPickerScreen(
                obCount = pendingOb,
                mmCount = pendingMm,
                onObTap = { pendingOb = if (pendingOb >= 3) 0 else pendingOb + 1 },
                onMmTap = { pendingMm = if (pendingMm >= 3) 0 else pendingMm + 1 },
                onDismiss = { showPenalties = false }
            )
        } else if (showPuttStats) {
            // CX button → pick C1x (step count) or C2 (toggle); either returns here.
            PuttStatPickerScreen(
                c1xCount = pendingC1x,
                c2Made = pendingC2 > 0,
                onC1xTap = { pendingC1x = if (pendingC1x >= 3) 0 else pendingC1x + 1 },
                onC2Tap = { pendingC2 = if (pendingC2 > 0) 0 else 1 },
                onDismiss = { showPuttStats = false }
            )
        } else {
            WearPlayerScoreEntry(
                currentHole = currentHole,
                playerName = currentPlayer.name,
                holePar = holePar,
                isLastPlayer = isLastPlayer,
                pendingScore = pendingScore,
                obCount = pendingOb,
                mmCount = pendingMm,
                c1xCount = pendingC1x,
                c2Made = pendingC2 > 0,
                onPendingScoreChange = { pendingScore = it },
                onShowPenalties = { showPenalties = true },
                onShowPuttStats = { showPuttStats = true },
                onCommit = ::commitAndAdvance,
                onShowHoleJump = { showHoleJump = true },
                onShowTeeOrder = { showTeeOrder = true },
                focusRequester = focusRequester
            )
        }
    }

    if (showEndRoundPrompt) {
        EndRoundPromptDialog(onDismiss = { showEndRoundPrompt = false })
    }
}
