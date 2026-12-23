package com.edgemind.assist

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.edgemind.AppGraph

/** Captures notifications, triages them with [ImportanceRules] and raises alerts for important ones. */
class NotifListener : NotificationListenerService() {
    private val recentAlerts = LinkedHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return // never re-alert our own alerts (feedback loop)
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty().take(500)
        val settings = AppGraph.store(this)

        val (importance, reason) = ImportanceRules.classify(
            sbn.packageName, title, text, n.category, sbn.isOngoing, settings.alertKeywords,
        )
        if (importance == Importance.IGNORE) return

        val item = NotifItem(
            key = sbn.key, pkg = sbn.packageName, app = appLabel(sbn.packageName),
            title = title.take(200), text = text.take(1000), time = sbn.postTime, category = n.category, // bounded storage
            importance = importance, reason = reason,
        )
        val store = NotifStore.get(this)
        store.put(item)

        if (importance == Importance.HIGH && settings.alertsEnabled && shouldAlert(sbn.key)) {
            Alerts.important(this, item, n.contentIntent)
        }
        if (Math.random() < 0.02) store.prune(System.currentTimeMillis() - 3 * DAY)
    }

    /** At most one alert per conversation every 10 minutes, so a busy chat doesn't spam. */
    private fun shouldAlert(key: String): Boolean {
        val now = System.currentTimeMillis()
        recentAlerts.entries.removeAll { now - it.value > 10 * MIN }
        if (key in recentAlerts) return false
        recentAlerts[key] = now
        return true
    }

    private fun appLabel(pkg: String) = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    private companion object {
        const val MIN = 60_000L
        const val DAY = 24 * 60 * MIN
    }
}
