package com.example.petcare.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Pet::class,
        CareTask::class,
        CareHistory::class,
        WeightRecord::class,
        Vaccination::class,
        HealthRecord::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun careTaskDao(): CareTaskDao
    abstract fun weightDao(): WeightDao
    abstract fun vaccinationDao(): VaccinationDao
    abstract fun healthRecordDao(): HealthRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN dueDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN dueTime TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN completedAt TEXT")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN reminderDateTime TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE care_history ADD COLUMN category TEXT NOT NULL DEFAULT 'General'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pets ADD COLUMN breedTemperament TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pets ADD COLUMN breedLifespan TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pets ADD COLUMN breedWeightRange TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pets ADD COLUMN breedImageUrl TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weight_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        petId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        value REAL NOT NULL,
                        unit TEXT NOT NULL DEFAULT 'kg',
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN reminderLeadTime TEXT NOT NULL DEFAULT 'At due time'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vaccinations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        petId INTEGER NOT NULL,
                        vaccineName TEXT NOT NULL,
                        dateGiven TEXT NOT NULL,
                        nextDueDate TEXT NOT NULL DEFAULT '',
                        notes TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS health_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        petId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        date TEXT NOT NULL,
                        details TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val hasOldReminder = db.query("PRAGMA table_info(care_tasks)").use { cursor ->
                    val name = cursor.getColumnIndexOrThrow("name")
                    var found = false
                    while (cursor.moveToNext()) {
                        if (cursor.getString(name) == "nextReminder") found = true
                    }
                    found
                }
                if (!hasOldReminder) return

                db.execSQL("""CREATE TABLE care_tasks_v8 (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, petId INTEGER NOT NULL,
                    title TEXT NOT NULL, description TEXT NOT NULL, category TEXT NOT NULL,
                    frequency TEXT NOT NULL, dueDate TEXT NOT NULL, dueTime TEXT NOT NULL,
                    isCompleted INTEGER NOT NULL, completedAt TEXT, reminderDateTime TEXT NOT NULL,
                    reminderEnabled INTEGER NOT NULL, reminderLeadTime TEXT NOT NULL,
                    createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL
                )""")
                db.execSQL("""INSERT INTO care_tasks_v8
                    (id, petId, title, description, category, frequency, dueDate, dueTime,
                     isCompleted, completedAt, reminderDateTime, reminderEnabled, reminderLeadTime, createdAt, updatedAt)
                    SELECT id, petId, title, description, category, frequency,
                        CASE WHEN dueDate = '' THEN substr(COALESCE(nextReminder, ''), 1, 10) ELSE dueDate END,
                        CASE WHEN dueTime = '' THEN trim(substr(COALESCE(nextReminder, ''), 11)) ELSE dueTime END,
                        isCompleted, completedAt, COALESCE(NULLIF(reminderDateTime, ''), nextReminder, ''),
                        reminderEnabled, reminderLeadTime, createdAt, updatedAt FROM care_tasks
                """)
                db.execSQL("DROP TABLE care_tasks")
                db.execSQL("ALTER TABLE care_tasks_v8 RENAME TO care_tasks")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_history ADD COLUMN scheduledDate TEXT")
                db.execSQL("ALTER TABLE care_history ADD COLUMN scheduledTime TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE care_tasks ADD COLUMN assignedTo TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pet_care_database"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}