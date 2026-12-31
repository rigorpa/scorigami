package com.scorigami.shared.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val holeCount: Int,
    /**
     * Tee set label ("White", "Red", …) when a course has more than one layout; null for a
     * single-layout course. Each tee set is its own course row sharing [name], so every
     * hole lookup by course id stays unchanged. Added in DB v11.
     */
    val teeName: String? = null
)

/** Name shown wherever a single course row is meant: "Los Colomos · Red", or just the name. */
val CourseEntity.displayName: String
    get() = teeName?.let { "$name · $it" } ?: name
