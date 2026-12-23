package com.edgemind.tasks

/** Deterministic detection of secrets in a message. Small models miss these, so rules handle them. */
object SensitiveScanner {
    private val otp = Regex("""\b(otp|one[- ]time|verification|security|auth\w*|login|pin)\b[^\n]{0,25}?\b(\d{4,8})\b""", RegexOption.IGNORE_CASE)
    private val password = Regex("""\b(password|passwd|pwd|passcode)\b\s*(is|:|=)?\s*\S+""", RegexOption.IGNORE_CASE)
    private val cardCandidate = Regex("""\b(?:\d[ -]?){13,19}\b""")
    // Grouped ("DE89 3704 0044 ...") or compact ("DE8937040044...") IBAN.
    private val iban = Regex("""\b[A-Z]{2}\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,3})?\b""")
    private val cvv = Regex("""\b(cvv|cvc)\b\s*(is|:)?\s*\d{3,4}\b""", RegexOption.IGNORE_CASE)

    fun scan(text: String): List<String> = buildList {
        if (otp.containsMatchIn(text)) add("Contains a one-time / verification code — never share OTPs.")
        if (password.containsMatchIn(text)) add("Contains a password.")
        if (cardCandidate.findAll(text).any { luhn(it.value.filter(Char::isDigit)) }) add("Contains a payment card number.")
        if (cvv.containsMatchIn(text)) add("Contains a card security code (CVV).")
        if (iban.containsMatchIn(text)) add("Contains a bank account number (IBAN).")
    }

    internal fun luhn(digits: String): Boolean {
        if (digits.length !in 13..19) return false
        var sum = 0
        digits.reversed().forEachIndexed { i, c ->
            var d = c - '0'
            if (i % 2 == 1) { d *= 2; if (d > 9) d -= 9 }
            sum += d
        }
        return sum % 10 == 0
    }
}
