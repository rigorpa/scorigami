package com.scorigami.shared.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.scorigami.shared.db.dao.C1xDao
import com.scorigami.shared.db.dao.C2Dao
import com.scorigami.shared.db.dao.CourseDao
import com.scorigami.shared.db.dao.MmDao
import com.scorigami.shared.db.dao.ObDao
import com.scorigami.shared.db.dao.PlayerDao
import com.scorigami.shared.db.dao.RoundDao
import com.scorigami.shared.db.dao.ScoreDao
import com.scorigami.shared.db.entity.*

@Database(
    entities = [
        CourseEntity::class,
        HoleEntity::class,
        PlayerEntity::class,
        RoundEntity::class,
        RoundPlayerEntity::class,
        ScoreEntity::class,
        ObEntity::class,
        C1xEntity::class,
        C2Entity::class,
        MmEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao
    abstract fun playerDao(): PlayerDao
    abstract fun roundDao(): RoundDao
    abstract fun scoreDao(): ScoreDao
    abstract fun obDao(): ObDao
    abstract fun c1xDao(): C1xDao
    abstract fun c2Dao(): C2Dao
    abstract fun mmDao(): MmDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE holes ADD COLUMN distanceMeters INTEGER")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE holes RENAME COLUMN distanceMeters TO distanceFeet")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE holes ADD COLUMN notes TEXT")
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE players ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
            }
        }
        // The DDL must match Room's generated schema for ObEntity exactly (column types,
        // NOT NULL, PK order, FK actions, index name) or Room fails schema validation on open.
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ob_counts` (" +
                        "`roundId` INTEGER NOT NULL, " +
                        "`playerId` INTEGER NOT NULL, " +
                        "`holeNumber` INTEGER NOT NULL, " +
                        "`count` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`roundId`, `playerId`, `holeNumber`), " +
                        "FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ob_counts_roundId` ON `ob_counts` (`roundId`)"
                )
            }
        }
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `c1x_counts` (" +
                        "`roundId` INTEGER NOT NULL, " +
                        "`playerId` INTEGER NOT NULL, " +
                        "`holeNumber` INTEGER NOT NULL, " +
                        "`count` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`roundId`, `playerId`, `holeNumber`), " +
                        "FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_c1x_counts_roundId` ON `c1x_counts` (`roundId`)"
                )
            }
        }
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `c2_counts` (" +
                        "`roundId` INTEGER NOT NULL, " +
                        "`playerId` INTEGER NOT NULL, " +
                        "`holeNumber` INTEGER NOT NULL, " +
                        "`count` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`roundId`, `playerId`, `holeNumber`), " +
                        "FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_c2_counts_roundId` ON `c2_counts` (`roundId`)"
                )
            }
        }

        // Start hole chosen at Round Setup; existing rounds all started on hole 1
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE rounds ADD COLUMN startHole INTEGER NOT NULL DEFAULT 1")
            }
        }

        // One-time delivery of the newer default courses to installs whose DB already
        // existed (fresh installs get them from DatabaseSeeder instead — migrations don't
        // run on DB creation). A name that already exists is left untouched, and since this
        // runs only once, a default course the user later deletes stays deleted.
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                DatabaseSeeder.ALL_PAR3_COURSES.forEach { (name, holeCount) ->
                    val exists = database.query(
                        "SELECT 1 FROM courses WHERE name = ? LIMIT 1", arrayOf<Any?>(name)
                    ).use { it.moveToFirst() }
                    if (exists) return@forEach
                    database.execSQL(
                        "INSERT INTO courses (name, holeCount) VALUES (?, ?)",
                        arrayOf<Any?>(name, holeCount)
                    )
                    val courseId = database.query("SELECT last_insert_rowid()").use {
                        it.moveToFirst(); it.getLong(0)
                    }
                    for (number in 1..holeCount) {
                        database.execSQL(
                            "INSERT INTO holes (courseId, number, par) VALUES (?, ?, 3)",
                            arrayOf<Any?>(courseId, number)
                        )
                    }
                }
            }
        }

        // Tee sets: each tee layout is its own course row with a teeName. The existing
        // Los Colomos becomes the "White" tees and a "Red" tees course is added beside it.
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE courses ADD COLUMN teeName TEXT")
                val name = DatabaseSeeder.COLOMOS_NAME
                database.execSQL(
                    "UPDATE courses SET teeName = 'White' WHERE name = ? AND teeName IS NULL",
                    arrayOf<Any?>(name)
                )
                val redExists = database.query(
                    "SELECT 1 FROM courses WHERE name = ? AND teeName = ? LIMIT 1",
                    arrayOf<Any?>(name, DatabaseSeeder.COLOMOS_RED_TEE)
                ).use { it.moveToFirst() }
                if (redExists) return
                val pars = DatabaseSeeder.COLOMOS_RED_PARS
                database.execSQL(
                    "INSERT INTO courses (name, holeCount, teeName) VALUES (?, ?, ?)",
                    arrayOf<Any?>(name, pars.size, DatabaseSeeder.COLOMOS_RED_TEE)
                )
                val redId = database.query("SELECT last_insert_rowid()").use {
                    it.moveToFirst(); it.getLong(0)
                }
                pars.forEachIndexed { i, par ->
                    database.execSQL(
                        "INSERT INTO holes (courseId, number, par, notes) VALUES (?, ?, ?, ?)",
                        arrayOf<Any?>(redId, i + 1, par, DatabaseSeeder.COLOMOS_NOTES[i])
                    )
                }
            }
        }

        // Missed mandatories: `mm_counts`, an exact mirror of `ob_counts` (DDL must match
        // Room's generated schema for MmEntity exactly, as for MIGRATION_5_6)
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mm_counts` (" +
                        "`roundId` INTEGER NOT NULL, " +
                        "`playerId` INTEGER NOT NULL, " +
                        "`holeNumber` INTEGER NOT NULL, " +
                        "`count` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`roundId`, `playerId`, `holeNumber`), " +
                        "FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_mm_counts_roundId` ON `mm_counts` (`roundId`)"
                )
            }
        }
    }
}
