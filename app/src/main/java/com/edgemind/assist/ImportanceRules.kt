package com.edgemind.assist

import android.app.Notification

/**
 * Fast, deterministic triage that runs on every notification (no LLM: it must be instant and
 * battery-free). Returns the importance and a short human reason.
 */
object ImportanceRules {
    private val messagingPkgs = listOf(
        "com.whatsapp", "org.telegram", "com.google.android.apps.messaging", "org.thoughtcrime.securesms",
        "com.facebook.orca", "com.microsoft.teams", "com.slack", "com.google.android.gm",
    )
    private val ignoredPkgs = setOf("android", "com.android.systemui", "com.android.vending", "com.edgemind")

    private val defaultKeywords = listOf(
        "urgent", "asap", "emergency", "important", "call me", "deadline", "overdue", "due today",
        "payment due", "action required", "immediately",
    )
    private val money = Regex("""\b(debited|credited|spent|withdrawn|transaction|txn|charged|payment of|paid)\b""", RegexOption.IGNORE_CASE)
    private val otp = Regex("""\b(otp|verification code|one[- ]time)\b""", RegexOption.IGNORE_CASE)
    private val security = Regex("""\b(new (sign[- ]?in|login)|password (was )?changed|suspicious|unusual activity)\b""", RegexOption.IGNORE_CASE)

    fun classify(
        pkg: String, title: String, text: String, category: String?,
        ongoing: Boolean, userKeywords: List<String> = emptyList(),
    ): Pair<Importance, String> {
        if (pkg in ignoredPkgs || pkg.startsWith("com.edgemind.") || ongoing) return Importance.IGNORE to ""
        if (title.isBlank() && text.isBlank()) return Importance.IGNORE to ""
        when (category) {
            Notification.CATEGORY_PROGRESS, Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_SERVICE, Notification.CATEGORY_SYSTEM -> return Importance.IGNORE to ""
        }
        val all = "$title $text"
        // OTPs are time-critical but already shown by the sender; don't duplicate, don't digest the code.
        if (otp.containsMatchIn(all)) return Importance.IGNORE to ""

        if (category == Notification.CATEGORY_MISSED_CALL || all.contains("missed call", ignoreCase = true))
            return Importance.HIGH to "Missed call"
        if (category == Notification.CATEGORY_ALARM || category == Notification.CATEGORY_REMINDER || category == Notification.CATEGORY_EVENT)
            return Importance.HIGH to "Reminder"
        if (security.containsMatchIn(all)) return Importance.HIGH to "Security"
        if (money.containsMatchIn(all)) return Importance.HIGH to "Money"
        (userKeywords + defaultKeywords).firstOrNull { it.isNotBlank() && all.contains(it.trim(), ignoreCase = true) }
            ?.let { return Importance.HIGH to "\"${it.trim()}\"" }
        if (messagingPkgs.any { pkg.startsWith(it) }) return Importance.NORMAL to "Message"
        return Importance.NORMAL to ""
    }
}
