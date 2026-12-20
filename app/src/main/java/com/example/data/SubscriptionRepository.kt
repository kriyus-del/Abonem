package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

interface SubscriptionDataSource {
    val isCloudBacked: Boolean
    fun observeSubscriptions(): Flow<List<Subscription>>
    fun observeUserSettings(): Flow<UserSettings>
    suspend fun saveUserSettings(
        monthlyBudget: Double,
        defaultCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        defaultReminderDaysBefore: Long,
    ): Result<Unit>

    suspend fun addSubscription(
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit>

    suspend fun updateSubscription(
        subscriptionId: String,
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        paused: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit>

    suspend fun togglePaused(subscriptionId: String, paused: Boolean): Result<Unit>
    suspend fun markRenewed(subscriptionId: String, nextBillingEpochDay: Long): Result<Unit>
    suspend fun deleteSubscription(subscriptionId: String): Result<Unit>
}

/** Room-backed local data source for Guest (account-free) mode. Makes zero Firestore calls. */
class LocalSubscriptionRepository(
    private val dao: SubscriptionDao,
) : SubscriptionDataSource {
    override val isCloudBacked: Boolean = false

    override fun observeSubscriptions(): Flow<List<Subscription>> =
        dao.observeSubscriptions().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeUserSettings(): Flow<UserSettings> =
        dao.observeUserSettings().map { entity ->
            entity?.toDomain() ?: UserSettings()
        }

    override suspend fun saveUserSettings(
        monthlyBudget: Double,
        defaultCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        defaultReminderDaysBefore: Long,
    ): Result<Unit> = try {
        dao.upsertUserSettings(
            UserSettingsEntity(
                id = 1,
                monthlyBudget = monthlyBudget.coerceIn(0.0, 10_000_000.0),
                defaultCurrency = defaultCurrency.name,
                notificationsEnabled = notificationsEnabled,
                defaultReminderDaysBefore = defaultReminderDaysBefore.coerceIn(0L, 30L)
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun addSubscription(
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit> = try {
        val trimmedName = name.trim()
        require(trimmedName.length in 1..80) { "Name must be 1-80 characters." }
        require(price > 0.0 && price <= 1_000_000.0) { "Invalid price." }
        val now = System.currentTimeMillis()
        dao.upsertSubscription(
            SubscriptionEntity(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                category = category.name,
                price = price,
                currency = currency.name,
                billingCycle = billingCycle.name,
                nextBillingEpochDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L),
                reminderDaysBefore = reminderDaysBefore.coerceIn(0L, 30L),
                reminderEnabled = reminderEnabled,
                paused = false,
                isTrial = isTrial,
                colorIndex = colorIndex.coerceIn(0, 7).toLong(),
                notes = notes?.trim()?.take(300)?.ifBlank { null },
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateSubscription(
        subscriptionId: String,
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        paused: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit> = try {
        require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
        val trimmedName = name.trim()
        require(trimmedName.length in 1..80) { "Name must be 1-80 characters." }
        require(price > 0.0 && price <= 1_000_000.0) { "Invalid price." }
        val now = System.currentTimeMillis()
        val existing = dao.getSubscriptionById(subscriptionId)
        dao.upsertSubscription(
            SubscriptionEntity(
                id = subscriptionId,
                name = trimmedName,
                category = category.name,
                price = price,
                currency = currency.name,
                billingCycle = billingCycle.name,
                nextBillingEpochDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L),
                reminderDaysBefore = reminderDaysBefore.coerceIn(0L, 30L),
                reminderEnabled = reminderEnabled,
                paused = paused,
                isTrial = isTrial,
                colorIndex = colorIndex.coerceIn(0, 7).toLong(),
                notes = notes?.trim()?.take(300)?.ifBlank { null },
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun togglePaused(
        subscriptionId: String,
        paused: Boolean,
    ): Result<Unit> = try {
        require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
        dao.updatePaused(subscriptionId, paused, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun markRenewed(
        subscriptionId: String,
        nextBillingEpochDay: Long,
    ): Result<Unit> = try {
        require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
        dao.updateNextBillingDay(
            id = subscriptionId,
            nextDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L),
            updatedAt = System.currentTimeMillis()
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteSubscription(subscriptionId: String): Result<Unit> = try {
        require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
        dao.deleteById(subscriptionId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

@Keep
@IgnoreExtraProperties
internal data class FirestoreSubscriptionDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = SubscriptionCategory.ENTERTAINMENT.name,
    val price: Double = 0.0,
    val currency: String = CurrencyCode.TRY.name,
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val nextBillingEpochDay: Long = DateHelper.todayEpochDay(),
    val reminderDaysBefore: Long = 3L,
    val reminderEnabled: Boolean = true,
    val paused: Boolean = false,
    val isTrial: Boolean = false,
    val colorIndex: Long = 0L,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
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
        createdAtMillis = createdAt?.toDate()?.time ?: 0L,
        updatedAtMillis = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
internal data class FirestoreUserSettingsDto(
    val userId: String = "",
    val monthlyBudget: Double = 0.0,
    val defaultCurrency: String = CurrencyCode.TRY.name,
    val notificationsEnabled: Boolean = true,
    val defaultReminderDaysBefore: Long = 3L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): UserSettings = UserSettings(
        monthlyBudget = monthlyBudget,
        defaultCurrency = defaultCurrency,
        notificationsEnabled = notificationsEnabled,
        defaultReminderDaysBefore = defaultReminderDaysBefore
    )
}

/**
 * Firestore-backed cloud data source for Google Signed-In users.
 * Always receives a FirebaseFirestore instance created with R.string.firestore_database_id.
 */
class CloudSubscriptionRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) : SubscriptionDataSource {
    override val isCloudBacked: Boolean = true

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        check(uid == userId) {
            "Signed-in user changed; refusing cross-user Firestore operation."
        }
        return uid
    }

    override fun observeSubscriptions(): Flow<List<Subscription>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreSubscriptionDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeUserSettings(): Flow<UserSettings> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users")
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreUserSettingsDto::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain() ?: UserSettings()
                    } else {
                        UserSettings()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveUserSettings(
        monthlyBudget: Double,
        defaultCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        defaultReminderDaysBefore: Long,
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            val clampedBudget = monthlyBudget.coerceIn(0.0, 10_000_000.0)
            val clampedDays = defaultReminderDaysBefore.coerceIn(0L, 30L)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "monthlyBudget" to clampedBudget,
                        "defaultCurrency" to defaultCurrency.name,
                        "notificationsEnabled" to notificationsEnabled,
                        "defaultReminderDaysBefore" to clampedDays,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthlyBudget" to clampedBudget,
                        "defaultCurrency" to defaultCurrency.name,
                        "notificationsEnabled" to notificationsEnabled,
                        "defaultReminderDaysBefore" to clampedDays,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addSubscription(
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            require(trimmedName.length in 1..80) { "Name must be 1-80 characters." }
            require(price > 0.0 && price <= 1_000_000.0) { "Invalid price." }
            val clampedDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L)
            val clampedReminder = reminderDaysBefore.coerceIn(0L, 30L)
            val clampedColor = colorIndex.coerceIn(0, 7).toLong()
            val cleanNotes = notes?.trim()?.take(300)?.ifBlank { null }

            val docRef = db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .document()
            docPath = docRef.path

            @Suppress("UNCHECKED_CAST")
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to trimmedName,
                "category" to category.name,
                "price" to price,
                "currency" to currency.name,
                "billingCycle" to billingCycle.name,
                "nextBillingEpochDay" to clampedDay,
                "reminderDaysBefore" to clampedReminder,
                "reminderEnabled" to reminderEnabled,
                "paused" to false,
                "isTrial" to isTrial,
                "colorIndex" to clampedColor,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateSubscription(
        subscriptionId: String,
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        paused: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
            val trimmedName = name.trim()
            require(trimmedName.length in 1..80) { "Name must be 1-80 characters." }
            require(price > 0.0 && price <= 1_000_000.0) { "Invalid price." }
            val clampedDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L)
            val clampedReminder = reminderDaysBefore.coerceIn(0L, 30L)
            val clampedColor = colorIndex.coerceIn(0, 7).toLong()
            val cleanNotes = notes?.trim()?.take(300).orEmpty()

            val docRef = db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .document(subscriptionId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "name" to trimmedName,
                    "category" to category.name,
                    "price" to price,
                    "currency" to currency.name,
                    "billingCycle" to billingCycle.name,
                    "nextBillingEpochDay" to clampedDay,
                    "reminderDaysBefore" to clampedReminder,
                    "reminderEnabled" to reminderEnabled,
                    "paused" to paused,
                    "isTrial" to isTrial,
                    "colorIndex" to clampedColor,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun togglePaused(
        subscriptionId: String,
        paused: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .document(subscriptionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "paused" to paused,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun markRenewed(
        subscriptionId: String,
        nextBillingEpochDay: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
            val clampedDay = nextBillingEpochDay.coerceIn(18_000L, 60_000L)
            val docRef = db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .document(subscriptionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "nextBillingEpochDay" to clampedDay,
                    "isTrial" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSubscription(subscriptionId: String): Result<Unit> {
        var docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId()
            require(subscriptionId.isNotBlank()) { "Invalid subscription ID." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("subscriptions")
                .document(subscriptionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /** Migrates any subscriptions created locally during guest mode into the user's Firestore account. */
    suspend fun migrateLocalSubscriptionsIfNeeded(localDao: SubscriptionDao): Int {
        val localItems = localDao.getAllSubscriptionsOnce()
        if (localItems.isEmpty()) return 0
        var migrated = 0
        for (entity in localItems) {
            val sub = entity.toDomain()
            val result = addSubscription(
                name = sub.name,
                category = sub.categoryEnum,
                price = sub.price,
                currency = sub.currencyEnum,
                billingCycle = sub.billingCycleEnum,
                nextBillingEpochDay = sub.nextBillingEpochDay,
                reminderDaysBefore = sub.reminderDaysBefore,
                reminderEnabled = sub.reminderEnabled,
                isTrial = sub.isTrial,
                colorIndex = sub.colorIndex.toInt(),
                notes = sub.notes
            )
            if (result.isSuccess) {
                migrated++
            }
        }
        if (migrated == localItems.size) {
            localDao.clearAllSubscriptions()
        }
        return migrated
    }
}
