package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.Campaign
import com.example.model.Store
import com.example.model.UserProfile
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object ProximityEngine {

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusMeters * c).roundToInt()
    }

    fun formatDistanceAr(meters: Int): String {
        return if (meters < 1000) {
            "$meters م"
        } else {
            val km = meters / 1000.0
            String.format(java.util.Locale.US, "%.1f كم", km)
        }
    }

    fun isInsideQuietHours(profile: UserProfile, currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
        val start = profile.quietHoursStart.toInt()
        val end = profile.quietHoursEnd.toInt()
        return if (start == end) {
            false
        } else if (start < end) {
            currentHour in start until end
        } else {
            currentHour >= start || currentHour < end
        }
    }

    fun canReceiveAlert(profile: UserProfile): Boolean {
        if (!profile.notificationsEnabled) return false
        if (profile.alertsReceivedToday >= profile.maxDailyAlerts) return false
        if (isInsideQuietHours(profile)) return false
        return true
    }
}

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val location: Location? = client.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token
            ).await() ?: client.lastLocation.await()
            location?.let { it.latitude to it.longitude }
        } catch (_: Exception) {
            null
        }
    }
}

class ProximityNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "golden_smart_proximity"
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.channel_proximity_name)
            val descriptionText = context.getString(R.string.channel_proximity_desc)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun showProximityOfferNotification(store: Store, campaign: Campaign, distanceMeters: Int): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${store.name} (${ProximityEngine.formatDistanceAr(distanceMeters)})")
            .setContentText("${campaign.welcomeMessage} • كود: ${campaign.couponCode}")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${campaign.welcomeMessage}\n${campaign.offerDetails}\nالقسيمة: ${campaign.couponCode}")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(store.id.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
