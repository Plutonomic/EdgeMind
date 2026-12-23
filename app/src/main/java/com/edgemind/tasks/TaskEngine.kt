package com.edgemind.tasks

import com.edgemind.llm.ChatMessage
import com.edgemind.llm.GenParams
import com.edgemind.llm.Role

enum class Task(val label: String) { REPHRASE("Rephrase"), SPELL("Fix spelling"), CHECK("Check") }

enum class Tone(val label: String, val instruction: String) {
    NATURAL("Natural", "clear, polite and natural"),
    /** The user's own instruction, e.g. "make it more professional". — shown second so it's visible without scrolling. */
    CUSTOM("Custom", "clear, polite and natural"),
    FRIENDLY("Friendly", "warm, friendly and casual"),
    FORMAL("Formal", "formal and professional"),
    CONCISE("Concise", "as short and direct as possible"),
    APOLOGETIC("Apologetic", "polite and apologetic"),
}

/** Prompts tuned for 1–4B models: one job, strict output format, a tiny example where it helps. */
object TaskEngine {
    fun messages(task: Task, text: String, tone: Tone = Tone.NATURAL, withExample: Boolean = true, custom: String = ""): List<ChatMessage> {
        val instruction = custom.trim().takeIf { tone == Tone.CUSTOM && it.isNotEmpty() }
        val system = when (task) {
            Task.REPHRASE ->
                "You rewrite messages. " +
                (if (instruction != null) "Rewrite the user's message following their instruction: \"$instruction\". "
                 else "Rewrite the user's message to be ${tone.instruction}. ") +
                "Keep the meaning, the language and any names, numbers and links. " +
                "Keep the same speaker: a request stays a request, a question stays a question. " +
                "Output only the rewritten message, with no quotes or explanation."
            Task.SPELL ->
                "You are a proofreader. Fix spelling, grammar, capitalisation and punctuation, and expand " +
                "text-speak (u -> you, tmrw -> tomorrow, thx -> thanks). Do not change the wording otherwise. " +
                "Output only the corrected text."
            Task.CHECK ->
                "You review a message before it is sent. Point out real problems only: rude or harsh tone, " +
                "unclear wording, or spelling mistakes. Each problem is one short bullet starting with \"- \" " +
                "that names the problem in this message. At most 3 bullets. " +
                "If there is no problem, answer only: Looks good."
        }
        // The example is a real earlier turn, not text inside the instructions: tiny models copied
        // an inline example verbatim ("running late" -> "Could you call me back...").
        // A custom instruction sits right next to the text (small models follow nearby instructions best).
        // The example uses a *different* instruction, so it teaches the format without competing in style.
        if (instruction != null && task == Task.REPHRASE) {
            fun turn(i: String, t: String) = "Instruction: $i\nMessage: $t"
            return if (withExample) listOf(
                ChatMessage(Role.SYSTEM, system),
                // One example only: with two, a 0.6B model mixed their content into the answer.
                ChatMessage(Role.USER, turn("make it warmer", "can u call me back")),
                ChatMessage(Role.ASSISTANT, CUSTOM_EXAMPLE_OUT),
                ChatMessage(Role.USER, turn(instruction, text)),
            ) else listOf(ChatMessage(Role.SYSTEM, system), ChatMessage(Role.USER, turn(instruction, text)))
        }
        if (!withExample) return listOf(ChatMessage(Role.SYSTEM, system), ChatMessage(Role.USER, frame(task, text)))
        val (exIn, exOut) = example(task)
        return listOf(
            ChatMessage(Role.SYSTEM, system),
            ChatMessage(Role.USER, frame(task, exIn)), ChatMessage(Role.ASSISTANT, exOut),
            ChatMessage(Role.USER, frame(task, text)),
        )
    }

    /** Labels the turn as text to work on, so the model doesn't treat it as chat or reuse the example. */
    private fun frame(task: Task, text: String) = when (task) {
        Task.REPHRASE -> "Rewrite this message:\n$text"
        Task.SPELL -> "Correct this text:\n$text"
        Task.CHECK -> "Review this message:\n$text"
    }

    private fun example(task: Task) = when (task) {
        Task.REPHRASE -> "can u call me back" to "Could you call me back when you have a moment?"
        Task.SPELL -> "i cant make it tmrw sry" to "I can't make it tomorrow, sorry."
        Task.CHECK -> "send it now or ur fired" to "- Threatening, harsh tone.\n- \"ur\" should be \"you're\"."
    }

    private const val CUSTOM_EXAMPLE_OUT = "Hi! Could you give me a call back when you get a chance? Thank you!"

    /** True when the model answered with its example instead of the user's text. */
    fun echoedExample(task: Task, output: String, input: String): Boolean {
        val (exIn, exOut) = example(task)
        fun norm(x: String) = x.lowercase().filter { it.isLetterOrDigit() }
        if (task == Task.REPHRASE && norm(output) == norm(CUSTOM_EXAMPLE_OUT) && norm(input) != norm(exIn)) return true
        return norm(output) == norm(exOut) && norm(input) != norm(exIn)
    }

    fun params(task: Task, text: String) = GenParams(
        temperature = when (task) { Task.SPELL -> 0.0; Task.CHECK -> 0.2; Task.REPHRASE -> 0.3 },
        maxTokens = when (task) { Task.CHECK -> 160; else -> (text.length / 2 + 64).coerceIn(64, 768) },
    )

    // Only matches assistant chatter ("Here is the rewritten message:"), not text like "Here is my address:".
    private val preamble = Regex(
        """^\s*(sure[,!.]?\s*)?(here('s| is) (the|your|a) [^:\n]{0,40}(message|text|version|rewrite|correction)[^:\n]{0,20}:""" +
            """|(rewritten|corrected|revised)( message| text)?:)\s*""",
        RegexOption.IGNORE_CASE,
    )

    /** Removes chatter small models add despite instructions ("Here is the rewritten message:", wrapping quotes). */
    fun clean(task: Task, output: String, input: String = ""): String {
        var s = output.trim()
        if (input.isNotBlank() && echoedExample(task, s, input))
            throw IllegalStateException("The model repeated its example instead of answering. Try again, or choose a larger model in Models.")
        if (task == Task.CHECK) return cleanCheck(s, input)
        s = s.replace(preamble, "").trim()
        for ((open, close) in listOf("\"" to "\"", "“" to "”", "'" to "'")) {
            if (s.length >= 2 && s.startsWith(open) && s.endsWith(close) && s.count { it == open[0] } <= 2) {
                s = s.substring(open.length, s.length - close.length).trim()
            }
        }
        return s
    }

    /** Normalises bullets, drops a contradictory "Looks good", and prepends rule-based secret warnings. */
    private fun cleanCheck(output: String, input: String): String {
        val bullets = output.lines()
            .map { it.trim().trimStart('-', '*', '•', ' ').trim() }
            .map { if (it.length >= 2 && it.first() == '"' && it.last() == '"') it.substring(1, it.length - 1).trim() else it }
            .filter { it.isNotEmpty() }
            .distinct()
        val issues = SensitiveScanner.scan(input) +
            bullets.filterNot { it.startsWith("Looks good", ignoreCase = true) }
        return if (issues.isEmpty()) "Looks good." else issues.take(5).joinToString("\n") { "- $it" }
    }
}
