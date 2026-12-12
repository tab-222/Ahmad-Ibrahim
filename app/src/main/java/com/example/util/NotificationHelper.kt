package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.UserPreferences
import com.example.model.EmergencyPriority
import com.example.model.ReferralStatus

object NotificationHelper {
    private const val CHANNEL_ID = "street_animal_rescue_alerts"
    private const val CHANNEL_NAME = "Rescue Case Alerts & Reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for new reports, high-priority cases, follow-ups, and referral updates."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyNewReport(
        context: Context,
        prefs: UserPreferences,
        reportCode: String,
        animalType: String,
        priority: EmergencyPriority
    ) {
        if (!prefs.notificationsEnabled) return
        if (prefs.notifyNewReport) {
            post(
                context = context,
                id = reportCode.hashCode(),
                title = "Report Saved: $reportCode",
                body = "$animalType sighting logged (${priority.displayName} priority)."
            )
        }
        if (prefs.notifyHighPriority && (priority == EmergencyPriority.HIGH || priority == EmergencyPriority.CRITICAL)) {
            post(
                context = context,
                id = (reportCode + "_hp").hashCode(),
                title = "${priority.displayName} Priority Case: $reportCode",
                body = "Immediate review recommended for reported $animalType."
            )
        }
    }

    fun notifyOverdueFollowUps(context: Context, prefs: UserPreferences, overdueCount: Int) {
        if (!prefs.notificationsEnabled || !prefs.notifyFollowUp || overdueCount <= 0) return
        post(
            context = context,
            id = 9001,
            title = "Overdue Follow-Up Reminder",
            body = "$overdueCount referral(s) have passed their scheduled follow-up date."
        )
    }

    fun notifyReferralStatusUpdated(
        context: Context,
        prefs: UserPreferences,
        referralCode: String,
        orgName: String,
        status: ReferralStatus
    ) {
        if (!prefs.notificationsEnabled || !prefs.notifyReferralStatus) return
        val statusText = when (status) {
            ReferralStatus.ACCEPTED -> "Admin recorded acceptance by $orgName."
            ReferralStatus.REFERRED -> "Referral $referralCode logged for $orgName (awaiting organization response)."
            else -> "Referral $referralCode status updated to ${status.displayName}."
        }
        post(
            context = context,
            id = referralCode.hashCode(),
            title = "Referral Update: $referralCode",
            body = statusText
        )
    }

    private fun post(context: Context, id: Int, title: String, body: String) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}
