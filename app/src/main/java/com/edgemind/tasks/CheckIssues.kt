package com.edgemind.tasks

enum class IssueKind { SECRET, TONE, SPELLING, CLARITY, OK }

data class CheckIssue(val kind: IssueKind, val text: String)

/** Turns the cleaned Check output ("- ..." lines or "Looks good.") into typed rows for the UI. */
object CheckIssues {
    private val secret = Regex("""one-time|otp|password|card number|security code|cvv|iban|bank account""", RegexOption.IGNORE_CASE)
    private val spelling = Regex("""spell|typo|should be|capitali|grammar|punctuation|misspel""", RegexOption.IGNORE_CASE)
    private val tone = Regex("""tone|rude|harsh|informal|aggressive|threat|polite|demanding|sarcas""", RegexOption.IGNORE_CASE)

    fun parse(output: String): List<CheckIssue> {
        val lines = output.lines().map { it.trim().removePrefix("-").trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty() || (lines.size == 1 && lines[0].startsWith("Looks good", ignoreCase = true)))
            return listOf(CheckIssue(IssueKind.OK, "Looks good — ready to send."))
        return lines.filterNot { it.startsWith("Looks good", ignoreCase = true) }.map { l ->
            val kind = when {
                // Secret warnings come from SensitiveScanner, whose lines all start with "Contains".
                l.startsWith("Contains", ignoreCase = true) && secret.containsMatchIn(l) -> IssueKind.SECRET
                spelling.containsMatchIn(l) -> IssueKind.SPELLING
                tone.containsMatchIn(l) -> IssueKind.TONE
                else -> IssueKind.CLARITY
            }
            CheckIssue(kind, l)
        }
    }
}
