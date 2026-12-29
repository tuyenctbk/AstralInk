package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.ai.AiFeature
import com.example.data.ai.AiModelConfig
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CompatibilityRecord
import com.example.data.model.MoodCheckIn
import com.example.data.model.OracleReading
import com.example.data.model.SignatureReading
import com.example.data.model.UsageQuotaRecord
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class QuotaMutationType {
    DEDUCT,
    REFUND,
    CLAIM_GRACE,
    SET_ECO_LITE,
    RECORD_CASCADE
}

data class QuotaTransactionResult(
    val allowed: Boolean,
    val record: UsageQuotaRecord
)

sealed interface AccountDeletionOutcome {
    data object Success : AccountDeletionOutcome
    data object RequiresRecentLogin : AccountDeletionOutcome
    data class Failure(val message: String) : AccountDeletionOutcome
}

class AstralRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
    private val localGuestStore: LocalGuestStore? = null
) {
    constructor(context: Context) : this(
        db = runCatching {
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id).trim()
            if (databaseId.isBlank()) null else FirebaseFirestore.getInstance(databaseId)
        }.getOrNull(),
        auth = runCatching { Firebase.auth }.getOrNull(),
        localGuestStore = LocalGuestStore(context)
    )

    private fun isLocalGuest(userId: String? = null): Boolean =
        userId == LocalGuestStore.GUEST_USER_ID ||
            (auth?.currentUser == null && localGuestStore != null) ||
            db == null

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud Firestore is unavailable in offline mode.")

    private fun requireUserId(): String {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.profile)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid"
        emitAll(
            requireDb().collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeSignatureReadings(userId: String): Flow<List<SignatureReading>> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.signatures)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid/signatureReadings"
        emitAll(
            requireDb().collection("users").document(uid)
                .collection("signatureReadings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SignatureReading::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMoodCheckIns(userId: String): Flow<List<MoodCheckIn>> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.moodCheckIns)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid/moodCheckIns"
        emitAll(
            requireDb().collection("users").document(uid)
                .collection("moodCheckIns")
                .orderBy("dateIso", Query.Direction.DESCENDING)
                .limit(35)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MoodCheckIn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOracleReadings(userId: String): Flow<List<OracleReading>> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.oracles)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid/oracleReadings"
        emitAll(
            requireDb().collection("users").document(uid)
                .collection("oracleReadings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OracleReading::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCompatibilities(userId: String): Flow<List<CompatibilityRecord>> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.bonds)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid/compatibilities"
        emitAll(
            requireDb().collection("users").document(uid)
                .collection("compatibilities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompatibilityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateProfile(
        displayName: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        birthHour: Int,
        aiConsentAccepted: Boolean
    ): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            val safeYear = birthYear.coerceIn(1900, 2100)
            val safeMonth = birthMonth.coerceIn(1, 12)
            guest.saveProfile(
                displayName = displayName,
                birthYear = safeYear,
                birthMonth = safeMonth,
                birthDay = clampDayForMonth(safeYear, safeMonth, birthDay),
                birthHour = birthHour.coerceIn(0, 23),
                aiConsentAccepted = aiConsentAccepted
            )
            return Result.success(Unit)
        }
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().ifBlank { "Astral Seeker" }.take(80)
            val safeYear = birthYear.coerceIn(1900, 2100)
            val safeMonth = birthMonth.coerceIn(1, 12)
            val safeDay = clampDayForMonth(safeYear, safeMonth, birthDay)
            val safeHour = birthHour.coerceIn(0, 23)

            val docRef = requireDb().collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "birthYear" to safeYear,
                        "birthMonth" to safeMonth,
                        "birthDay" to safeDay,
                        "birthHour" to safeHour,
                        "aiConsentAccepted" to aiConsentAccepted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "birthYear" to safeYear,
                        "birthMonth" to safeMonth,
                        "birthDay" to safeDay,
                        "birthHour" to safeHour,
                        "aiConsentAccepted" to aiConsentAccepted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSignatureReading(
        fengShuiScore: Int,
        slantLabel: String,
        leadershipStyle: String,
        summary: String,
        energyLeaks: List<String>,
        makeoverTitles: List<String>,
        strokeCount: Int,
        avgVelocity: Double
    ): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.saveSignature(
                fengShuiScore, slantLabel, leadershipStyle, summary,
                energyLeaks, makeoverTitles, strokeCount, avgVelocity
            )
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/signatureReadings"
        return try {
            val uid = requireUserId()
            val docRef = requireDb().collection("users").document(uid).collection("signatureReadings").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "fengShuiScore" to fengShuiScore.coerceIn(0, 100),
                "slantLabel" to slantLabel.trim().ifBlank { "Balanced" }.take(40),
                "leadershipStyle" to leadershipStyle.trim().ifBlank { "Adaptive Leader" }.take(120),
                "summary" to summary.trim().ifBlank { "Signature analyzed." }.take(2000),
                "energyLeaks" to energyLeaks.map { it.take(180) }.take(8),
                "makeoverTitles" to makeoverTitles.map { it.take(100) }.take(5),
                "strokeCount" to strokeCount.coerceIn(1, 500),
                "avgVelocity" to avgVelocity.coerceIn(0.0, 50000.0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSignatureReading(readingId: String): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.deleteSignature(readingId)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/signatureReadings/$readingId"
        return try {
            val uid = requireUserId()
            require(readingId.isNotBlank()) { "Signature reading ID must not be blank" }
            val docRef = requireDb().collection("users").document(uid).collection("signatureReadings").document(readingId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOracleReading(
        mode: String,
        question: String,
        drawnSummary: String,
        interpretation: String,
        favorite: Boolean = false
    ): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.saveOracle(mode, question, drawnSummary, interpretation, favorite)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/oracleReadings"
        return try {
            val uid = requireUserId()
            val validMode = if (mode in setOf("TAROT", "ICHING", "SYNTHESIS", "DREAM", "CHAT")) mode else "TAROT"
            val docRef = requireDb().collection("users").document(uid).collection("oracleReadings").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "mode" to validMode,
                "question" to question.trim().ifBlank { "General guidance" }.take(400),
                "drawnSummary" to drawnSummary.trim().ifBlank { validMode }.take(400),
                "interpretation" to interpretation.trim().ifBlank { "Guidance generated." }.take(5000),
                "favorite" to favorite,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setOracleFavorite(readingId: String, favorite: Boolean): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.setOracleFavorite(readingId, favorite)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/oracleReadings/$readingId"
        return try {
            val uid = requireUserId()
            require(readingId.isNotBlank()) { "Reading ID must not be blank" }
            val docRef = requireDb().collection("users").document(uid).collection("oracleReadings").document(readingId)
            path = docRef.path
            docRef.update("favorite", favorite).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOracleReading(readingId: String): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.deleteOracle(readingId)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/oracleReadings/$readingId"
        return try {
            val uid = requireUserId()
            require(readingId.isNotBlank()) { "Reading ID must not be blank" }
            val docRef = requireDb().collection("users").document(uid).collection("oracleReadings").document(readingId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMoodCheckIn(
        dateIso: String,
        moodKey: String,
        energyScore: Int,
        note: String
    ): Result<Unit> {
        val cleanDate = dateIso.trim()
        if (!cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
            return Result.failure(IllegalArgumentException("Invalid dateIso format"))
        }
        val validMood = if (moodKey in setOf("RADIANT", "FOCUSED", "BALANCED", "REFLECTIVE", "DRAINED")) {
            moodKey
        } else {
            "BALANCED"
        }
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.saveMoodCheckIn(cleanDate, validMood, energyScore, note)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/moodCheckIns/$cleanDate"
        return try {
            val uid = requireUserId()
            val docRef = requireDb().collection("users").document(uid)
                .collection("moodCheckIns").document(cleanDate)
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "dateIso" to cleanDate,
                "moodKey" to validMood,
                "energyScore" to energyScore.coerceIn(0, 100),
                "note" to note.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCompatibility(
        partnerName: String,
        bondType: String,
        partnerBirthYear: Int,
        partnerBirthMonth: Int,
        partnerBirthDay: Int,
        overallScore: Int,
        astrologyScore: Int,
        baziScore: Int,
        numerologyScore: Int,
        resonanceTitle: String,
        aiInsight: String
    ): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            val safePartnerYear = partnerBirthYear.coerceIn(1900, 2100)
            val safePartnerMonth = partnerBirthMonth.coerceIn(1, 12)
            guest.saveBond(
                partnerName = partnerName,
                bondType = bondType,
                partnerBirthYear = safePartnerYear,
                partnerBirthMonth = safePartnerMonth,
                partnerBirthDay = clampDayForMonth(safePartnerYear, safePartnerMonth, partnerBirthDay),
                overallScore = overallScore,
                astrologyScore = astrologyScore,
                baziScore = baziScore,
                numerologyScore = numerologyScore,
                resonanceTitle = resonanceTitle,
                aiInsight = aiInsight
            )
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/compatibilities"
        return try {
            val uid = requireUserId()
            val validBond = if (bondType in setOf("ROMANTIC", "COFOUNDER", "FRIENDSHIP", "FAMILY")) bondType else "ROMANTIC"
            val docRef = requireDb().collection("users").document(uid).collection("compatibilities").document()
            path = docRef.path
            val safePartnerYear = partnerBirthYear.coerceIn(1900, 2100)
            val safePartnerMonth = partnerBirthMonth.coerceIn(1, 12)
            val safePartnerDay = clampDayForMonth(safePartnerYear, safePartnerMonth, partnerBirthDay)
            val payload = mapOf(
                "userId" to uid,
                "partnerName" to partnerName.trim().ifBlank { "Partner" }.take(80),
                "bondType" to validBond,
                "partnerBirthYear" to safePartnerYear,
                "partnerBirthMonth" to safePartnerMonth,
                "partnerBirthDay" to safePartnerDay,
                "overallScore" to overallScore.coerceIn(0, 100),
                "astrologyScore" to astrologyScore.coerceIn(0, 100),
                "baziScore" to baziScore.coerceIn(0, 100),
                "numerologyScore" to numerologyScore.coerceIn(0, 100),
                "resonanceTitle" to resonanceTitle.trim().ifBlank { "Harmonic Bond" }.take(80),
                "aiInsight" to aiInsight.trim().take(4000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompatibility(bondId: String): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.deleteBond(bondId)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/compatibilities/$bondId"
        return try {
            val uid = requireUserId()
            require(bondId.isNotBlank()) { "Compatibility ID must not be blank" }
            val docRef = requireDb().collection("users").document(uid).collection("compatibilities").document(bondId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun flagAiContent(
        featureSource: String,
        reason: String,
        excerpt: String
    ): Result<Unit> {
        if (isLocalGuest()) {
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/aiFlags"
        return try {
            val uid = requireUserId()
            val validSource = if (featureSource in setOf("SIGNATURE", "TAROT", "ICHING", "SYNTHESIS", "COMPATIBILITY", "DREAM", "CHAT")) {
                featureSource
            } else "SYNTHESIS"
            val docRef = requireDb().collection("users").document(uid).collection("aiFlags").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "featureSource" to validSource,
                "reason" to reason.trim().ifBlank { "User flagged AI output" }.take(200),
                "excerpt" to excerpt.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUsageQuota(userId: String): Flow<UsageQuotaRecord?> = flow {
        val guest = localGuestStore
        if (isLocalGuest(userId) && guest != null) {
            emitAll(guest.quota)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val docRef = requireDb().collection("users").document(uid).collection("usageQuota").document("daily")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) snapshot.toObject(UsageQuotaRecord::class.java) else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveUsageQuota(record: UsageQuotaRecord): Result<Unit> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            guest.saveQuota(record)
            return Result.success(Unit)
        }
        var path = "users/unauthenticated/usageQuota/daily"
        return try {
            val uid = requireUserId()
            val docRef = requireDb().collection("users").document(uid).collection("usageQuota").document("daily")
            path = docRef.path
            docRef.set(buildUsageQuotaPayload(uid, record)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Executes an atomic Firestore read-modify-write transaction on `users/{uid}/usageQuota/daily`.
     * Prevents race conditions across concurrent requests or multiple devices, handles daily
     * `dateIso` rollover while preserving `ecoLiteMode`, and strictly matches the 12-field schema
     * enforced by `firestore.rules`.
     */
    suspend fun runAtomicQuotaTransaction(
        dateIso: String,
        mutation: QuotaMutationType,
        feature: AiFeature? = null,
        cascadedToLite: Boolean = false,
        ecoLiteEnabled: Boolean = false
    ): Result<QuotaTransactionResult> {
        val guest = localGuestStore
        if (isLocalGuest() && guest != null) {
            return Result.success(
                guest.mutateQuota(
                    dateIso = dateIso,
                    mutation = mutation,
                    feature = feature,
                    cascadedToLite = cascadedToLite,
                    ecoLiteEnabled = ecoLiteEnabled
                )
            )
        }
        var path = "users/unauthenticated/usageQuota/daily"
        return try {
            val uid = requireUserId()
            val firestore = requireDb()
            val docRef = firestore.collection("users").document(uid).collection("usageQuota").document("daily")
            path = docRef.path

            val txResult = firestore.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val existing = if (snap.exists()) {
                    snap.toObject(UsageQuotaRecord::class.java)
                } else null

                val base = if (existing == null || existing.dateIso != dateIso) {
                    UsageQuotaRecord(
                        userId = uid,
                        dateIso = dateIso,
                        ecoLiteMode = existing?.ecoLiteMode ?: false
                    )
                } else {
                    existing.copy(userId = uid, dateIso = dateIso)
                }

                when (mutation) {
                    QuotaMutationType.DEDUCT -> {
                        val targetFeature = feature ?: AiFeature.SYNTHESIS
                        val totalUsed = base.synthesisUsed + base.visionUsed + base.oracleUsed +
                            base.chatUsed + base.dreamUsed
                        val dailyLimit = AiModelConfig.DAILY_BASE_QUOTA + base.bonusGraceCredits
                        if (totalUsed >= dailyLimit) {
                            return@runTransaction QuotaTransactionResult(allowed = false, record = base)
                        }
                        val next = applyFeatureDelta(base, targetFeature, delta = 1).let { r ->
                            if (cascadedToLite) {
                                r.copy(fallbackCascadeCount = (r.fallbackCascadeCount + 1).coerceAtMost(500))
                            } else r
                        }
                        transaction.set(docRef, buildUsageQuotaPayload(uid, next))
                        QuotaTransactionResult(allowed = true, record = next)
                    }

                    QuotaMutationType.REFUND -> {
                        val targetFeature = feature ?: AiFeature.SYNTHESIS
                        val next = applyFeatureDelta(base, targetFeature, delta = -1)
                        transaction.set(docRef, buildUsageQuotaPayload(uid, next))
                        QuotaTransactionResult(allowed = true, record = next)
                    }

                    QuotaMutationType.CLAIM_GRACE -> {
                        if (base.graceClaimed) {
                            return@runTransaction QuotaTransactionResult(allowed = false, record = base)
                        }
                        val next = base.copy(
                            bonusGraceCredits = (base.bonusGraceCredits + AiModelConfig.GRACE_CREDITS_AMOUNT)
                                .coerceIn(0, 10),
                            graceClaimed = true
                        )
                        transaction.set(docRef, buildUsageQuotaPayload(uid, next))
                        QuotaTransactionResult(allowed = true, record = next)
                    }

                    QuotaMutationType.SET_ECO_LITE -> {
                        val next = base.copy(ecoLiteMode = ecoLiteEnabled)
                        transaction.set(docRef, buildUsageQuotaPayload(uid, next))
                        QuotaTransactionResult(allowed = true, record = next)
                    }

                    QuotaMutationType.RECORD_CASCADE -> {
                        val next = base.copy(
                            fallbackCascadeCount = (base.fallbackCascadeCount + 1).coerceIn(0, 500)
                        )
                        transaction.set(docRef, buildUsageQuotaPayload(uid, next))
                        QuotaTransactionResult(allowed = true, record = next)
                    }
                }
            }.await()

            Result.success(txResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun applyFeatureDelta(
        record: UsageQuotaRecord,
        feature: AiFeature,
        delta: Int
    ): UsageQuotaRecord = when (feature) {
        AiFeature.SYNTHESIS -> record.copy(synthesisUsed = (record.synthesisUsed + delta).coerceIn(0, 500))
        AiFeature.VISION -> record.copy(visionUsed = (record.visionUsed + delta).coerceIn(0, 500))
        AiFeature.ORACLE -> record.copy(oracleUsed = (record.oracleUsed + delta).coerceIn(0, 500))
        AiFeature.CHAT -> record.copy(chatUsed = (record.chatUsed + delta).coerceIn(0, 500))
        AiFeature.DREAM -> record.copy(dreamUsed = (record.dreamUsed + delta).coerceIn(0, 500))
        AiFeature.TALISMAN -> record
    }

    private fun buildUsageQuotaPayload(uid: String, record: UsageQuotaRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "dateIso" to record.dateIso,
        "synthesisUsed" to record.synthesisUsed.coerceIn(0, 500),
        "visionUsed" to record.visionUsed.coerceIn(0, 500),
        "oracleUsed" to record.oracleUsed.coerceIn(0, 500),
        "chatUsed" to record.chatUsed.coerceIn(0, 500),
        "dreamUsed" to record.dreamUsed.coerceIn(0, 500),
        "bonusGraceCredits" to record.bonusGraceCredits.coerceIn(0, 10),
        "graceClaimed" to record.graceClaimed,
        "ecoLiteMode" to record.ecoLiteMode,
        "fallbackCascadeCount" to record.fallbackCascadeCount.coerceIn(0, 500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth?.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    /**
     * Permanently removes all user-owned Firestore documents (profile, signature scans,
     * oracle journal readings, saved bonds, AI content flags, and daily quota ledger)
     * and deletes the authenticated Firebase user account.
     */
    suspend fun deleteAllUserDataAndAccount(): AccountDeletionOutcome {
        val user = auth?.currentUser
        if (user == null) {
            val guest = localGuestStore
            if (guest != null) {
                guest.clearAll()
                return AccountDeletionOutcome.Success
            }
            return AccountDeletionOutcome.Failure("Not signed in.")
        }
        val uid = user.uid
        val firestore = db

        if (firestore != null) {
            val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
            if (lastSignIn > 0L && System.currentTimeMillis() - lastSignIn > 4 * 60 * 1000L) {
                return AccountDeletionOutcome.RequiresRecentLogin
            }
        }

        return try {
            if (firestore != null) {
                val userDoc = firestore.collection("users").document(uid)
                val subcollections = listOf("signatureReadings", "oracleReadings", "compatibilities", "aiFlags", "moodCheckIns")
                for (sub in subcollections) {
                    while (true) {
                        val snap = userDoc.collection(sub).limit(100).get().await()
                        if (snap.isEmpty) break
                        val batch = firestore.batch()
                        snap.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
                // Delete daily usage quota document if present
                try {
                    userDoc.collection("usageQuota").document("daily").delete().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best effort cleanup for optional quota document
                }
                // Delete root user profile document
                try {
                    userDoc.delete().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best effort cleanup for optional root document
                }
            }
            // Delete Firebase Authentication user record
            user.delete().await()
            localGuestStore?.clearAll()
            AccountDeletionOutcome.Success
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            AccountDeletionOutcome.RequiresRecentLogin
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            AccountDeletionOutcome.Failure(e.localizedMessage ?: "Account deletion failed.")
        }
    }

    private fun clampDayForMonth(year: Int, month: Int, day: Int): Int {
        val isLeap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
        val maxDay = when (month) {
            2 -> if (isLeap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day.coerceIn(1, maxDay)
    }
}
