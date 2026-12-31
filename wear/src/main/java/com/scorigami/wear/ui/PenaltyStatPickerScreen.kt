package com.scorigami.wear.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import com.scorigami.wear.ui.theme.HoleNumberColor
import com.scorigami.wear.ui.theme.MmActiveColor
import com.scorigami.wear.ui.theme.ScoreOverParColor

/**
 * Penalty-stat picker opened from the "PX" button — the penalty twin of
 * [PuttStatPickerScreen]. Inline full-screen Scaffold branch (not a wear Dialog). Tapping OB
 * or MM steps that count one forward (- → 1 → 2 → 3+ → -) and returns to the scorecard;
 * tapping the background goes back without changing anything.
 */
@Composable
internal fun PenaltyStatPickerScreen(
    obCount: Int,
    mmCount: Int,
    onObTap: () -> Unit,
    onMmTap: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onDismiss() }
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Text(
            "Penalties",
            style = MaterialTheme.typography.title3,
            fontWeight = FontWeight.Bold,
            color = HoleNumberColor,
            textAlign = TextAlign.Center
        )
        PuttStatChip(
            label = "OB",
            detail = countDetail(obCount, "Out of bounds"),
            active = obCount > 0,
            activeColor = ScoreOverParColor,
            onClick = {
                onObTap()
                onDismiss()
            }
        )
        PuttStatChip(
            label = "MM",
            detail = countDetail(mmCount, "Missed mandatory"),
            active = mmCount > 0,
            activeColor = MmActiveColor,
            onClick = {
                onMmTap()
                onDismiss()
            }
        )
    }
}

private fun countDetail(count: Int, unsetText: String): String = when {
    count == 0 -> unsetText
    count >= 3 -> "3+"
    else -> "$count"
}
