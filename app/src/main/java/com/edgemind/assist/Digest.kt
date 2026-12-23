package com.edgemind.assist

import com.edgemind.llm.ChatMessage
import com.edgemind.llm.Role
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CalEvent(val title: String, val start: Long, val allDay: Boolean, val location: String = "")

/** Builds the daily-summary prompt and a no-LLM fallback. Pure logic, unit-tested. */
object Digest {
    /** ~4.5k chars keeps the prompt inside a 2k-token on-device context with room for the answer. */
    const val MAX_INPUT_CHARS = 4500

    /**
     * The model only writes a short overview; the lists are built by [compose] from rules and the
     * calendar, so nothing important is dropped or invented even with a 0.6B model.
     */
    fun messages(items: List<NotifItem>, events: List<CalEvent>, now: Long = System.currentTimeMillis()): List<ChatMessage> {
        val system = "Summarise the user's day in 1 or 2 plain sentences from the notifications below. " +
            "Mention the most important things first. Use only the facts given. " +
            "No lists, no greetings, no times."
        return listOf(ChatMessage(Role.SYSTEM, system), ChatMessage(Role.USER, input(items, events, now)))
    }

    internal fun input(items: List<NotifItem>, events: List<CalEvent>, now: Long): String {
        val sb = StringBuilder()
        val ordered = items.distinctBy { it.app to it.title }
            .sortedWith(compareBy<NotifItem> { it.importance != Importance.HIGH }.thenByDescending { it.time })
        val high = ordered.filter { it.importance == Importance.HIGH }
        val rest = ordered.filter { it.importance != Importance.HIGH }
        fun line(n: NotifItem) = buildString {
            append("- ").append(n.title.take(60))
            if (n.text.isNotBlank() && n.text != n.title) append(": ").append(n.text.replace('\n', ' ').take(140))
            append(" (").append(n.app).append(")\n")
        }
        if (high.isNotEmpty()) sb.append("Important:\n")
        for (n in high) { val l = line(n); if (sb.length + l.length > MAX_INPUT_CHARS) break; sb.append(l) }
        if (rest.isNotEmpty() && sb.length < MAX_INPUT_CHARS) sb.append("Other (${rest.size}):\n")
        for (n in rest) { val l = line(n); if (sb.length + l.length > MAX_INPUT_CHARS) break; sb.append(l) }
        if (events.isNotEmpty()) sb.append("Calendar: ").append(events.take(5).joinToString { it.title }).append('\n')
        return sb.toString()
    }

    /** Shortens with an ellipsis so one runaway notification can't flood the summary. */
    fun clip(s: String, max: Int) = if (s.length <= max) s else s.take(max - 1).trimEnd() + "…"

    /** Final text: model overview (if any) + deterministic attention and calendar sections. */
    fun compose(overview: String?, items: List<NotifItem>, events: List<CalEvent>): String {
        val sb = StringBuilder()
        val o = overview?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() && !it.startsWith("-") }
            ?.joinToString(" ")?.take(400)
        sb.append(if (!o.isNullOrBlank()) o else headline(items)).append('\n')
        val high = items.filter { it.importance == Importance.HIGH }.distinctBy { it.app to it.title }
        if (high.isNotEmpty()) {
            sb.append("\nNeeds attention:\n")
            high.take(6).forEach { n ->
                sb.append("- ").append(n.reason).append(": ").append(clip(n.title, 60))
                if (n.text.isNotBlank() && n.text != n.title) sb.append(" — ").append(clip(n.text.replace('\n', ' '), 80))
                sb.append('\n')
            }
            if (high.size > 6) sb.append("- …and ${high.size - 6} more\n")
        }
        if (events.isNotEmpty()) {
            val fmt = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
            sb.append("\nUpcoming:\n")
            events.sortedBy { it.start }.take(5).forEach {
                sb.append("- ${if (it.allDay) "All day" else fmt.format(Date(it.start))} ${it.title}")
                if (it.location.isNotBlank()) sb.append(" @ ${it.location}")
                sb.append('\n')
            }
        }
        return sb.toString().trim()
    }

    private fun headline(items: List<NotifItem>): String {
        if (items.isEmpty()) return "A quiet day: no new notifications."
        val byApp = items.groupingBy { it.app }.eachCount().entries.sortedByDescending { it.value }
        return "${items.size} notifications (" + byApp.take(4).joinToString { "${it.key} ${it.value}" } + ")."
    }

    /** Used when no model/endpoint is available, or it fails. */
    fun fallback(items: List<NotifItem>, events: List<CalEvent>): String = compose(null, items, events)
}
