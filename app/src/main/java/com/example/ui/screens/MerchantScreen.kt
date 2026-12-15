package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ApprovalStatus
import com.example.model.Campaign
import com.example.model.CampaignStatus
import com.example.model.PharmacyComplianceGuard
import com.example.model.PilotDistrict
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.model.SubscriptionStatus
import com.example.model.SubscriptionTier
import com.example.model.SudanCity
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.approvalColor
import com.example.ui.components.campaignStatusColor
import com.example.ui.components.subscriptionColor
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToLong

@Composable
fun MerchantScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val storesState by viewModel.merchantStoresState.collectAsStateWithLifecycle()
    val campaignsState by viewModel.merchantCampaignsState.collectAsStateWithLifecycle()
    val activeCoordinates by viewModel.activeCoordinates.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var showCreateStoreDialog by remember { mutableStateOf(false) }
    var campaignTargetStore by remember { mutableStateOf<Store?>(null) }
    var paymentTargetStore by remember { mutableStateOf<Store?>(null) }

    val stores = (storesState as? UiState.Success)?.data ?: emptyList()
    val campaigns = (campaignsState as? UiState.Success)?.data ?: emptyList()

    val totalSent = stores.sumOf { it.notificationsSentCount }
    val totalOpened = stores.sumOf { it.notificationsOpenedCount }
    val totalRedeemed = stores.sumOf { it.couponRedemptionsCount }
    val openRate = if (totalSent > 0) "${((totalOpened * 100) / totalSent)}%" else "0%"

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header & Privacy Notice
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "لوحة التاجر والأنشطة التجارية",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "أضف فروعك، وحدد النطاق الجغرافي، وأطلق عروضاً ترحيبية",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showCreateStoreDialog = true },
                                modifier = Modifier.testTag("merchant_add_store_button")
                            ) {
                                Icon(Icons.Filled.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نشاط جديد")
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "إحصائيات مجمعة فقط: لا تكشف المنصة سجل تحركات العملاء أو هويتهم للتجار.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Aggregated Analytics Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPillCard(
                        label = "إشعارات وصلت",
                        value = totalSent.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "معدل الفتح",
                        value = openRate,
                        accent = StatusInfo,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "استخدام القسائم",
                        value = totalRedeemed.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. My Stores Section
            item {
                Text(
                    text = "الفروع والأنشطة المسجلة (${stores.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            when (storesState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(
                        text = (storesState as UiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                is UiState.Success -> {
                    if (stores.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("لم تسجّل أي نشاط تجاري بعد", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "سجّل متجرك أو مطعمك أو صيدليتك في الخرطوم أو أم درمان لتتم مراجعته وتفعيل النطاق الجغرافي.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(stores, key = { it.id }) { store ->
                            MerchantStoreCard(
                                store = store,
                                onCreateCampaign = { campaignTargetStore = store },
                                onManageSubscription = { paymentTargetStore = store }
                            )
                        }
                    }
                }
            }

            // 4. Merchant Campaigns Section
            item {
                Text(
                    text = "الحملات والعروض الترويجية (${campaigns.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (campaigns.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لا توجد حملات حالياً. بعد تسجيل فرعك، اضغط على \"حملة جديدة\" لإعداد رسالة ترحيب وكوبون خصم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(campaigns, key = { it.id }) { campaign ->
                    MerchantCampaignCard(
                        campaign = campaign,
                        onTogglePause = { viewModel.toggleCampaignPause(campaign) }
                    )
                }
            }
        }
    }

    if (showCreateStoreDialog) {
        CreateStoreDialog(
            currentGpsCoordinates = activeCoordinates,
            isBusy = isBusy,
            onDismiss = { showCreateStoreDialog = false },
            onSubmit = { name, category, city, district, address, hours, phone, lat, lng, radius, tier ->
                viewModel.createStore(
                    name = name,
                    category = category,
                    city = city,
                    district = district,
                    addressNote = address,
                    workingHours = hours,
                    contactPhone = phone,
                    latitude = lat,
                    longitude = lng,
                    geofenceRadiusMeters = radius,
                    subscriptionTier = tier,
                    onCreated = { showCreateStoreDialog = false }
                )
            }
        )
    }

    campaignTargetStore?.let { store ->
        CreateCampaignDialog(
            store = store,
            isBusy = isBusy,
            onDismiss = { campaignTargetStore = null },
            onSubmit = { title, welcome, offer, code, terms, days ->
                viewModel.createCampaign(
                    store = store,
                    title = title,
                    welcomeMessage = welcome,
                    offerDetails = offer,
                    couponCode = code,
                    terms = terms,
                    durationDays = days,
                    onCreated = { campaignTargetStore = null }
                )
            }
        )
    }

    paymentTargetStore?.let { store ->
        ManualSubscriptionDialog(
            store = store,
            isBusy = isBusy,
            onDismiss = { paymentTargetStore = null },
            onSubmit = { tier, ref ->
                viewModel.submitPaymentReference(store.id, tier, ref)
                paymentTargetStore = null
            }
        )
    }
}

@Composable
private fun MerchantStoreCard(
    store: Store,
    onCreateCampaign: () -> Unit,
    onManageSubscription: () -> Unit
) {
    val approval = ApprovalStatus.fromKey(store.approvalStatus)
    val subStatus = SubscriptionStatus.fromKey(store.subscriptionStatus)
    val subTier = SubscriptionTier.fromKey(store.subscriptionTier)
    val city = SudanCity.fromKey(store.city)
    val category = StoreCategory.fromKey(store.category)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = store.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${category.labelAr} • ${city.labelAr} - ${store.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(text = approval.labelAr, color = approvalColor(approval))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(text = subTier.labelAr.substringBefore(" —"), color = MaterialTheme.colorScheme.primary)
                StatusBadge(text = subStatus.labelAr, color = subscriptionColor(subStatus))
                StatusBadge(text = "نطاق ${store.geofenceRadiusMeters} م", color = MaterialTheme.colorScheme.secondary)
            }

            if (!store.adminNote.isNullOrBlank()) {
                Surface(
                    color = StatusWarning.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ملاحظة الإدارة: ${store.adminNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!store.paymentRef.isNullOrBlank()) {
                Text(
                    text = "مرجع التحويل المرسل: ${store.paymentRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onManageSubscription,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("الباقة والدفع")
                }
                Button(
                    onClick = onCreateCampaign,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_campaign_for_${store.id}")
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حملة جديدة")
                }
            }
        }
    }
}

@Composable
private fun MerchantCampaignCard(
    campaign: Campaign,
    onTogglePause: () -> Unit
) {
    val status = CampaignStatus.fromKey(campaign.campaignStatus)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = campaign.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${campaign.storeName} • كود: ${campaign.couponCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(text = status.labelAr, color = campaignStatusColor(status))
            }

            Text(text = campaign.welcomeMessage, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "وصول: ${campaign.sentCount} • فتح: ${campaign.openCount} • استخدام: ${campaign.redeemCount}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (!campaign.moderationNote.isNullOrBlank()) {
                Text(
                    text = "ملاحظة المراجعة: ${campaign.moderationNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarning
                )
            }

            if (status == CampaignStatus.ACTIVE || status == CampaignStatus.PAUSED) {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (status == CampaignStatus.ACTIVE) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (status == CampaignStatus.ACTIVE) "إيقاف الحملة مؤقتاً" else "استئناف الحملة")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateStoreDialog(
    currentGpsCoordinates: Pair<Double, Double>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: StoreCategory,
        city: SudanCity,
        district: String,
        address: String,
        hours: String,
        phone: String,
        lat: Double,
        lng: Double,
        radius: Long,
        tier: SubscriptionTier
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(StoreCategory.SUPERMARKET) }
    var selectedDistrict by remember { mutableStateOf(PilotDistrict.KHARTOUM_RIYADH) }
    var addressNote by remember { mutableStateOf("") }
    var workingHours by remember { mutableStateOf("8:00 ص - 11:00 م") }
    var contactPhone by remember { mutableStateOf("09") }
    var useCurrentCoords by remember { mutableStateOf(false) }
    var radiusSlider by remember { mutableFloatStateOf(250f) }
    var selectedTier by remember { mutableStateOf(SubscriptionTier.STARTER) }
    var catExpanded by remember { mutableStateOf(false) }
    var distExpanded by remember { mutableStateOf(false) }

    val coords = if (useCurrentCoords) currentGpsCoordinates else (selectedDistrict.lat to selectedDistrict.lng)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل نشاط تجاري جديد") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المتجر أو الفرع *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("store_name_input")
                )

                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = selectedCategory.labelAr,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الفئة") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        StoreCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.labelAr) },
                                onClick = {
                                    selectedCategory = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = distExpanded, onExpandedChange = { distExpanded = it }) {
                    OutlinedTextField(
                        value = selectedDistrict.labelAr,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("المدينة والحي التجريبي") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = distExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = distExpanded, onDismissRequest = { distExpanded = false }) {
                        PilotDistrict.entries.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text(dist.labelAr) },
                                onClick = {
                                    selectedDistrict = dist
                                    distExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = addressNote,
                    onValueChange = { addressNote = it },
                    label = { Text("وصف الموقع / أقرب معلم *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("store_address_input")
                )

                OutlinedTextField(
                    value = workingHours,
                    onValueChange = { workingHours = it },
                    label = { Text("ساعات العمل *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("رقم التواصل *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("store_phone_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "استخدام إحداثيات موقعي الحالي",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = useCurrentCoords, onCheckedChange = { useCurrentCoords = it })
                }

                Text(
                    text = "نطاق الحملة الجغرافي: ${radiusSlider.roundToLong()} متر",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = radiusSlider,
                    onValueChange = { radiusSlider = it },
                    valueRange = 100f..1000f,
                    steps = 8
                )

                Text(text = "الباقة المقترحة", style = MaterialTheme.typography.labelMedium)
                SubscriptionTier.entries.forEach { tier ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier }
                        )
                        Column {
                            Text(tier.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(tier.summaryAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        name,
                        selectedCategory,
                        selectedDistrict.city,
                        selectedDistrict.labelAr.substringBefore(" -"),
                        addressNote,
                        workingHours,
                        contactPhone,
                        coords.first,
                        coords.second,
                        radiusSlider.roundToLong(),
                        selectedTier
                    )
                },
                enabled = !isBusy && name.trim().length >= 2 && addressNote.trim().length >= 2 && contactPhone.trim().length >= 6,
                modifier = Modifier.testTag("submit_store_button")
            ) {
                Text("إرسال للمراجعة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun CreateCampaignDialog(
    store: Store,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, welcome: String, offer: String, code: String, terms: String, days: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var welcomeMessage by remember { mutableStateOf("") }
    var offerDetails by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("GOLDEN10") }
    var terms by remember { mutableStateOf("يسري العرض لعملاء التطبيق عند إبراز الرمز داخل الفرع") }
    var durationSlider by remember { mutableFloatStateOf(14f) }

    val isPharmacy = store.category == StoreCategory.PHARMACY.key
    val violations = remember(title, welcomeMessage, offerDetails, terms, isPharmacy) {
        if (!isPharmacy) emptyList()
        else PharmacyComplianceGuard.findViolations("$title $welcomeMessage $offerDetails $terms")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حملة جديدة — ${store.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isPharmacy) {
                    Surface(
                        color = if (violations.isEmpty()) StatusInfo.copy(alpha = 0.12f) else StatusError.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (violations.isEmpty()) StatusInfo else StatusError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (violations.isEmpty()) {
                                    "تنبيه الصيدليات: يُمنع تشخيص الحالات أو الترويج لأدوية بوصفة طبية."
                                } else {
                                    "تحذير مخالفة طبية (${violations.joinToString("، ")}): أزل عبارات التشخيص أو العلاج."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (violations.isEmpty()) StatusInfo else StatusError
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان العرض *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
                )
                OutlinedTextField(
                    value = welcomeMessage,
                    onValueChange = { welcomeMessage = it },
                    label = { Text("رسالة الترحيب عند الاقتراب *") },
                    modifier = Modifier.fillMaxWidth().testTag("campaign_welcome_input")
                )
                OutlinedTextField(
                    value = offerDetails,
                    onValueChange = { offerDetails = it },
                    label = { Text("تفاصيل الخصم أو القسيمة *") },
                    modifier = Modifier.fillMaxWidth().testTag("campaign_offer_input")
                )
                OutlinedTextField(
                    value = couponCode,
                    onValueChange = { couponCode = it.uppercase() },
                    label = { Text("رمز القسيمة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_code_input")
                )
                OutlinedTextField(
                    value = terms,
                    onValueChange = { terms = it },
                    label = { Text("شروط الاستخدام *") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "مدة الحملة: ${durationSlider.roundToLong()} يوم",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = durationSlider,
                    onValueChange = { durationSlider = it },
                    valueRange = 1f..90f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(title, welcomeMessage, offerDetails, couponCode, terms, durationSlider.roundToLong())
                },
                enabled = !isBusy &&
                    violations.isEmpty() &&
                    title.trim().length >= 3 &&
                    welcomeMessage.trim().length >= 4 &&
                    offerDetails.trim().length >= 4 &&
                    couponCode.trim().length >= 3,
                modifier = Modifier.testTag("submit_campaign_button")
            ) {
                Text("إرسال للاعتماد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun ManualSubscriptionDialog(
    store: Store,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (SubscriptionTier, String) -> Unit
) {
    var selectedTier by remember { mutableStateOf(SubscriptionTier.fromKey(store.subscriptionTier)) }
    var paymentRef by remember { mutableStateOf(store.paymentRef ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الاشتراك والتحصيل اليدوي — ${store.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "في النسخة التجريبية بالسودان يتم تفعيل الاشتراك يدوياً عبر فاتورة أو رقم مرجع التحويل، ولا تخزن المنصة بيانات البطاقات أو المحافظ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SubscriptionTier.entries.forEach { tier ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier }
                        )
                        Column {
                            Text(tier.labelAr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(tier.guideUsdAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                OutlinedTextField(
                    value = paymentRef,
                    onValueChange = { paymentRef = it },
                    label = { Text("رقم مرجع التحويل / الفاتورة *") },
                    placeholder = { Text("مثال: INV-KRT-2026-014") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedTier, paymentRef) },
                enabled = !isBusy && paymentRef.trim().length >= 3
            ) {
                Text("إرسال للتأكيد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}
