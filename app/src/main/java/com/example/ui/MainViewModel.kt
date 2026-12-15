package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GoldenRepository
import com.example.location.LocationHelper
import com.example.location.ProximityEngine
import com.example.location.ProximityNotificationHelper
import com.example.model.ApprovalStatus
import com.example.model.Campaign
import com.example.model.CampaignStatus
import com.example.model.PilotDistrict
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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StoreWithProximity(
    val store: Store,
    val distanceMeters: Int,
    val insideGeofence: Boolean,
    val activeCampaigns: List<Campaign>
)

data class ProximityScanSummary(
    val checkedStoresCount: Int,
    val insideGeofenceCount: Int,
    val alertsTriggeredCount: Int,
    val statusNote: String
)

class MainViewModel(
    private val repository: GoldenRepository,
    private val locationHelper: LocationHelper,
    private val notificationHelper: ProximityNotificationHelper,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    val isAdminAccount: Boolean = repository.isCurrentUserAdmin()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _selectedCity = MutableStateFlow<SudanCity?>(null)
    val selectedCity: StateFlow<SudanCity?> = _selectedCity.asStateFlow()

    private val _selectedCategory = MutableStateFlow<StoreCategory?>(null)
    val selectedCategory: StateFlow<StoreCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeCoordinates = MutableStateFlow(
        PilotDistrict.KHARTOUM_RIYADH.lat to PilotDistrict.KHARTOUM_RIYADH.lng
    )
    val activeCoordinates: StateFlow<Pair<Double, Double>> = _activeCoordinates.asStateFlow()

    private val _gpsActive = MutableStateFlow(false)
    val gpsActive: StateFlow<Boolean> = _gpsActive.asStateFlow()

    private val _lastScanSummary = MutableStateFlow<ProximityScanSummary?>(null)
    val lastScanSummary: StateFlow<ProximityScanSummary?> = _lastScanSummary.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState("تعذر تحميل ملف المستخدم")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val approvedStoresState: StateFlow<UiState<List<Store>>> = repository.observeApprovedStores()
        .asUiState("تعذر تحميل المتاجر المعتمدة")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeCampaignsState: StateFlow<UiState<List<Campaign>>> = repository.observeActiveCampaigns()
        .asUiState("تعذر تحميل العروض النشطة")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val merchantStoresState: StateFlow<UiState<List<Store>>> = repository.observeMerchantStores(currentUserId)
        .asUiState("تعذر تحميل متاجرك")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val merchantCampaignsState: StateFlow<UiState<List<Campaign>>> = repository.observeMerchantCampaigns(currentUserId)
        .asUiState("تعذر تحميل حملاتك")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminStoresState: StateFlow<UiState<List<Store>>> = repository.observeAllStoresForAdmin()
        .asUiState("تعذر تحميل قائمة المتاجر للإدارة")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminCampaignsState: StateFlow<UiState<List<Campaign>>> = repository.observeAllCampaignsForAdmin()
        .asUiState("تعذر تحميل الحملات للمراجعة")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userRedemptionsState: StateFlow<UiState<List<Redemption>>> = repository.observeUserRedemptions(currentUserId)
        .asUiState("تعذر تحميل سجل القسائم")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reportsState: StateFlow<UiState<List<Report>>> = repository.observeReports(isAdminAccount, currentUserId)
        .asUiState("تعذر تحميل البلاغات")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val nearbyStores: StateFlow<List<StoreWithProximity>> = combine(
        approvedStoresState,
        activeCampaignsState,
        activeCoordinates,
        selectedCity,
        selectedCategory,
        searchQuery
    ) { values ->
        val storesState = values[0] as UiState<List<Store>>
        val campaignsState = values[1] as UiState<List<Campaign>>
        val coords = values[2] as Pair<Double, Double>
        val cityFilter = values[3] as SudanCity?
        val catFilter = values[4] as StoreCategory?
        val query = (values[5] as String).trim()

        val stores = (storesState as? UiState.Success)?.data ?: emptyList()
        val campaigns = (campaignsState as? UiState.Success)?.data ?: emptyList()
        val campaignsByStore = campaigns.groupBy { it.storeId }

        stores
            .filter { store ->
                (cityFilter == null || store.city == cityFilter.key) &&
                    (catFilter == null || store.category == catFilter.key) &&
                    (query.isEmpty() ||
                        store.name.contains(query, ignoreCase = true) ||
                        store.district.contains(query, ignoreCase = true) ||
                        store.addressNote.contains(query, ignoreCase = true))
            }
            .map { store ->
                val dist = ProximityEngine.distanceMeters(
                    coords.first,
                    coords.second,
                    store.latitude,
                    store.longitude
                )
                StoreWithProximity(
                    store = store,
                    distanceMeters = dist,
                    insideGeofence = dist <= store.geofenceRadiusMeters,
                    activeCampaigns = campaignsByStore[store.id].orEmpty()
                )
            }
            .sortedBy { it.distanceMeters }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName)
                .onFailure { emitError(it, "تعذر تهيئة الملف الشخصي") }
            refreshLocationIfPermitted()
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainViewModel", fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    fun setCityFilter(city: SudanCity?) {
        _selectedCity.value = city
    }

    fun setCategoryFilter(category: StoreCategory?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDistrictReference(district: PilotDistrict) {
        _gpsActive.value = false
        _activeCoordinates.value = district.lat to district.lng
        viewModelScope.launch {
            repository.updateUserPreferences(district = district.key)
        }
        _snackbarEvents.tryEmit("تم تحديد موقع الاكتشاف: ${district.labelAr}")
    }

    fun refreshLocationIfPermitted() {
        viewModelScope.launch {
            if (locationHelper.hasLocationPermission()) {
                val coords = locationHelper.getCurrentCoordinates()
                if (coords != null) {
                    _activeCoordinates.value = coords
                    _gpsActive.value = true
                    repository.updateUserPreferences(locationEnabled = true)
                    return@launch
                }
            }
            _gpsActive.value = false
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(locationEnabled = granted)
            if (granted) {
                val coords = locationHelper.getCurrentCoordinates()
                if (coords != null) {
                    _activeCoordinates.value = coords
                    _gpsActive.value = true
                    _snackbarEvents.tryEmit("تم تفعيل الموقع الحالي لاكتشاف المتاجر القريبة")
                } else {
                    _snackbarEvents.tryEmit("تم منح الإذن — يمكنك اختيار الحي يدوياً إذا تعذّر GPS")
                }
            } else {
                _gpsActive.value = false
                _snackbarEvents.tryEmit("يمكنك الاستمرار بتصفح المتاجر باختيار الحي من القائمة")
            }
        }
    }

    fun runProximityGeofenceTest() {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
            val list = nearbyStores.value
            val inside = list.filter { it.insideGeofence && it.activeCampaigns.isNotEmpty() }

            if (!profile.notificationsEnabled) {
                _lastScanSummary.value = ProximityScanSummary(
                    checkedStoresCount = list.size,
                    insideGeofenceCount = inside.size,
                    alertsTriggeredCount = 0,
                    statusNote = "الإشعارات متوقفة من إعدادات الخصوصية — تم فحص النطاق دون إرسال تنبيهات."
                )
                return@launch
            }

            if (ProximityEngine.isInsideQuietHours(profile)) {
                _lastScanSummary.value = ProximityScanSummary(
                    checkedStoresCount = list.size,
                    insideGeofenceCount = inside.size,
                    alertsTriggeredCount = 0,
                    statusNote = "الوقت الحالي ضمن ساعات الهدوء (${profile.quietHoursStart}:00 - ${profile.quietHoursEnd}:00)."
                )
                return@launch
            }

            if (profile.alertsReceivedToday >= profile.maxDailyAlerts) {
                _lastScanSummary.value = ProximityScanSummary(
                    checkedStoresCount = list.size,
                    insideGeofenceCount = inside.size,
                    alertsTriggeredCount = 0,
                    statusNote = "تم بلوغ الحد اليومي للإشعارات (${profile.maxDailyAlerts}) لحماية راحتك."
                )
                return@launch
            }

            if (inside.isEmpty()) {
                _lastScanSummary.value = ProximityScanSummary(
                    checkedStoresCount = list.size,
                    insideGeofenceCount = 0,
                    alertsTriggeredCount = 0,
                    statusNote = "لا توجد متاجر معتمدة ذات حملات نشطة داخل النطاق الجغرافي لموقعك الحالي."
                )
                return@launch
            }

            var sent = 0
            for (item in inside.take(2)) {
                val campaign = item.activeCampaigns.first()
                notificationHelper.showProximityOfferNotification(item.store, campaign, item.distanceMeters)
                repository.recordProximityInteraction(item.store, campaign, RedemptionStatus.NOTIFIED)
                sent++
            }
            _lastScanSummary.value = ProximityScanSummary(
                checkedStoresCount = list.size,
                insideGeofenceCount = inside.size,
                alertsTriggeredCount = sent,
                statusNote = "تم اكتشاف ${inside.size} متاجر داخل النطاق وإرسال $sent إشعار ترحيبي بنجاح."
            )
            _snackbarEvents.tryEmit("تم اكتشاف $sent عرض قريب داخل النطاق الجغرافي")
        }
    }

    fun recordOfferOpened(store: Store, campaign: Campaign) {
        viewModelScope.launch {
            repository.recordProximityInteraction(store, campaign, RedemptionStatus.OPENED)
        }
    }

    fun redeemCoupon(store: Store, campaign: Campaign) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordProximityInteraction(store, campaign, RedemptionStatus.REDEEMED)
                .onSuccess {
                    _snackbarEvents.tryEmit("تم تفعيل القسيمة ${campaign.couponCode} بنجاح!")
                }
                .onFailure { emitError(it, "تعذر تفعيل القسيمة") }
            _isBusy.value = false
        }
    }

    fun submitReport(storeId: String, campaignId: String, campaignTitle: String, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitReport(storeId, campaignId, campaignTitle, reason)
                .onSuccess { _snackbarEvents.tryEmit("تم إرسال البلاغ لمراجعة الإدارة") }
                .onFailure { emitError(it, "تعذر إرسال البلاغ") }
            _isBusy.value = false
        }
    }

    fun updatePrivacySettings(
        notificationsEnabled: Boolean,
        locationEnabled: Boolean,
        quietHoursStart: Long,
        quietHoursEnd: Long,
        maxDailyAlerts: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserPreferences(
                notificationsEnabled = notificationsEnabled,
                locationEnabled = locationEnabled,
                quietHoursStart = quietHoursStart,
                quietHoursEnd = quietHoursEnd,
                maxDailyAlerts = maxDailyAlerts
            )
                .onSuccess { _snackbarEvents.tryEmit("تم حفظ إعدادات الخصوصية والإشعارات") }
                .onFailure { emitError(it, "تعذر حفظ الإعدادات") }
            _isBusy.value = false
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteUserAccountProfile()
                .onSuccess {
                    _snackbarEvents.tryEmit("تم حذف بيانات الحساب بنجاح")
                    onDeleted()
                }
                .onFailure { emitError(it, "تعذر حذف بيانات الحساب") }
            _isBusy.value = false
        }
    }

    // --- Merchant Actions ---

    fun createStore(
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
        subscriptionTier: SubscriptionTier,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createStore(
                name = name,
                category = category,
                city = city,
                district = district,
                addressNote = addressNote,
                workingHours = workingHours,
                contactPhone = contactPhone,
                latitude = latitude,
                longitude = longitude,
                geofenceRadiusMeters = geofenceRadiusMeters,
                subscriptionTier = subscriptionTier
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("تم إرسال النشاط التجاري للمراجعة والاعتماد")
                    onCreated()
                }
                .onFailure { emitError(it, "تعذر تسجيل النشاط التجاري") }
            _isBusy.value = false
        }
    }

    fun submitPaymentReference(storeId: String, tier: SubscriptionTier, paymentRef: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitStorePaymentRef(storeId, tier, paymentRef)
                .onSuccess { _snackbarEvents.tryEmit("تم إرسال رقم التحويل لتأكيد الاشتراك من الإدارة") }
                .onFailure { emitError(it, "تعذر إرسال المرجع") }
            _isBusy.value = false
        }
    }

    fun createCampaign(
        store: Store,
        title: String,
        welcomeMessage: String,
        offerDetails: String,
        couponCode: String,
        terms: String,
        durationDays: Long,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createCampaign(
                store = store,
                title = title,
                welcomeMessage = welcomeMessage,
                offerDetails = offerDetails,
                couponCode = couponCode,
                terms = terms,
                durationDays = durationDays
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("تم إرسال الحملة للمراجعة قبل النشر")
                    onCreated()
                }
                .onFailure { emitError(it, "تعذر إنشاء الحملة") }
            _isBusy.value = false
        }
    }

    fun toggleCampaignPause(campaign: Campaign) {
        viewModelScope.launch {
            val status = CampaignStatus.fromKey(campaign.campaignStatus)
            repository.toggleCampaignPause(campaign.id, status)
                .onSuccess {
                    val msg = if (status == CampaignStatus.ACTIVE) "تم إيقاف الحملة مؤقتاً" else "تم استئناف الحملة"
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { emitError(it, "تعذر تحديث حالة الحملة") }
        }
    }

    // --- Admin Actions ---

    fun adminModerateStore(
        storeId: String,
        approvalStatus: ApprovalStatus,
        subscriptionTier: SubscriptionTier,
        subscriptionStatus: SubscriptionStatus,
        adminNote: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminModerateStore(storeId, approvalStatus, subscriptionTier, subscriptionStatus, adminNote)
                .onSuccess { _snackbarEvents.tryEmit("تم تحديث حالة المتجر والاشتراك") }
                .onFailure { emitError(it, "تعذر تحديث حالة المتجر") }
            _isBusy.value = false
        }
    }

    fun adminModerateCampaign(campaignId: String, status: CampaignStatus, note: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminModerateCampaign(campaignId, status, note)
                .onSuccess { _snackbarEvents.tryEmit("تم تحديث حالة مراجعة الحملة") }
                .onFailure { emitError(it, "تعذر مراجعة الحملة") }
            _isBusy.value = false
        }
    }

    fun adminResolveReport(reportId: String, status: ReportStatus, resolution: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminResolveReport(reportId, status, resolution)
                .onSuccess { _snackbarEvents.tryEmit("تم تحديث حالة البلاغ") }
                .onFailure { emitError(it, "تعذر تحديث البلاغ") }
            _isBusy.value = false
        }
    }

    private fun emitError(throwable: Throwable, fallback: String) {
        _snackbarEvents.tryEmit(throwable.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback)
    }
}
