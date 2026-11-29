package com.blooddonation.donor.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.blooddonation.donor.MainActivity
import com.blooddonation.donor.R
import com.blooddonation.donor.data.local.LocalStore
import com.blooddonation.donor.util.AppStrings
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val WORK_NAME = "donation-reminder"
    const val CHANNEL_ID = "donation_reminder"

    /** Schedules one notification at 09:00 on [eligibleOn]. Does nothing if that moment is already past. */
    fun schedule(context: Context, eligibleOn: LocalDate) {
        val target = eligibleOn.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val delay = target - System.currentTimeMillis()
        if (delay <= 0) {
            cancel(context)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    override fun doWork(): Result {
        val ctx = applicationContext
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) return Result.success()

        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(ReminderScheduler.CHANNEL_ID, AppStrings.get(R.string.g1_rem_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(ctx, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(AppStrings.get(R.string.g1_rem_title))
            .setContentText(AppStrings.get(R.string.g1_rem_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(1001, notification)
        return Result.success()
    }
}

/** Keeps the scheduled notification in line with the log and settings of the logged-in donor. */
class ReminderCoordinator(private val context: Context, private val store: LocalStore) {
    suspend fun sync(email: String) {
        val enabled = store.reminderEnabled(email).first()
        val lastIso = store.lastDonation(email).first()
        val last = lastIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (!enabled || last == null) {
            ReminderScheduler.cancel(context)
            return
        }
        ReminderScheduler.schedule(context, last.plusDays(store.waitingDays(email).first().toLong()))
    }
}
