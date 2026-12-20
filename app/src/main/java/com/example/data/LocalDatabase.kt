package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val currency: String,
    val billingCycle: String,
    val nextBillingEpochDay: Long,
    val reminderDaysBefore: Long,
    val reminderEnabled: Boolean,
    val paused: Boolean,
    val isTrial: Boolean = false,
    val colorIndex: Long,
    val notes: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain(): Subscription = Subscription(
        id = id,
        name = name,
        category = category,
        price = price,
        currency = currency,
        billingCycle = billingCycle,
        nextBillingEpochDay = nextBillingEpochDay,
        reminderDaysBefore = reminderDaysBefore,
        reminderEnabled = reminderEnabled,
        paused = paused,
        isTrial = isTrial,
        colorIndex = colorIndex,
        notes = notes,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val monthlyBudget: Double = 0.0,
    val defaultCurrency: String = CurrencyCode.TRY.name,
    val notificationsEnabled: Boolean = true,
    val defaultReminderDaysBefore: Long = 3L,
) {
    fun toDomain(): UserSettings = UserSettings(
        monthlyBudget = monthlyBudget,
        defaultCurrency = defaultCurrency,
        notificationsEnabled = notificationsEnabled,
        defaultReminderDaysBefore = defaultReminderDaysBefore
    )
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY paused ASC, nextBillingEpochDay ASC")
    fun observeSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAllSubscriptionsOnce(): List<SubscriptionEntity>

    @Query("DELETE FROM subscriptions")
    suspend fun clearAllSubscriptions()

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getSubscriptionById(id: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(entity: SubscriptionEntity)

    @Query("UPDATE subscriptions SET paused = :paused, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updatePaused(id: String, paused: Boolean, updatedAt: Long)

    @Query("UPDATE subscriptions SET nextBillingEpochDay = :nextDay, isTrial = 0, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateNextBillingDay(id: String, nextDay: Long, updatedAt: Long)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun observeUserSettings(): Flow<UserSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserSettings(entity: UserSettingsEntity)
}

@Database(
    entities = [SubscriptionEntity::class, UserSettingsEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AbonemDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        @Volatile
        private var INSTANCE: AbonemDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN isTrial INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AbonemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AbonemDatabase::class.java,
                    "abonem_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
