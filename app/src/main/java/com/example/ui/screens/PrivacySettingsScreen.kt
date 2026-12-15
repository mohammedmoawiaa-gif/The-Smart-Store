package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Redemption
import com.example.model.RedemptionStatus
import com.example.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToLong

@Composable
fun PrivacySettingsScreen(
    viewModel: MainViewModel,
    userEmail: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val redemptionsState by viewModel.userRedemptionsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val redemptions = (redemptionsState as? UiState.Success)?.data ?: emptyList()

    var notificationsEnabled by remember(profile.notificationsEnabled) { mutableStateOf(profile.notificationsEnabled) }
    var locationEnabled by remember(profile.locationEnabled) { mutableStateOf(profile.locationEnabled) }
    var quietStart by remember(profile.quietHoursStart) { mutableFloatStateOf(profile.quietHoursStart.toFloat()) }
    var quietEnd by remember(profile.quietHoursEnd) { mutableFloatStateOf(profile.quietHoursEnd.toFloat()) }
    var maxDaily by remember(profile.maxDailyAlerts) { mutableFloatStateOf(profile.maxDailyAlerts.toFloat()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted
        viewModel.updatePrivacySettings(
            notificationsEnabled = granted,
            locationEnabled = locationEnabled,
            quietHoursStart = quietStart.roundToLong(),
            quietHoursEnd = quietEnd.roundToLong(),
            maxDailyAlerts = maxDaily.roundToLong()
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Account & Privacy Pledge
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "الخصوصية",
                                tint = StatusSuccess,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName.ifBlank { "حساب Golden Smart" },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "سياسة الخصوصية: الموقع الجغرافي يُستخدم فقط لاكتشاف المتاجر القريبة أثناء تشغيل التطبيق. لا يتم مشاركة موقعك الدقيق أو سجل تحركاتك مع أي تاجر، ويمكنك سحب الإذن أو حذف بياناتك في أي وقت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 2. Notification & Quiet Hours Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "إعدادات الإشعارات وساعات الهدوء",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("تلقي إشعارات العروض القريبة", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "إيقاف هذا الخيار يمنع أي إشعارات ترحيبية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notificationsEnabled = enabled
                                    }
                                },
                                modifier = Modifier.testTag("privacy_notifications_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (locationEnabled) Icons.Filled.LocationOn else Icons.Filled.LocationOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("اكتشاف الموقع التلقائي", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "يمكنك التصفح باختيار الحي يدوياً عند الإيقاف",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = locationEnabled,
                                onCheckedChange = { locationEnabled = it },
                                modifier = Modifier.testTag("privacy_location_switch")
                            )
                        }

                        Text(
                            text = "فترة الهدوء (عدم الإزعاج): من ${quietStart.roundToLong()}:00 إلى ${quietEnd.roundToLong()}:00",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("بداية الهدوء: ${quietStart.roundToLong()}:00", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = quietStart,
                                    onValueChange = { quietStart = it },
                                    valueRange = 0f..23f,
                                    steps = 22
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نهاية الهدوء: ${quietEnd.roundToLong()}:00", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = quietEnd,
                                    onValueChange = { quietEnd = it },
                                    valueRange = 0f..23f,
                                    steps = 22
                                )
                            }
                        }

                        Text(
                            text = "الحد الأقصى للإشعارات يومياً: ${maxDaily.roundToLong()} (وصل اليوم: ${profile.alertsReceivedToday})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = maxDaily,
                            onValueChange = { maxDaily = it },
                            valueRange = 1f..10f,
                            steps = 8
                        )

                        Button(
                            onClick = {
                                viewModel.updatePrivacySettings(
                                    notificationsEnabled = notificationsEnabled,
                                    locationEnabled = locationEnabled,
                                    quietHoursStart = quietStart.roundToLong(),
                                    quietHoursEnd = quietEnd.roundToLong(),
                                    maxDailyAlerts = maxDaily.roundToLong()
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_privacy_settings_button")
                        ) {
                            Text("حفظ تفضيلات الخصوصية")
                        }
                    }
                }
            }

            // 3. Private Coupons & Alert History
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("محفظة القسائم وسجل التنبيهات (${redemptions.size})", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (redemptions.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لم تقم بتفعيل أي قسائم بعد. هذا السجل خاص بك وحدك ولا يطلع عليه التجار.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(redemptions, key = { it.id }) { item ->
                    RedemptionHistoryCard(item)
                }
            }

            // 4. Account Actions (Sign out & Delete data)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_out))
                        }

                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_data_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("حذف بيانات حسابي وسجل القسائم")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف البيانات") },
            text = {
                Text(
                    "سيتم حذف ملفك الشخصي وإعدادات الخصوصية وسجل القسائم الخاص بك بشكل نهائي، ثم تسجيل الخروج.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccountData(onDeleted = onSignOut)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun RedemptionHistoryCard(item: Redemption) {
    val status = RedemptionStatus.fromKey(item.redemptionStatus)
    val badgeColor = when (status) {
        RedemptionStatus.REDEEMED -> StatusSuccess
        RedemptionStatus.OPENED -> StatusInfo
        RedemptionStatus.NOTIFIED -> StatusWarning
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.storeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${item.offerTitle} • ${item.couponCode}", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(text = status.labelAr, color = badgeColor)
        }
    }
}
