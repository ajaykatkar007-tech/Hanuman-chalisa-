package com.example.data

import com.example.model.DevotionalCategory
import com.example.model.DevotionalTrack

object DevotionalRepository {

    val allTracks: List<DevotionalTrack> = listOf(
        HanumanChalisaData.track,
        SundarkandData.track,
        StotraAndAartiData.marutiStotra,
        StotraAndAartiData.hanumanAshtak,
        StotraAndAartiData.bajrangBaan,
        StotraAndAartiData.hanumanAarti,
        StotraAndAartiData.ganpatiAarti
    )

    fun getTrackById(id: String): DevotionalTrack? = allTracks.firstOrNull { it.id == id }

    fun filterTracks(category: DevotionalCategory, query: String): List<DevotionalTrack> {
        val byCategory = if (category == DevotionalCategory.ALL) {
            allTracks
        } else {
            allTracks.filter { it.category == category }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return byCategory
        return byCategory.filter { track ->
            track.title.contains(trimmed, ignoreCase = true) ||
                track.subtitle.contains(trimmed, ignoreCase = true) ||
                track.deity.contains(trimmed, ignoreCase = true) ||
                track.author.contains(trimmed, ignoreCase = true) ||
                track.description.contains(trimmed, ignoreCase = true)
        }
    }
}
