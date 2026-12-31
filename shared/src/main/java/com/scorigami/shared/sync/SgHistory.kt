package com.scorigami.shared.sync

import kotlinx.serialization.Serializable

/**
 * Serializable export of all completed rounds for sharing via .sghistory files.
 * Each round carries a full course snapshot (name + holes) so the file can be imported
 * on a device that has never seen the course — the importer recreates it by name.
 */
@Serializable
data class SgHistory(
    val version: Int = 1,
    val rounds: List<SgRound>
)

@Serializable
data class SgRound(
    val courseName: String,
    val startedAt: Long,
    val completedAt: Long,
    val holes: List<SgHole>,
    val players: List<SgRoundPlayer>,
    /** Tee set the round was played from; null for single-layout courses / older files. */
    val teeName: String? = null
)

@Serializable
data class SgRoundPlayer(
    val name: String,
    val order: Int,
    /** hole number → throws (JSON object keys are strings; kotlinx handles Int keys) */
    val scores: Map<Int, Int> = emptyMap(),
    val obCounts: Map<Int, Int> = emptyMap(),
    val c1xCounts: Map<Int, Int> = emptyMap(),
    val c2Counts: Map<Int, Int> = emptyMap(),
    val mmCounts: Map<Int, Int> = emptyMap()
)
