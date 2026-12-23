package com.edgemind.tasks

import org.junit.Assert.assertEquals
import org.junit.Test

class CheckIssuesTest {
    @Test fun parsesKinds() {
        val r = CheckIssues.parse("- Contains a one-time / verification code — never share OTPs.\n- \"do it already\" is a bit informal.\n- \"ur\" should be \"you're\".\n- The deadline is unclear.")
        assertEquals(listOf(IssueKind.SECRET, IssueKind.TONE, IssueKind.SPELLING, IssueKind.CLARITY), r.map { it.kind })
        assertEquals("\"do it already\" is a bit informal.", r[1].text)
    }

    @Test fun spellingNoteMentioningOtp_isNotASecret() {
        assertEquals(IssueKind.SPELLING, CheckIssues.parse("- \"my otp is 1\" should be \"my OTP is 1\".")[0].kind)
    }

    @Test fun looksGood() {
        assertEquals(listOf(IssueKind.OK), CheckIssues.parse("Looks good.").map { it.kind })
        assertEquals(listOf(IssueKind.OK), CheckIssues.parse("").map { it.kind })
    }
}
