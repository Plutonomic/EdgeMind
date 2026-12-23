package com.edgemind.assist

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.edgemind.R
import com.edgemind.ui.MainActivity

object Alerts {
    const val CH_ALERT = "important"
    const val CH_DIGEST = "digest"
    private const val DIGEST_ID = 1

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_ALERT, "Important alerts", NotificationManager.IMPORTANCE_HIGH)
            .apply { description = "Notifications EdgeMind flagged as important" })
        nm.createNotificationChannel(NotificationChannel(CH_DIGEST, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun canPost(context: Context) =
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Re-raises an important notification; tapping opens the original app's own target. */
    fun important(context: Context, item: NotifItem, original: PendingIntent?) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_alert)
            .setColor(context.getColor(R.color.em_accent))
            // Calm, specific title: "Missed call · Mom", app name as subtext.
            .setContentTitle(alertTitle(item))
            .setSubText(item.app)
            .setContentText(item.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(original ?: openApp(context))
            .build()
        NotificationManagerCompat.from(context).notify(item.key.hashCode(), n)
    }

    /** "Missed call · Mom"; never repeats the reason when the title already says it. */
    fun alertTitle(item: NotifItem): String {
        val who = item.title.ifBlank { item.app }
        return when {
            item.reason.isBlank() -> who
            who.contains(item.reason.trim('"'), ignoreCase = true) -> who
            else -> "${item.reason} · $who"
        }
    }

    fun digest(context: Context, text: String) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, CH_DIGEST)
            .setSmallIcon(R.drawable.ic_stat_summary)
            .setColor(context.getColor(R.color.em_gold))
            .setContentTitle("Your daily summary")
            .setContentText(text.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .build()
        NotificationManagerCompat.from(context).notify(DIGEST_ID, n)
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
