package com.example.realitylens

data class HistoryEntry(
    val label: String,
    val confidencePercent: String,
    val fact: String,
    val imagePath: String?,
    val timestamp: Long
)

object HistoryStore {
    val entries: MutableList<HistoryEntry> = mutableListOf()
}

