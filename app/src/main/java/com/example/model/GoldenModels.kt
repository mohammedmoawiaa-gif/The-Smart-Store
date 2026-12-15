package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoleMode(val key: String, val labelAr: String) {
    CUSTOMER("customer", "العميل"),
    MERCHANT("merchant", "التاجر"),
    ADMIN("admin", "الإدارة");

    companion object {
        fun fromKey(raw: String?): RoleMode = entries.firstOrNull { it.key == raw } ?: CUSTOMER
    }
}

enum class StoreCategory(val key: String, val labelAr: String) {
    SUPERMARKET("supermarket", "محلات وسوبرماركت"),
    RESTAURANT("restaurant", "مطاعم وكافيهات"),
    PHARMACY("pharmacy", "صيدليات"),
    SERVICES("services", "مراكز خدمات");

    companion object {
        fun fromKey(raw: String?): StoreCategory = entries.firstOrNull { it.key == raw } ?: SUPERMARKET
    }
}

enum class SudanCity(val key: String, val labelAr: String) {
    KHARTOUM("khartoum", "الخرطوم"),
    OMDURMAN("omdurman", "أم درمان");

    companion object {
        fun fromKey(raw: String?): SudanCity = entries.firstOrNull { it.key == raw } ?: KHARTOUM
    }
}

enum class PilotDistrict(
    val key: String,
    val city: SudanCity,
    val labelAr: String,
    val lat: Double,
    val lng: Double
) {
    KHARTOUM_RIYADH("khartoum_riyadh", SudanCity.KHARTOUM, "الرياض - الخرطوم", 15.5685, 32.5758),
    KHARTOUM_AMARAT("khartoum_amarat", SudanCity.KHARTOUM, "العمارات - الخرطوم", 15.5812, 32.5484),
    KHARTOUM_ARABIC_MARKET("khartoum_souq", SudanCity.KHARTOUM, "السوق العربي - الخرطوم", 15.6024, 32.5262),
    OMDURMAN_MOHANDESEEN("omdurman_mohandeseen", SudanCity.OMDURMAN, "المهندسين - أم درمان", 15.6352, 32.4648),
    OMDURMAN_THAWRA("omdurman_thawra", SudanCity.OMDURMAN, "الثورة - أم درمان", 15.6895, 32.4792),
    OMDURMAN_BANAT("omdurman_banat", SudanCity.OMDURMAN, "بانت - أم درمان", 15.6438, 32.4795);

    companion object {
        fun fromKey(raw: String?): PilotDistrict = entries.firstOrNull { it.key == raw } ?: KHARTOUM_RIYADH
    }
}

enum class ApprovalStatus(val key: String, val labelAr: String) {
    PENDING("pending", "قيد المراجعة"),
    APPROVED("approved", "معتمد"),
    REJECTED("rejected", "مرفوض"),
    SUSPENDED("suspended", "موقوف");

    companion object {
        fun fromKey(raw: String?): ApprovalStatus = entries.firstOrNull { it.key == raw } ?: PENDING
    }
}

enum class SubscriptionTier(
    val key: String,
    val labelAr: String,
    val summaryAr: String,
    val guideUsdAr: String
) {
    STARTER(
        "starter",
        "Starter — الباقة الأساسية",
        "ملف نشاط + فرع واحد + حملة ترويجية بسيطة",
        "اشتراك شهري منخفض (تجريبي)"
    ),
    BUSINESS(
        "business",
        "Business — باقة الأعمال",
        "عدة حملات + قسائم خصم + تقارير مجمعة + أكثر من فرع",
        "اشتراك شهري متوسط (تجريبي)"
    ),
    ENTERPRISE(
        "enterprise",
        "Enterprise — باقة المؤسسات",
        "فروع متعددة + صلاحيات موظفين + تقارير متقدمة",
        "سعر تفاوضي حسب الفروع"
    );

    companion object {
        fun fromKey(raw: String?): SubscriptionTier = entries.firstOrNull { it.key == raw } ?: STARTER
    }
}

enum class SubscriptionStatus(val key: String, val labelAr: String) {
    TRIAL("trial", "فترة تجربة"),
    ACTIVE("active", "نشط ومؤكد"),
    EXPIRED("expired", "منتهي");

    companion object {
        fun fromKey(raw: String?): SubscriptionStatus = entries.firstOrNull { it.key == raw } ?: TRIAL
    }
}

enum class CampaignStatus(val key: String, val labelAr: String) {
    PENDING_REVIEW("pending_review", "بانتظار المراجعة"),
    ACTIVE("active", "نشطة"),
    PAUSED("paused", "متوقفة مؤقتاً"),
    REJECTED("rejected", "مرفوضة");

    companion object {
        fun fromKey(raw: String?): CampaignStatus = entries.firstOrNull { it.key == raw } ?: PENDING_REVIEW
    }
}

enum class RedemptionStatus(val key: String, val labelAr: String) {
    NOTIFIED("notified", "وصل إشعار القرب"),
    OPENED("opened", "تم فتح العرض"),
    REDEEMED("redeemed", "تم استخدام القسيمة");

    companion object {
        fun fromKey(raw: String?): RedemptionStatus = entries.firstOrNull { it.key == raw } ?: NOTIFIED
    }
}

enum class ReportStatus(val key: String, val labelAr: String) {
    OPEN("open", "مفتوح"),
    RESOLVED("resolved", "تمت المعالجة"),
    DISMISSED("dismissed", "مرفوض");

    companion object {
        fun fromKey(raw: String?): ReportStatus = entries.firstOrNull { it.key == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val roleMode: String = RoleMode.CUSTOMER.key,
    val district: String = PilotDistrict.KHARTOUM_RIYADH.key,
    val notificationsEnabled: Boolean = true,
    val locationEnabled: Boolean = false,
    val quietHoursStart: Long = 22L,
    val quietHoursEnd: Long = 8L,
    val maxDailyAlerts: Long = 3L,
    val alertsReceivedToday: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val category: String = StoreCategory.SUPERMARKET.key,
    val city: String = SudanCity.KHARTOUM.key,
    val district: String = "",
    val addressNote: String = "",
    val workingHours: String = "",
    val contactPhone: String = "",
    val latitude: Double = PilotDistrict.KHARTOUM_RIYADH.lat,
    val longitude: Double = PilotDistrict.KHARTOUM_RIYADH.lng,
    val geofenceRadiusMeters: Long = 250L,
    val approvalStatus: String = ApprovalStatus.PENDING.key,
    val subscriptionTier: String = SubscriptionTier.STARTER.key,
    val subscriptionStatus: String = SubscriptionStatus.TRIAL.key,
    val paymentRef: String? = null,
    val adminNote: String? = null,
    val notificationsSentCount: Long = 0L,
    val notificationsOpenedCount: Long = 0L,
    val couponRedemptionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val ownerId: String = "",
    val category: String = StoreCategory.SUPERMARKET.key,
    val city: String = SudanCity.KHARTOUM.key,
    val title: String = "",
    val welcomeMessage: String = "",
    val offerDetails: String = "",
    val couponCode: String = "",
    val terms: String = "",
    val durationDays: Long = 14L,
    val campaignStatus: String = CampaignStatus.PENDING_REVIEW.key,
    val moderationNote: String? = null,
    val sentCount: Long = 0L,
    val openCount: Long = 0L,
    val redeemCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Redemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val campaignId: String = "",
    val couponCode: String = "",
    val offerTitle: String = "",
    val redemptionStatus: String = RedemptionStatus.NOTIFIED.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Report(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val storeId: String = "",
    val campaignId: String = "",
    val campaignTitle: String = "",
    val reason: String = "",
    val reportStatus: String = ReportStatus.OPEN.key,
    val adminResolution: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object PharmacyComplianceGuard {
    private val restrictedMedicalTerms = listOf(
        "تشخيص", "يعالج", "علاج مضمون", "شفاء", "وصفة طبية", "روشتة",
        "مضاد حيوي", "مخدر", "منوم", "أدوية نفسية", "حقن", "جرعة دوائية",
        "diagnose", "prescription", "cure", "antibiotic"
    )

    fun findViolations(text: String): List<String> {
        val normalized = text.lowercase()
        return restrictedMedicalTerms.filter { normalized.contains(it) }
    }
}
