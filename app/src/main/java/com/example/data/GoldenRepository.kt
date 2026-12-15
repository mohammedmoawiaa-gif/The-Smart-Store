package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ApprovalStatus
import com.example.model.Campaign
import com.example.model.CampaignStatus
import com.example.model.Redemption
import com.example.model.RedemptionStatus
import com.example.model.Report
import com.example.model.ReportStatus
import com.example.model.RoleMode
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.model.SubscriptionStatus
import com.example.model.SubscriptionTier
import com.example.model.SudanCity
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GoldenRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val ADMIN_EMAIL = "mohammedmoawiaa@gmail.com"
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يجب تسجيل الدخول عبر Google أولاً.")
    }

    // --- Real-time Observers ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.GET, path, uid) }
        )
    }

    fun observeApprovedStores(): Flow<List<Store>> = flow {
        val uid = requireUserId()
        val path = "stores"
        emitAll(
            db.collection("stores")
                .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.key)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMerchantStores(ownerId: String): Flow<List<Store>> = flow {
        val uid = requireUserId()
        check(uid == ownerId) { "جلسة المستخدم تغيرت." }
        val path = "stores"
        emitAll(
            db.collection("stores")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllStoresForAdmin(): Flow<List<Store>> = flow {
        val uid = requireUserId()
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "stores"
        emitAll(
            db.collection("stores")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeActiveCampaigns(): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        val path = "campaigns"
        emitAll(
            db.collection("campaigns")
                .whereEqualTo("campaignStatus", CampaignStatus.ACTIVE.key)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMerchantCampaigns(ownerId: String): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        check(uid == ownerId) { "جلسة المستخدم تغيرت." }
        val path = "campaigns"
        emitAll(
            db.collection("campaigns")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllCampaignsForAdmin(): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "campaigns"
        emitAll(
            db.collection("campaigns")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeUserRedemptions(userId: String): Flow<List<Redemption>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "users/$uid/redemptions"
        emitAll(
            db.collection("users").document(uid).collection("redemptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Redemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeReports(isAdmin: Boolean, userId: String): Flow<List<Report>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "reports"
        val query = if (isAdmin && isCurrentUserAdmin()) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Report::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    private fun logAndRethrowIfNeeded(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- User Profile & Privacy Settings ---

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanName = displayName.trim().take(80).ifBlank { "مستخدم Golden Smart" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "roleMode" to RoleMode.CUSTOMER.key,
                    "district" to "khartoum_riyadh",
                    "notificationsEnabled" to true,
                    "locationEnabled" to false,
                    "quietHoursStart" to 22L,
                    "quietHoursEnd" to 8L,
                    "maxDailyAlerts" to 3L,
                    "alertsReceivedToday" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        roleMode: RoleMode? = null,
        district: String? = null,
        notificationsEnabled: Boolean? = null,
        locationEnabled: Boolean? = null,
        quietHoursStart: Long? = null,
        quietHoursEnd: Long? = null,
        maxDailyAlerts: Long? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roleMode?.let { updates["roleMode"] = it.key }
            district?.let {
                require(it.isNotBlank() && it.length <= 64) { "المنطقة غير صالحة" }
                updates["district"] = it
            }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            locationEnabled?.let { updates["locationEnabled"] = it }
            quietHoursStart?.let {
                require(it in 0L..23L) { "ساعة البداية بين 0 و 23" }
                updates["quietHoursStart"] = it
            }
            quietHoursEnd?.let {
                require(it in 0L..23L) { "ساعة النهاية بين 0 و 23" }
                updates["quietHoursEnd"] = it
            }
            maxDailyAlerts?.let {
                require(it in 1L..10L) { "الحد اليومي بين 1 و 10" }
                updates["maxDailyAlerts"] = it
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            docPath = userDoc.path
            val redemptions = userDoc.collection("redemptions").get().await()
            for (doc in redemptions.documents) {
                doc.reference.delete().await()
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Merchant Stores ---

    suspend fun createStore(
        name: String,
        category: StoreCategory,
        city: SudanCity,
        district: String,
        addressNote: String,
        workingHours: String,
        contactPhone: String,
        latitude: Double,
        longitude: Double,
        geofenceRadiusMeters: Long,
        subscriptionTier: SubscriptionTier
    ): Result<String> {
        var docPath = "stores"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDistrict = district.trim()
            val cleanAddress = addressNote.trim()
            val cleanHours = workingHours.trim()
            val cleanPhone = contactPhone.trim()
            require(cleanName.length in 2..80) { "اسم المتجر يجب أن يكون بين 2 و 80 حرفاً" }
            require(cleanDistrict.length in 2..64) { "اسم الحي غير صالح" }
            require(cleanAddress.length in 2..200) { "وصف العنوان مطلوب (2 إلى 200 حرف)" }
            require(cleanHours.length in 2..80) { "ساعات العمل مطلوبة" }
            require(cleanPhone.length in 6..30) { "رقم التواصل غير صالح" }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "إحداثيات الموقع غير صالحة" }
            require(geofenceRadiusMeters in 100L..1000L) { "النطاق الجغرافي بين 100 و 1000 متر" }

            val docRef = db.collection("stores").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "name" to cleanName,
                "category" to category.key,
                "city" to city.key,
                "district" to cleanDistrict,
                "addressNote" to cleanAddress,
                "workingHours" to cleanHours,
                "contactPhone" to cleanPhone,
                "latitude" to latitude,
                "longitude" to longitude,
                "geofenceRadiusMeters" to geofenceRadiusMeters,
                "approvalStatus" to ApprovalStatus.PENDING.key,
                "subscriptionTier" to subscriptionTier.key,
                "subscriptionStatus" to SubscriptionStatus.TRIAL.key,
                "notificationsSentCount" to 0L,
                "notificationsOpenedCount" to 0L,
                "couponRedemptionsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitStorePaymentRef(
        storeId: String,
        tier: SubscriptionTier,
        paymentRef: String
    ): Result<Unit> {
        val docPath = "stores/$storeId"
        return try {
            requireUserId()
            require(storeId.isNotBlank()) { "معرف المتجر مطلوب" }
            val cleanRef = paymentRef.trim()
            require(cleanRef.length in 3..100) { "رقم المرجع/التحويل يجب أن يكون بين 3 و 100 حرف" }
            db.collection("stores").document(storeId).update(
                mapOf(
                    "subscriptionTier" to tier.key,
                    "paymentRef" to cleanRef,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminModerateStore(
        storeId: String,
        approvalStatus: ApprovalStatus,
        subscriptionTier: SubscriptionTier,
        subscriptionStatus: SubscriptionStatus,
        adminNote: String?
    ): Result<Unit> {
        val docPath = "stores/$storeId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "هذا الإجراء متاح لحساب الإدارة فقط." }
            val cleanNote = adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(250)
            val updates = mapOf(
                "approvalStatus" to approvalStatus.key,
                "subscriptionTier" to subscriptionTier.key,
                "subscriptionStatus" to subscriptionStatus.key,
                "adminNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("stores").document(storeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Promotional Campaigns & Coupons ---

    suspend fun createCampaign(
        store: Store,
        title: String,
        welcomeMessage: String,
        offerDetails: String,
        couponCode: String,
        terms: String,
        durationDays: Long
    ): Result<String> {
        var docPath = "campaigns"
        return try {
            val uid = requireUserId()
            check(store.ownerId == uid) { "لا يمكنك إنشاء حملة لمتجر لا تملكه" }
            val cleanTitle = title.trim()
            val cleanWelcome = welcomeMessage.trim()
            val cleanOffer = offerDetails.trim()
            val cleanCode = couponCode.trim().uppercase()
            val cleanTerms = terms.trim()
            require(cleanTitle.length in 3..80) { "عنوان الحملة بين 3 و 80 حرفاً" }
            require(cleanWelcome.length in 4..200) { "رسالة الترحيب بين 4 و 200 حرف" }
            require(cleanOffer.length in 4..300) { "تفاصيل العرض بين 4 و 300 حرف" }
            require(cleanCode.length in 3..24) { "رمز القسيمة بين 3 و 24 حرفاً" }
            require(cleanTerms.length in 3..250) { "شروط العرض بين 3 و 250 حرفاً" }
            require(durationDays in 1L..90L) { "مدة الحملة بين 1 و 90 يوماً" }

            val docRef = db.collection("campaigns").document()
            docPath = docRef.path
            val payload = mapOf(
                "storeId" to store.id,
                "storeName" to store.name,
                "ownerId" to uid,
                "category" to store.category,
                "city" to store.city,
                "title" to cleanTitle,
                "welcomeMessage" to cleanWelcome,
                "offerDetails" to cleanOffer,
                "couponCode" to cleanCode,
                "terms" to cleanTerms,
                "durationDays" to durationDays,
                "campaignStatus" to CampaignStatus.PENDING_REVIEW.key,
                "sentCount" to 0L,
                "openCount" to 0L,
                "redeemCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCampaignPause(campaignId: String, currentStatus: CampaignStatus): Result<Unit> {
        val docPath = "campaigns/$campaignId"
        return try {
            requireUserId()
            val nextStatus = when (currentStatus) {
                CampaignStatus.ACTIVE -> CampaignStatus.PAUSED
                CampaignStatus.PAUSED -> CampaignStatus.ACTIVE
                else -> throw IllegalStateException("يمكن إيقاف أو استئناف الحملات المعتمدة فقط")
            }
            db.collection("campaigns").document(campaignId).update(
                mapOf(
                    "campaignStatus" to nextStatus.key,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminModerateCampaign(
        campaignId: String,
        status: CampaignStatus,
        moderationNote: String?
    ): Result<Unit> {
        val docPath = "campaigns/$campaignId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "هذا الإجراء متاح لحساب الإدارة فقط." }
            val cleanNote = moderationNote?.trim()?.takeIf { it.isNotEmpty() }?.take(250)
            val updates = mapOf(
                "campaignStatus" to status.key,
                "moderationNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("campaigns").document(campaignId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Proximity Engagement & Coupon Redemption (Privacy-Isolated) ---

    suspend fun recordProximityInteraction(
        store: Store,
        campaign: Campaign,
        newStatus: RedemptionStatus
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/redemptions"
        return try {
            val uid = requireUserId()
            val redemptionDocId = campaign.id
            val redemptionRef = db.collection("users").document(uid)
                .collection("redemptions").document(redemptionDocId)
            docPath = redemptionRef.path

            val existing = redemptionRef.get().await()
            val prevStatus = existing.getString("redemptionStatus")?.let { RedemptionStatus.fromKey(it) }

            if (!existing.exists()) {
                redemptionRef.set(
                    mapOf(
                        "userId" to uid,
                        "storeId" to store.id,
                        "storeName" to store.name,
                        "campaignId" to campaign.id,
                        "couponCode" to campaign.couponCode,
                        "offerTitle" to campaign.title,
                        "redemptionStatus" to newStatus.key,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (prevStatus != newStatus && prevStatus != RedemptionStatus.REDEEMED) {
                redemptionRef.update(
                    mapOf(
                        "redemptionStatus" to newStatus.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Increment aggregated-only metrics on store and campaign (never exposes customer UID/location)
            val metricFieldStore = when (newStatus) {
                RedemptionStatus.NOTIFIED -> "notificationsSentCount"
                RedemptionStatus.OPENED -> "notificationsOpenedCount"
                RedemptionStatus.REDEEMED -> "couponRedemptionsCount"
            }
            val metricFieldCampaign = when (newStatus) {
                RedemptionStatus.NOTIFIED -> "sentCount"
                RedemptionStatus.OPENED -> "openCount"
                RedemptionStatus.REDEEMED -> "redeemCount"
            }

            if (prevStatus != newStatus && (prevStatus != RedemptionStatus.REDEEMED)) {
                db.collection("stores").document(store.id).update(
                    mapOf(
                        metricFieldStore to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                db.collection("campaigns").document(campaign.id).update(
                    mapOf(
                        metricFieldCampaign to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                if (newStatus == RedemptionStatus.NOTIFIED) {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "alertsReceivedToday" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Reports & Moderation ---

    suspend fun submitReport(
        storeId: String,
        campaignId: String,
        campaignTitle: String,
        reason: String
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            require(cleanReason.length in 5..300) { "سبب البلاغ يجب أن يكون بين 5 و 300 حرف" }
            val docRef = db.collection("reports").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "storeId" to storeId,
                    "campaignId" to campaignId,
                    "campaignTitle" to campaignTitle.take(80),
                    "reason" to cleanReason,
                    "reportStatus" to ReportStatus.OPEN.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(
        reportId: String,
        status: ReportStatus,
        resolution: String
    ): Result<Unit> {
        val docPath = "reports/$reportId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "هذا الإجراء متاح لحساب الإدارة فقط." }
            val cleanResolution = resolution.trim().take(300)
            db.collection("reports").document(reportId).update(
                mapOf(
                    "reportStatus" to status.key,
                    "adminResolution" to cleanResolution,
                    "updatedAt" to FieldValue.serverTimestamp()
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
}
