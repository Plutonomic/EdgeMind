package com.edgemind.bubble

import org.junit.Assert.*
import org.junit.Test

class BubbleRulesTest {
    private val own = "com.edgemind.full"

    @Test fun eligibility() {
        assertTrue(BubbleRules.eligible(true, false, "com.whatsapp", own))
        assertFalse(BubbleRules.eligible(true, true, "com.whatsapp", own))   // password
        assertFalse(BubbleRules.eligible(false, false, "com.whatsapp", own)) // not editable
        assertFalse(BubbleRules.eligible(true, false, own, own))             // our own popup
        assertFalse(BubbleRules.eligible(true, false, "com.android.systemui", own))
        assertFalse(BubbleRules.eligible(true, false, null, own))
    }

    @Test fun placement() {
        assertEquals(1000 - 100 - 25, BubbleRules.bubbleY(1000, 1100, 100, 2400)) // above the field
        assertEquals(150 + 25, BubbleRules.bubbleY(50, 150, 100, 2400))          // field at top: below it
        assertEquals(2300, BubbleRules.bubbleY(120, 2380, 100, 2400))                // tall field: clamped on screen
    }
}

class SnapTest {
    @Test fun snapsToNearestEdge() {
        org.junit.Assert.assertEquals(4, BubbleRules.snapX(100, 120, 1080, 4))
        org.junit.Assert.assertEquals(1080 - 120 - 4, BubbleRules.snapX(700, 120, 1080, 4))
    }
}
