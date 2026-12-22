package com.gymhelper.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        IntervalProgram::class,
        IntervalDay::class,
        IntervalExercise::class,
        WeightProgram::class,
        WeightDay::class,
        WeightExercise::class,
        WeightSession::class,
        WeightSessionSet::class,
        IntervalSession::class,
        IntervalSessionPhase::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun intervalDao(): IntervalDao
    abstract fun weightDao(): WeightDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE interval_exercises ADD COLUMN durationSeconds INTEGER DEFAULT NULL",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE weight_days ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                // Keep the previous alphabetical order for existing days.
                db.execSQL(
                    """
                    UPDATE weight_days SET sortOrder = (
                        SELECT COUNT(*) FROM weight_days d2
                        WHERE d2.programId = weight_days.programId
                        AND (LOWER(d2.name) < LOWER(weight_days.name)
                            OR (LOWER(d2.name) = LOWER(weight_days.name) AND d2.id < weight_days.id))
                    )
                    """.trimIndent(),
                )
                db.execSQL("ALTER TABLE interval_days ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                // Keep the previous alphabetical order for existing days.
                db.execSQL(
                    """
                    UPDATE interval_days SET sortOrder = (
                        SELECT COUNT(*) FROM interval_days d2
                        WHERE d2.programId = interval_days.programId
                        AND (LOWER(d2.name) < LOWER(interval_days.name)
                            OR (LOWER(d2.name) = LOWER(interval_days.name) AND d2.id < interval_days.id))
                    )
                    """.trimIndent(),
                )
            }
        }

        /**
         * Saved weight workouts get their own copies of program, day and exercise names
         * and no longer cascade-delete with days and exercises, so history is kept.
         * SQLite cannot drop foreign keys, so both tables are rebuilt and every row is
         * copied. Interval workouts get new tables.
         */
        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `weight_session_sets` RENAME TO `weight_session_sets_old`")
                db.execSQL("ALTER TABLE `weight_sessions` RENAME TO `weight_sessions_old`")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weight_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`dayId` INTEGER NOT NULL, `programName` TEXT NOT NULL DEFAULT '', " +
                        "`dayName` TEXT NOT NULL DEFAULT '', `startedAtEpochMs` INTEGER, " +
                        "`completedAtEpochMs` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weight_session_sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`sessionId` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, " +
                        "`exerciseName` TEXT NOT NULL DEFAULT '', `exercisePosition` INTEGER NOT NULL DEFAULT 0, " +
                        "`reps` INTEGER, `setNumber` INTEGER NOT NULL, `weightKg` REAL NOT NULL, " +
                        "FOREIGN KEY(`sessionId`) REFERENCES `weight_sessions`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    """
                    INSERT INTO `weight_sessions`
                        (id, dayId, programName, dayName, startedAtEpochMs, completedAtEpochMs)
                    SELECT s.id, s.dayId, COALESCE(p.name, ''), COALESCE(d.name, ''), NULL, s.completedAtEpochMs
                    FROM `weight_sessions_old` s
                    LEFT JOIN `weight_days` d ON d.id = s.dayId
                    LEFT JOIN `weight_programs` p ON p.id = d.programId
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `weight_session_sets`
                        (id, sessionId, exerciseId, exerciseName, exercisePosition, reps, setNumber, weightKg)
                    SELECT ss.id, ss.sessionId, ss.exerciseId, COALESCE(e.name, ''), COALESCE(e.sortOrder, 0),
                        e.reps, ss.setNumber, ss.weightKg
                    FROM `weight_session_sets_old` ss
                    LEFT JOIN `weight_exercises` e ON e.id = ss.exerciseId
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `weight_session_sets_old`")
                db.execSQL("DROP TABLE `weight_sessions_old`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_weight_session_sets_sessionId` " +
                        "ON `weight_session_sets` (`sessionId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_weight_session_sets_exerciseId` " +
                        "ON `weight_session_sets` (`exerciseId`)",
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `interval_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`dayId` INTEGER NOT NULL, `programName` TEXT NOT NULL, `dayName` TEXT NOT NULL, " +
                        "`startedAtEpochMs` INTEGER NOT NULL, `completedAtEpochMs` INTEGER NOT NULL, " +
                        "`stoppedEarly` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `interval_session_phases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`sessionId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `kind` TEXT NOT NULL, " +
                        "`label` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `activeSeconds` INTEGER NOT NULL, " +
                        "`pausedMs` INTEGER NOT NULL, `pauseCount` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`sessionId`) REFERENCES `interval_sessions`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_interval_session_phases_sessionId` " +
                        "ON `interval_session_phases` (`sessionId`)",
                )
            }
        }

        /** Every upgrade step, oldest first. */
        internal val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gym_helper.db",
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build().also { instance = it }
            }
        }
    }
}
