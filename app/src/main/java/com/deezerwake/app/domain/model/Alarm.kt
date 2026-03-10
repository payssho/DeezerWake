package com.deezerwake.app.domain.model

data class Alarm(
    val id: Long = 0,
    val label: String = "",
    val hour: Int,
    val minute: Int,
    val repeatDays: List<Int> = emptyList(),
    val isEnabled: Boolean = true,
    val playlistId: Long? = null,
    val playlistType: String = "PLAYLIST",
    val playlistName: String = "",
    val playlistCoverUrl: String = "",
    val volumeLevel: Int = 80,
    val snoozeMinutes: Int = 10,
    val playMode: String = "INTERNAL",
    val playbackMode: String = PLAYBACK_SHUFFLE
) {
    val timeFormatted: String
        get() = String.format("%02d:%02d", hour, minute)

    val repeatDaysFormatted: String
        get() {
            if (repeatDays.isEmpty()) return "Une seule fois"
            val dayNames = listOf("", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
            return repeatDays.sorted().joinToString(", ") { dayNames.getOrElse(it) { "" } }
        }

    companion object {
        const val PLAYBACK_LOOP = "LOOP_ONE"
        const val PLAYBACK_SHUFFLE = "SHUFFLE"
    }
}
