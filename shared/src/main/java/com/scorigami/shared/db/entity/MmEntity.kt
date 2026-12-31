package com.scorigami.shared.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Missed-mandatory count per player per hole — an exact structural mirror of [ObEntity].
 * Purely informational (any penalty throw is already part of the entered score). A row exists
 * only while count > 0 (cleared counts are deleted, mirroring how zero scores are handled).
 */
@Entity(
    tableName = "mm_counts",
    primaryKeys = ["roundId", "playerId", "holeNumber"],
    foreignKeys = [ForeignKey(
        entity = RoundEntity::class,
        parentColumns = ["id"],
        childColumns = ["roundId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("roundId")]
)
data class MmEntity(
    val roundId: Long,
    val playerId: Long,
    val holeNumber: Int,
    val count: Int
)
