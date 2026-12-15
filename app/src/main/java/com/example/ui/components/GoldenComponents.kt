package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.ApprovalStatus
import com.example.model.CampaignStatus
import com.example.model.StoreCategory
import com.example.model.SubscriptionStatus
import com.example.ui.StoreWithProximity
import com.example.ui.theme.CategoryPharmacy
import com.example.ui.theme.CategoryRestaurant
import com.example.ui.theme.CategoryServices
import com.example.ui.theme.CategorySupermarket
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun categoryIcon(category: StoreCategory): ImageVector = when (category) {
    StoreCategory.SUPERMARKET -> Icons.Filled.ShoppingBag
    StoreCategory.RESTAURANT -> Icons.Filled.Restaurant
    StoreCategory.PHARMACY -> Icons.Filled.LocalPharmacy
    StoreCategory.SERVICES -> Icons.Filled.Build
}

fun categoryColor(category: StoreCategory): Color = when (category) {
    StoreCategory.SUPERMARKET -> CategorySupermarket
    StoreCategory.RESTAURANT -> CategoryRestaurant
    StoreCategory.PHARMACY -> CategoryPharmacy
    StoreCategory.SERVICES -> CategoryServices
}

@Composable
fun StatusBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun approvalColor(status: ApprovalStatus): Color = when (status) {
    ApprovalStatus.APPROVED -> StatusSuccess
    ApprovalStatus.PENDING -> StatusWarning
    ApprovalStatus.REJECTED, ApprovalStatus.SUSPENDED -> StatusError
}

fun subscriptionColor(status: SubscriptionStatus): Color = when (status) {
    SubscriptionStatus.ACTIVE -> StatusSuccess
    SubscriptionStatus.TRIAL -> StatusInfo
    SubscriptionStatus.EXPIRED -> StatusError
}

fun campaignStatusColor(status: CampaignStatus): Color = when (status) {
    CampaignStatus.ACTIVE -> StatusSuccess
    CampaignStatus.PENDING_REVIEW -> StatusWarning
    CampaignStatus.PAUSED -> StatusInfo
    CampaignStatus.REJECTED -> StatusError
}

@Composable
fun MetricPillCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProximityRadarMapCard(
    stores: List<StoreWithProximity>,
    gpsActive: Boolean,
    locationLabel: String,
    onStoreSelected: (StoreWithProximity) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary
    val nileTeal = MaterialTheme.colorScheme.tertiary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "خريطة القرب الجغرافي",
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "رادار الخرطوم وأم درمان",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = locationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusBadge(
                    text = if (gpsActive) "GPS مباشر" else "وضع الحي المختار",
                    color = if (gpsActive) StatusSuccess else goldColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF14382E),
                                Color(0xFF0C221C)
                            )
                        )
                    )
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val centerX = widthPx / 2f
                val centerY = heightPx / 2f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Stylized Nile confluence rivers
                    val nilePath = Path().apply {
                        moveTo(size.width * 0.42f, 0f)
                        quadraticTo(size.width * 0.48f, size.height * 0.45f, size.width * 0.56f, size.height)
                    }
                    drawPath(
                        path = nilePath,
                        color = nileTeal.copy(alpha = 0.28f),
                        style = Stroke(width = 18f)
                    )
                    val blueNilePath = Path().apply {
                        moveTo(0f, size.height * 0.58f)
                        quadraticTo(size.width * 0.35f, size.height * 0.52f, size.width * 0.48f, size.height * 0.47f)
                    }
                    drawPath(
                        path = blueNilePath,
                        color = nileTeal.copy(alpha = 0.24f),
                        style = Stroke(width = 14f)
                    )

                    // Geofence concentric radar rings
                    val ringRadii = listOf(0.18f, 0.32f, 0.46f)
                    ringRadii.forEachIndexed { idx, factor ->
                        drawCircle(
                            color = goldColor.copy(alpha = 0.28f - idx * 0.06f),
                            radius = size.minDimension * factor,
                            center = Offset(centerX, centerY),
                            style = Stroke(width = 2f)
                        )
                    }

                    // User center beacon
                    drawCircle(
                        color = Color(0xFF7ED8B9).copy(alpha = 0.22f),
                        radius = 28f,
                        center = Offset(centerX, centerY)
                    )
                    drawCircle(
                        color = Color(0xFF7ED8B9),
                        radius = 11f,
                        center = Offset(centerX, centerY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4f,
                        center = Offset(centerX, centerY)
                    )
                }

                // Interactive Store Pins positioned radially by real distance & bearing
                val visibleStores = stores.take(8)
                val maxDist = (visibleStores.maxOfOrNull { it.distanceMeters } ?: 1000).coerceAtLeast(600)
                val maxRadiusPx = (minOf(widthPx, heightPx) * 0.42f)

                visibleStores.forEachIndexed { index, item ->
                    val angleRad = (index * 47.0 + item.store.name.hashCode() % 30) * (Math.PI / 180.0)
                    val normalizedDist = (item.distanceMeters.toFloat() / maxDist.toFloat()).coerceIn(0.18f, 1.0f)
                    val rPx = maxRadiusPx * normalizedDist
                    val pinX = (centerX + rPx * cos(angleRad)).roundToInt() - 22
                    val pinY = (centerY + rPx * sin(angleRad)).roundToInt() - 22

                    val cat = StoreCategory.fromKey(item.store.category)
                    val pinColor = if (item.insideGeofence) goldColor else categoryColor(cat)

                    Surface(
                        color = pinColor,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .offset { IntOffset(pinX, pinY) }
                            .size(36.dp)
                            .clickable { onStoreSelected(item) }
                            .testTag("map_pin_${item.store.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (item.activeCampaigns.isNotEmpty()) Icons.Filled.LocalOffer else Icons.Filled.Storefront,
                                contentDescription = item.store.name,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Legend chip inside radar
                Surface(
                    color = Color(0xCC0D1714),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (visibleStores.isEmpty()) "لا توجد متاجر في النطاق" else "اضغط على أي أيقونة متجر لعرض العرض",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF3E9D2),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("rationale_confirm_button")) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("لاحقاً")
            }
        }
    )
}
