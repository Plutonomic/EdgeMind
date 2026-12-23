package com.edgemind.tasks

import org.junit.Assert.*
import org.junit.Test

class SensitiveScannerTest {
    @Test fun detectsSecrets() {
        assertTrue(SensitiveScanner.scan("my otp is 483921").any { "one-time" in it })
        assertTrue(SensitiveScanner.scan("password: hunter2").any { "password" in it })
        assertTrue(SensitiveScanner.scan("card 4111 1111 1111 1111 exp 12/29").any { "card number" in it })
        assertTrue(SensitiveScanner.scan("IBAN DE89 3704 0044 0532 0130 00").any { "IBAN" in it })
    }

    @Test fun ignoresOrdinaryNumbers() {
        assertTrue(SensitiveScanner.scan("meet at 5, room 1204, call 555 0134").isEmpty())
        assertTrue(SensitiveScanner.scan("order 1234 5678 9012 3456").isEmpty()) // fails Luhn
    }

    @Test fun checkClean_mergesAndDropsContradiction() {
        val out = TaskEngine.clean(Task.CHECK, "- \"Looks good.\"\n- \"Rude or harsh tone.\"\n- Rude or harsh tone.", "my otp is 483921")
        assertEquals("- Contains a one-time / verification code — never share OTPs.\n- Rude or harsh tone.", out)
        assertEquals("Looks good.", TaskEngine.clean(Task.CHECK, "Looks good.", "see you at 5"))
        assertEquals("- \"do it already\" is a bit informal.",
            TaskEngine.clean(Task.CHECK, "- \"do it already\" is a bit informal.", "do it already"))
    }
}
