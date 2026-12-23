package com.edgemind.tasks

import com.edgemind.entry.ProcessTextActivity
import com.edgemind.llm.Role
import org.junit.Assert.*
import org.junit.Test

class TaskEngineTest {
    @Test fun clean_stripsPreambleAndQuotes() {
        assertEquals("Can you send me the report?", TaskEngine.clean(Task.REPHRASE, "Here is the rewritten message:\n\"Can you send me the report?\""))
        assertEquals("Hello there.", TaskEngine.clean(Task.SPELL, "Sure! Here's the corrected text: Hello there."))
        assertEquals("Hi", TaskEngine.clean(Task.REPHRASE, "“Hi”"))
        assertEquals("Thanks!", TaskEngine.clean(Task.SPELL, "Corrected text: Thanks!"))
    }

    @Test fun clean_keepsLegitText() {
        assertEquals("He said \"hi\" to me", TaskEngine.clean(Task.REPHRASE, "He said \"hi\" to me"))
        assertEquals("- Looks rude", TaskEngine.clean(Task.CHECK, "  - Looks rude \n"))
        assertEquals("Here is my address: 5 Main St", TaskEngine.clean(Task.REPHRASE, "Here is my address: 5 Main St"))
        assertEquals("Here's the plan: meet at 5", TaskEngine.clean(Task.REPHRASE, "Here's the plan: meet at 5"))
    }

    @Test fun messages_includeToneAndText() {
        val m = TaskEngine.messages(Task.REPHRASE, "yo", Tone.FORMAL)
        assertEquals(Role.SYSTEM, m[0].role)
        assertTrue(m[0].content.contains("formal"))
        assertTrue(m.last().content.endsWith("\nyo"))
        assertEquals(Role.ASSISTANT, m[2].role) // example is a separate turn
        assertTrue(!m[0].content.contains("Example"))
    }

    @Test fun customInstructionGoesWithTheMessage() {
        val m = TaskEngine.messages(Task.REPHRASE, "send it", Tone.CUSTOM, custom = "make it more professional")
        assertTrue(m[0].content.contains("make it more professional"))
        assertTrue(m.last().content.contains("Instruction: make it more professional"))
        assertTrue(m.last().content.endsWith("send it"))
        assertTrue(m[1].content.contains("make it warmer")) // example uses a different instruction
        // Blank custom falls back to a normal rephrase
        assertTrue(TaskEngine.messages(Task.REPHRASE, "send it", Tone.CUSTOM, custom = " ").size > 2)
    }

    @Test fun exampleEchoIsRejected() {
        assertTrue(TaskEngine.echoedExample(Task.REPHRASE, "Could you call me back when you have a moment?", "running late sorry"))
        assertTrue(!TaskEngine.echoedExample(Task.REPHRASE, "Could you call me back when you have a moment?", "can u call me back"))
        assertTrue(runCatching { TaskEngine.clean(Task.REPHRASE, "Could you call me back when you have a moment?", "im late") }.isFailure)
    }

    @Test fun params_scaleWithInput() {
        assertEquals(0.0, TaskEngine.params(Task.SPELL, "x").temperature, 0.0)
        assertEquals(64, TaskEngine.params(Task.SPELL, "").maxTokens)
        assertEquals(768, TaskEngine.params(Task.REPHRASE, "a".repeat(5000)).maxTokens)
    }

    @Test fun aliasPicksTask() {
        assertEquals(Task.SPELL, ProcessTextActivity.taskFor("com.edgemind.entry.Spell"))
        assertEquals(Task.CHECK, ProcessTextActivity.taskFor("com.edgemind.entry.Check"))
        assertEquals(Task.REPHRASE, ProcessTextActivity.taskFor("com.edgemind.entry.Rephrase"))
    }
}
