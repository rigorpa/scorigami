package com.scorigami.shared.db.dao

import androidx.room.*
import com.scorigami.shared.db.entity.MmEntity
import kotlinx.coroutines.flow.Flow

/** Missed-mandatory counts — mirrors [ObDao]. */
@Dao
interface MmDao {
    @Query("SELECT * FROM mm_counts WHERE roundId = :roundId")
    fun getMmForRound(roundId: Long): Flow<List<MmEntity>>

    @Query("SELECT * FROM mm_counts WHERE roundId = :roundId")
    suspend fun getMmForRoundSnapshot(roundId: Long): List<MmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMm(mm: MmEntity)

    @Query("DELETE FROM mm_counts WHERE roundId = :roundId AND playerId = :playerId AND holeNumber = :holeNumber")
    suspend fun deleteMm(roundId: Long, playerId: Long, holeNumber: Int)

    @Query("DELETE FROM mm_counts WHERE roundId = :roundId AND playerId = :playerId")
    suspend fun deleteMmForPlayer(roundId: Long, playerId: Long)
}
