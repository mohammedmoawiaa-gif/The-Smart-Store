package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GoldenRepository
import com.example.model.ApprovalStatus
import com.example.model.Campaign
import com.example.model.CampaignStatus
import com.example.model.PharmacyComplianceGuard
import com.example.model.Report
import com.example.model.ReportStatus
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

@Composable
fun AdminScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    if (!viewModel.isAdminAccount) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "صلاحية الإدارة",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "لوحة الإدارة مقيدة بالمشرف المعتمد",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "اعتماد التجار، ومراجعة الحملات، وتفعيل الاشتراكات متاح فقط لحساب الإدارة المعتمد (${GoldenRepository.ADMIN_EMAIL}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val storesState by viewModel.adminStoresState.collectAsStateWithLifecycle()
    val campaignsState by viewModel.adminCampaignsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val stores = (storesState as? UiState.Success)?.data ?: emptyList()
    val campaigns = (campaignsState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()

    var selectedSubTab by remember { mutableIntStateOf(0) }

    val approvedStoresCount = stores.count { it.approvalStatus == ApprovalStatus.APPROVED.key }
    val totalSent = stores.sumOf { it.notificationsSentCount }
    val totalRedemptions = stores.sumOf { it.couponRedemptionsCount }
    val openReportsCount = reports.count { it.reportStatus == ReportStatus.OPEN.key }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header + Pilot KPIs (Section 10)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "لوحة الإدارة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("لوحة الإدارة والتشغيل الميداني", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "اعتماد التجار • مراجعة الحملات • الاشتراكات اليدوية • مؤشرات التجربة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPillCard(
                        label = "متاجر معتمدة",
                        value = "$approvedStoresCount/${stores.size}",
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "إشعارات",
                        value = totalSent.toString(),
                        accent = StatusInfo,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "قسائم",
                        value = totalRedemptions.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "بلاغات",
                        value = openReportsCount.toString(),
                        accent = if (openReportsCount > 0) StatusError else StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            TabRow(selectedTabIndex = selectedSubTab) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("المتاجر (${stores.size})") }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("الحملات (${campaigns.size})") }
                )
                Tab(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    text = { Text("البلاغات (${reports.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedSubTab) {
                    0 -> {
                        if (stores.isEmpty()) {
                            item { EmptyAdminCard("لا توجد متاجر مسجلة للمراجعة بعد.") }
                        } else {
                            items(stores, key = { it.id }) { store ->
                                AdminStoreModerationCard(
                                    store = store,
                                    isBusy = isBusy,
                                    onModerate = { approval, tier, subStatus, note ->
                                        viewModel.adminModerateStore(store.id, approval, tier, subStatus, note)
                                    }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (campaigns.isEmpty()) {
                            item { EmptyAdminCard("لا توجد حملات ترويجية بانتظار المراجعة.") }
                        } else {
                            items(campaigns, key = { it.id }) { campaign ->
                                AdminCampaignModerationCard(
                                    campaign = campaign,
                                    isBusy = isBusy,
                                    onModerate = { status, note ->
                                        viewModel.adminModerateCampaign(campaign.id, status, note)
                                    }
                                )
                            }
                        }
                    }
                    else -> {
                        if (reports.isEmpty()) {
                            item { EmptyAdminCard("لا توجد شكاوى أو بلاغات مفتوحة حالياً.") }
                        } else {
                            items(reports, key = { it.id }) { report ->
                                AdminReportCard(
                                    report = report,
                                    isBusy = isBusy,
                                    onResolve = { status, note ->
                                        viewModel.adminResolveReport(report.id, status, note)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAdminCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun AdminStoreModerationCard(
    store: Store,
    isBusy: Boolean,
    onModerate: (ApprovalStatus, SubscriptionTier, SubscriptionStatus, String?) -> Unit
) {
    val approval = ApprovalStatus.fromKey(store.approvalStatus)
    val subStatus = SubscriptionStatus.fromKey(store.subscriptionStatus)
    val subTier = SubscriptionTier.fromKey(store.subscriptionTier)
    val city = SudanCity.fromKey(store.city)
    val category = StoreCategory.fromKey(store.category)
    var adminNote by remember(store.id) { mutableStateOf(store.adminNote ?: "") }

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
                    Text(store.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${category.labelAr} • ${city.labelAr} - ${store.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(text = approval.labelAr, color = approvalColor(approval))
            }

            Text("العنوان: ${store.addressNote} • الهاتف: ${store.contactPhone}", style = MaterialTheme.typography.bodySmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(text = subTier.labelAr.substringBefore(" —"), color = MaterialTheme.colorScheme.primary)
                StatusBadge(text = subStatus.labelAr, color = subscriptionColor(subStatus))
            }

            if (!store.paymentRef.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "مرجع التحويل المقدم: ${store.paymentRef}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = adminNote,
                onValueChange = { adminNote = it },
                label = { Text("ملاحظة المراجعة / الفاتورة (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onModerate(ApprovalStatus.APPROVED, subTier, SubscriptionStatus.ACTIVE, adminNote)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_store_${store.id}")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("اعتماد وتفعيل")
                }

                OutlinedButton(
                    onClick = {
                        onModerate(ApprovalStatus.REJECTED, subTier, subStatus, adminNote.ifBlank { "يرجى استكمال البيانات" })
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("رفض")
                }
            }
        }
    }
}

@Composable
private fun AdminCampaignModerationCard(
    campaign: Campaign,
    isBusy: Boolean,
    onModerate: (CampaignStatus, String?) -> Unit
) {
    val status = CampaignStatus.fromKey(campaign.campaignStatus)
    val isPharmacy = campaign.category == StoreCategory.PHARMACY.key
    val violations = remember(campaign.id, campaign.title, campaign.welcomeMessage, campaign.offerDetails, campaign.terms) {
        if (!isPharmacy) emptyList()
        else PharmacyComplianceGuard.findViolations("${campaign.title} ${campaign.welcomeMessage} ${campaign.offerDetails} ${campaign.terms}")
    }
    var note by remember(campaign.id) { mutableStateOf(campaign.moderationNote ?: "") }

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
                    Text(campaign.title, style = MaterialTheme.typography.titleMedium)
                    Text("${campaign.storeName} • كود: ${campaign.couponCode}", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(text = status.labelAr, color = campaignStatusColor(status))
            }

            Text("رسالة الترحيب: ${campaign.welcomeMessage}", style = MaterialTheme.typography.bodySmall)
            Text("العرض: ${campaign.offerDetails}", style = MaterialTheme.typography.bodySmall)

            if (isPharmacy) {
                Surface(
                    color = if (violations.isEmpty()) StatusSuccess.copy(alpha = 0.12f) else StatusError.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (violations.isEmpty()) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (violations.isEmpty()) StatusSuccess else StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (violations.isEmpty()) "فحص ضوابط الصيدليات: متوافق (لا تشخيص أو ترويج دوائي مخالف)"
                            else "تحذير ضوابط الصيدليات: يحتوي على (${violations.joinToString("، ")})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (violations.isEmpty()) StatusSuccess else StatusError
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("ملاحظة المراجعة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onModerate(CampaignStatus.ACTIVE, note) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_campaign_${campaign.id}")
                ) {
                    Text("نشر الحملة")
                }
                OutlinedButton(
                    onClick = { onModerate(CampaignStatus.REJECTED, note.ifBlank { "مخالفة شروط المحتوى" }) },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("رفض")
                }
            }
        }
    }
}

@Composable
private fun AdminReportCard(
    report: Report,
    isBusy: Boolean,
    onResolve: (ReportStatus, String) -> Unit
) {
    val status = ReportStatus.fromKey(report.reportStatus)
    var resolution by remember(report.id) { mutableStateOf(report.adminResolution ?: "تمت مراجعة البلاغ واتخاذ اللازم") }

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
                Text(report.campaignTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusBadge(
                    text = status.labelAr,
                    color = when (status) {
                        ReportStatus.OPEN -> StatusError
                        ReportStatus.RESOLVED -> StatusSuccess
                        ReportStatus.DISMISSED -> StatusWarning
                    }
                )
            }
            Text("السبب: ${report.reason}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = resolution,
                onValueChange = { resolution = it },
                label = { Text("قرار الإدارة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (status == ReportStatus.OPEN) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onResolve(ReportStatus.RESOLVED, resolution) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إغلاق ومعالجة")
                    }
                    OutlinedButton(
                        onClick = { onResolve(ReportStatus.DISMISSED, resolution) },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("رفض البلاغ")
                    }
                }
            }
        }
    }
}
