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
import com.blooddonation.donor.util.AppStrings

/** Phone notification shown when a hospital sends a blood request to this donor. */
object OfferNotifier {
    private const val CHANNEL_ID = "blood_offers"

    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    fun show(context: Context, offer: Offer) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, AppStrings.get(R.string.g3_notif_channel), NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val group = offer.bloodGroup.label
        val units = when (offer.unitsNeeded) {
            1 -> AppStrings.get(R.string.g3_offer_units_one, group)
            2 -> AppStrings.get(R.string.g3_offer_units_two, group)
            else -> AppStrings.get(R.string.g3_offer_units_other, offer.unitsNeeded, group)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppStrings.get(R.string.g3_notif_title, offer.urgency.label))
            .setContentText(AppStrings.get(R.string.g3_notif_text, offer.hospitalName, units))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(2000 + offer.id.toInt(), notification)
    }
}