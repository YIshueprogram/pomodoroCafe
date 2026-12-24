package com.pomodoro.cafe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        DiaryEntity::class,
        ScheduleEntity::class,
        CardEntity::class,
        PlayerEntity::class,
        SongEntity::class,
        TimerSettingsEntity::class,
        FocusSessionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun diaryDao(): DiaryDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun cardDao(): CardDao
    abstract fun playerDao(): PlayerDao
    abstract fun songDao(): SongDao
    abstract fun timerSettingsDao(): TimerSettingsDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v2 -> v3：新增计时设置表与专注记录表，保留已有数据 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `timer_settings` (
                        `id` INTEGER NOT NULL,
                        `focusMinutes` INTEGER NOT NULL,
                        `shortBreakMinutes` INTEGER NOT NULL,
                        `longBreakMinutes` INTEGER NOT NULL,
                        `cycles` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_session` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * v3 -> v4：专注记录由分钟改为秒级精度，玩家表新增经验余秒字段。
         * 迁移时把旧的 durationMinutes * 60 转为 durationSeconds，历史学习统计不丢失。
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_session_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `focus_session_new` (`id`, `dateKey`, `durationSeconds`, `completedAt`)
                    SELECT `id`, `dateKey`, `durationMinutes` * 60, `completedAt` FROM `focus_session`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `focus_session`")
                db.execSQL("ALTER TABLE `focus_session_new` RENAME TO `focus_session`")
                db.execSQL(
                    "ALTER TABLE `player` ADD COLUMN `expRemainderSeconds` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * v4 -> v5：cards 表新增用户自制卡字段（作品/题材/是否自制），
         * 内置卡留空走 CardCatalog 静态映射，已有抽卡进度与自定义卡图不丢失。
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cards` ADD COLUMN `series` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cards` ADD COLUMN `genre` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cards` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pomodoro_cafe.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}
