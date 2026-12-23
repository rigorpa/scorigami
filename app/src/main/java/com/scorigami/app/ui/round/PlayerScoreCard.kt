package com.scorigami.app.ui.round

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.scorigami.app.ui.theme.C1xActiveColor
import com.scorigami.app.ui.theme.C2ActiveColor
import com.scorigami.app.ui.theme.ContentWhite
import com.scorigami.app.ui.theme.scaledSp
import com.scorigami.app.ui.theme.ScoreButtonBackground
import com.scorigami.app.ui.theme.DefaultCardBackground
import com.scorigami.app.ui.theme.ScoreUnderParColor
import com.scorigami.app.ui.theme.StatActiveColor
import com.scorigami.app.ui.theme.StatUnsetColor
import com.scorigami.shared.db.entity.HoleEntity
import com.scorigami.shared.db.entity.PlayerEntity

@Composable
internal fun PlayerScoreCard(
    player: PlayerEntity,
    currentHole: Int,
    scores: Map<Pair<Long, Int>, Int>,
    obCounts: Map<Pair<Long, Int>, Int>,
    c1xCounts: Map<Pair<Long, Int>, Int>,
    c2Counts: Map<Pair<Long, Int>, Int>,
    holes: List<HoleEntity>,
    scoresVisible: Boolean,
    onScoreChange: (Int) -> Unit,
    onObChange: (Int) -> Unit,
    onC1xChange: (Int) -> Unit,
    onC2Change: (Int) -> Unit
) {
    val throwsThisHole = scores[Pair(player.id, currentHole)] ?: 0
    val obThisHole = obCounts[Pair(player.id, currentHole)] ?: 0
    val c1xThisHole = c1xCounts[Pair(player.id, currentHole)] ?: 0
    val c2ThisHole = c2Counts[Pair(player.id, currentHole)] ?: 0
    val playerScores = scores.entries.filter { it.key.first == player.id }
    val totalThrows = playerScores.sumOf { it.value }
    val parSoFar = holes
        .filter { hole -> playerScores.any { it.key.second == hole.number } }
        .sumOf { it.par }
    val totalVsPar = totalThrows - parSoFar
    val holePar = holes.find { it.number == currentHole }?.par ?: 3
    val scoreColor = when {
        throwsThisHole == 0 -> ContentWhite
        throwsThisHole < holePar -> ScoreUnderParColor
        throwsThisHole == holePar -> ContentWhite
        else -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        colors = CardDefaults.cardColors(containerColor = DefaultCardBackground)
    ) {
        // Two-row layout: the name gets (nearly) the full card width on its own row so players
        // sharing the same first few letters stay distinguishable; controls sit on row two.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 8.dp)
        ) {
            // Row 1: player name on its own full-width row (ellipsis only as a last resort)
            Text(
                text = player.name,
                fontSize = 24.scaledSp,
                fontWeight = FontWeight.Bold,
                color = ContentWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 12.dp)
            )

            // Row 2: round vs-par below the name, stat counters centered in the space
            // between it and the − score + controls on the right.
            // OB / C1x cycle - → 1 → 2 → 3+; C2 is an on/off toggle.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (scoresVisible) formatVsPar(totalVsPar) else "•••",
                    style = MaterialTheme.typography.titleSmall,
                    color = ContentWhite,
                    fontWeight = FontWeight.Light
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatCycleButton(
                        label = "OB",
                        count = obThisHole,
                        playerName = player.name,
                        activeColor = StatActiveColor,
                        onCountChange = onObChange
                    )
                    StatCycleButton(
                        label = "C1x",
                        count = c1xThisHole,
                        playerName = player.name,
                        activeColor = C1xActiveColor,
                        onCountChange = onC1xChange
                    )
                    // C2 — made circle-2 putt: simple on/off toggle, green once marked
                    StatToggleButton(
                        label = "C2",
                        checked = c2ThisHole > 0,
                        playerName = player.name,
                        activeColor = C2ActiveColor,
                        onToggle = { onC2Change(if (c2ThisHole > 0) 0 else 1) }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // − score + controls — filled dark-grey circles matching the wear app
                    FilledIconButton(
                        onClick = {
                            val next = if (throwsThisHole == 0) maxOf(1, holePar - 1) else throwsThisHole - 1
                            onScoreChange(next)
                        },
                        modifier = Modifier.size(42.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ScoreButtonBackground,
                            contentColor = ContentWhite
                        )
                    ) {
                        Text("−", fontSize = 24.scaledSp, color = ContentWhite)
                    }
                    Text(
                        text = if (throwsThisHole == 0) "—" else "$throwsThisHole",
                        fontSize = 26.scaledSp,
                        //fontWeight = FontWeight.Bold,
                        color = scoreColor,
                        modifier = Modifier.widthIn(min = 36.dp),
                        textAlign = TextAlign.Center
                    )
                    FilledIconButton(
                        onClick = {
                            val next = if (throwsThisHole == 0) holePar else throwsThisHole + 1
                            onScoreChange(next)
                        },
                        modifier = Modifier.size(42.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ScoreButtonBackground,
                            contentColor = ContentWhite
                        )
                    ) {
                        Text("+", fontSize = 24.scaledSp, color = ContentWhite)
                    }
                }
            }
        }
    }
}

/**
 * Per-hole stat counter: tap cycles - → 1 → 2 → 3+ → -, long-press steps back.
 * White while unset; [activeColor] (OB red / C1x orange) once a count is entered.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatCycleButton(
    label: String,
    count: Int,
    playerName: String,
    activeColor: Color,
    onCountChange: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = { onCountChange(if (count >= 3) 0 else count + 1) },
                onLongClick = { if (count > 0) onCountChange(count - 1) },
                onClickLabel = "Add $label for $playerName",
                onLongClickLabel = "Remove $label for $playerName"
            )
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .widthIn(min = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when {
                count == 0 -> label
                count >= 3 -> "3+ $label"
                else -> "$count $label"
            },
            fontSize = 18.scaledSp,
            //fontWeight = FontWeight.ExtraBold,
            color = if (count > 0) activeColor else StatUnsetColor,
            maxLines = 1
        )
    }
}

/**
 * Per-hole on/off stat marker (made C2 putt): tap toggles. Grey while unset, [activeColor] once set.
 */
@Composable
private fun StatToggleButton(
    label: String,
    checked: Boolean,
    playerName: String,
    activeColor: Color,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                onClickLabel = if (checked) "Clear $label for $playerName" else "Mark $label for $playerName",
                onClick = onToggle
            )
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .widthIn(min = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 18.scaledSp,
            color = if (checked) activeColor else StatUnsetColor,
            maxLines = 1
        )
    }
}
