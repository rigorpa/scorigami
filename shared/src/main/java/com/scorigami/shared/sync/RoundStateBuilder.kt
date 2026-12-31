package com.scorigami.shared.sync

import com.scorigami.shared.db.entity.HoleEntity
import com.scorigami.shared.db.entity.PlayerEntity

/**
 * Builds the [RoundState] snapshot pushed to the watch from raw round ingredients.
 *
 * Shared by `RoundViewModel` (which builds from its in-memory `RoundUiState`) and
 * `PhoneWearableListenerService` (which builds from fresh DB queries) so the per-player
 * `PlayerState` math — `holeScores`, `totalThrows`, `parSoFar`/`totalVsPar` — lives in one
 * place. The result is independent of [holes] ordering (all map/size/filter operations).
 */
object RoundStateBuilder {
    fun build(
        roundId: Long,
        courseName: String,
        currentHole: Int,
        startHole: Int = 1,
        holes: List<HoleEntity>,
        players: List<PlayerEntity>,
        scores: Map<Pair<Long, Int>, Int>,
        obCounts: Map<Pair<Long, Int>, Int> = emptyMap(),
        c1xCounts: Map<Pair<Long, Int>, Int> = emptyMap(),
        c2Counts: Map<Pair<Long, Int>, Int> = emptyMap(),
        mmCounts: Map<Pair<Long, Int>, Int> = emptyMap()
    ): RoundState = RoundState(
        roundId = roundId,
        courseName = courseName,
        currentHole = currentHole,
        totalHoles = holes.size,
        holePars = holes.associate { it.number to it.par },
        startHole = startHole,
        players = players.map { player ->
            val playerHoleScores = scores.entries
                .filter { it.key.first == player.id }
                .associate { it.key.second to it.value }
            val totalThrows = playerHoleScores.values.sum()
            val parSoFar = holes
                .filter { hole -> playerHoleScores[hole.number] != null }
                .sumOf { it.par }
            PlayerState(
                playerId = player.id,
                name = player.name,
                holeScores = playerHoleScores,
                totalThrows = totalThrows,
                totalVsPar = totalThrows - parSoFar,
                obCounts = obCounts.entries
                    .filter { it.key.first == player.id }
                    .associate { it.key.second to it.value },
                c1xCounts = c1xCounts.entries
                    .filter { it.key.first == player.id }
                    .associate { it.key.second to it.value },
                c2Counts = c2Counts.entries
                    .filter { it.key.first == player.id }
                    .associate { it.key.second to it.value },
                mmCounts = mmCounts.entries
                    .filter { it.key.first == player.id }
                    .associate { it.key.second to it.value }
            )
        }
    )
}
