package com.nebulatech.lumi.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nebulatech.lumi.data.local.dao.AppNotificationDao
import com.nebulatech.lumi.data.local.dao.BbtReadingDao
import com.nebulatech.lumi.data.local.dao.CustomSymptomDao
import com.nebulatech.lumi.data.local.dao.CycleDao
import com.nebulatech.lumi.data.local.dao.DailyLogDao
import com.nebulatech.lumi.data.local.dao.DailySymptomDao
import com.nebulatech.lumi.data.local.dao.HealthConditionDao
import com.nebulatech.lumi.data.local.dao.LhTestDao
import com.nebulatech.lumi.data.local.dao.NotificationSettingDao
import com.nebulatech.lumi.data.local.dao.UserDao
import com.nebulatech.lumi.data.local.dao.UserProfileDao
import com.nebulatech.lumi.data.local.entity.AppNotificationEntity
import com.nebulatech.lumi.data.local.entity.BbtReadingEntity
import com.nebulatech.lumi.data.local.entity.CustomSymptomEntity
import com.nebulatech.lumi.data.local.entity.CycleEntity
import com.nebulatech.lumi.data.local.entity.DailyLogEntity
import com.nebulatech.lumi.data.local.entity.DailySymptomEntity
import com.nebulatech.lumi.data.local.entity.HealthConditionEntity
import com.nebulatech.lumi.data.local.entity.LhTestEntity
import com.nebulatech.lumi.data.local.entity.NotificationSettingEntity
import com.nebulatech.lumi.data.local.entity.UserEntity
import com.nebulatech.lumi.data.local.entity.UserProfileEntity

@Database(
    entities = [
        UserEntity::class,
        UserProfileEntity::class,
        HealthConditionEntity::class,
        CycleEntity::class,
        DailyLogEntity::class,
        DailySymptomEntity::class,
        BbtReadingEntity::class,
        LhTestEntity::class,
        CustomSymptomEntity::class,
        NotificationSettingEntity::class,
        AppNotificationEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun healthConditionDao(): HealthConditionDao
    abstract fun cycleDao(): CycleDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun dailySymptomDao(): DailySymptomDao
    abstract fun bbtReadingDao(): BbtReadingDao
    abstract fun lhTestDao(): LhTestDao
    abstract fun customSymptomDao(): CustomSymptomDao
    abstract fun notificationSettingDao(): NotificationSettingDao
    abstract fun appNotificationDao(): AppNotificationDao

    companion object {
        const val DATABASE_NAME = "lumi.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_notifications` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `timeText` TEXT NOT NULL,
                        `isRead` INTEGER NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cycles` ADD COLUMN `isMissed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `sync_queue`")
            }
        }
    }
}
