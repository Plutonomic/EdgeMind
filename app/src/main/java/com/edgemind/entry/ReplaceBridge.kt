package com.edgemind.entry

/**
 * Lets the popup write its result back into a text field it did not get via PROCESS_TEXT
 * (the floating button in the `full` flavor registers [writer]). No-op in the `play` flavor.
 */
object ReplaceBridge {
    const val EXTRA_FROM_BUBBLE = "com.edgemind.FROM_BUBBLE"

    /** Returns true when the text was written into the field. */
    @Volatile var writer: ((String) -> Boolean)? = null
}
