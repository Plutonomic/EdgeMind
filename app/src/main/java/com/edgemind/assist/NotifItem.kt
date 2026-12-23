package com.edgemind.assist

enum class Importance { HIGH, NORMAL, IGNORE }

data class NotifItem(
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val time: Long,
    val category: String? = null,
    val importance: Importance = Importance.NORMAL,
    val reason: String = "",
)
