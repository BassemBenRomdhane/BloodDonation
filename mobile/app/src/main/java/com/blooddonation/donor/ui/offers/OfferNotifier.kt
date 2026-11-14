package com.blooddonation.donor.ui.offers

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.blooddonation.donor.MainActivity
import com.blooddonation.donor.R
import com.blooddonation.donor.data.model.Offer

/** Phone notification shown when a hospital sends a blood request to this donor. */
object OfferNotifier {
    private const val CHANNEL_ID = "blood_offers"

    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    fun show(context: Context, offer: Offer) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Blood requests", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val units = "${offer.unitsNeeded} unit${if (offer.unitsNeeded > 1) "s" else ""} of ${offer.bloodGroup.label}"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${offer.urgency.label} blood request near you")
            .setContentText("${offer.hospitalName} needs $units. Open the app to answer.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(2000 + offer.id.toInt(), notification)
    }
}