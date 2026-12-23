package com.edgemind.assist

import android.app.Notification
import com.edgemind.llm.Role
import org.junit.Assert.*
import org.junit.Test

class ImportanceRulesTest {
    private fun c(pkg: String = "com.example", title: String = "", text: String = "", cat: String? = null,
                  ongoing: Boolean = false, kw: List<String> = emptyList()) =
        ImportanceRules.classify(pkg, title, text, cat, ongoing, kw)

    @Test fun high() {
        assertEquals(Importance.HIGH to "Missed call", c(title = "Missed call", text = "Mom"))
        assertEquals(Importance.HIGH, c(pkg = "com.mybank", title = "Alert", text = "INR 5,000 debited from a/c XX12").first)
        assertEquals(Importance.HIGH, c(title = "Calendar", cat = Notification.CATEGORY_EVENT).first)
        assertEquals(Importance.HIGH, c(title = "Google", text = "New sign-in on Windows").first)
        assertEquals(Importance.HIGH to "\"urgent\"", c(pkg = "com.whatsapp", title = "Boss", text = "urgent: need the deck"))
        assertEquals(Importance.HIGH to "\"Priya\"", c(title = "Priya", text = "hi", kw = listOf(" Priya ")))
    }

    @Test fun ownAlertsAreIgnored() { // both flavors, so EdgeMind never re-alerts its own alerts
        assertEquals(Importance.IGNORE, c(pkg = "com.edgemind", title = "Missed call", text = "Mom").first)
        assertEquals(Importance.IGNORE, c(pkg = "com.edgemind.full", title = "Missed call", text = "Mom").first)
    }

    @Test fun normalAndIgnored() {
        assertEquals(Importance.NORMAL to "Message", c(pkg = "com.whatsapp", title = "Sam", text = "lunch?"))
        assertEquals(Importance.NORMAL, c(title = "Sale", text = "50% off shoes").first)
        assertEquals(Importance.IGNORE, c(title = "Downloading", ongoing = true).first)
        assertEquals(Importance.IGNORE, c(title = "Bank", text = "Your OTP is 123456").first)
        assertEquals(Importance.IGNORE, c(pkg = "com.android.systemui", title = "USB debugging").first)
        assertEquals(Importance.IGNORE, c(title = "", text = "").first)
        assertEquals(Importance.IGNORE, c(title = "Upload", cat = Notification.CATEGORY_PROGRESS).first)
    }
}

class DigestTest {
    private fun n(app: String, title: String, text: String = "", imp: Importance = Importance.NORMAL, reason: String = "", t: Long = 1_000) =
        NotifItem("$app$title$t", "pkg", app, title, text, t, null, imp, reason)

    @Test fun input_putsImportantFirst_andDedupes() {
        val items = listOf(
            n("WhatsApp", "Sam", "lunch?", t = 3000), n("WhatsApp", "Sam", "lunch??", t = 4000),
            n("Bank", "Debit", "INR 500", Importance.HIGH, "Money", t = 1000),
        )
        val s = Digest.input(items, emptyList(), 5000)
        assertTrue(s.startsWith("Important:\n- Debit: INR 500 (Bank)"))
        assertEquals(1, Regex("Sam").findAll(s).count())
        assertFalse(s.contains("!"))   // no internal markup for the model to echo
        assertEquals(Role.SYSTEM, Digest.messages(items, emptyList(), 5000)[0].role)
    }

    @Test fun compose_keepsEveryImportantItem_evenIfModelDropsThem() {
        val items = listOf(
            n("Bank", "HDFC", "INR 2,450 debited", Importance.HIGH, "Money"),
            n("Chat", "Priya", "urgent: review deck", Importance.HIGH, "\"urgent\""),
            n("Shop", "Sale", "50% off"),
        )
        val out = Digest.compose("You spent money at Amazon.\n- junk bullet", items, emptyList())
        assertTrue(out.startsWith("You spent money at Amazon.\n"))
        assertFalse(out.contains("junk bullet"))
        assertTrue(out.contains("- Money: HDFC — INR 2,450 debited"))
        assertTrue(out.contains("Priya"))
        assertFalse(out.contains("Upcoming"))
    }

    @Test fun input_isBounded() {
        val many = (1..500).map { n("App$it", "Title $it", "x".repeat(200), t = it.toLong()) }
        assertTrue(Digest.input(many, emptyList(), 0).length <= Digest.MAX_INPUT_CHARS + 200)
    }

    @Test fun fallback() {
        assertTrue(Digest.fallback(emptyList(), emptyList()).startsWith("A quiet day"))
        val f = Digest.fallback(listOf(n("Bank", "Debit", "INR 500", Importance.HIGH, "Money"), n("Chat", "Hi")),
            listOf(CalEvent("Dentist", 0, allDay = true)))
        assertTrue(f.startsWith("2 notifications"))
        assertTrue(f.contains("- Money: Debit — INR 500"))
        assertTrue(f.contains("All day Dentist"))
    }

    @Test fun delayUntil_nextOccurrence() {
        val cal = java.util.Calendar.getInstance().apply { set(2026, 0, 1, 21, 30, 0); set(java.util.Calendar.MILLISECOND, 0) }
        val now = cal.timeInMillis
        assertEquals(30 * 60_000L + 10 * 3_600_000L, DigestWorker.delayUntil(8, now))  // tomorrow 08:00
        assertEquals(30 * 60_000L, DigestWorker.delayUntil(22, now))                    // today 22:00
    }
}

class AlertTitleTest {
    private fun t(title: String, reason: String) = Alerts.alertTitle(NotifItem("k", "p", "Phone", title, "", 0, reason = reason))
    @Test fun noRepeats() {
        assertEquals("Missed call · Mom", t("Mom", "Missed call"))
        assertEquals("Missed call", t("Missed call", "Missed call"))
        assertEquals("2 missed calls from Mom", t("2 missed calls from Mom", "Missed call"))
        assertEquals("Phone", t("", ""))
    }
}

class DigestClipTest {
    @Test fun longTitlesAreClipped() {
        val huge = "Missed call · ".repeat(300)
        val out = Digest.compose(null, listOf(NotifItem("k", "p", "Phone", huge, huge, 0, importance = Importance.HIGH, reason = "Missed call")), emptyList())
        assertTrue(out.length < 300)
        assertTrue(out.contains("…"))
    }
}
