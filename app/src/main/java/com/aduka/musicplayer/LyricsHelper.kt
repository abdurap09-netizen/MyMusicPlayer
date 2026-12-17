package com.aduka.musicplayer

import java.io.File

/**
 * Looks for a ".lrc" file with the same name as the song,
 * e.g. "MySong.mp3" -> "MySong.lrc" in the same folder.
 * Returns plain lyrics text (timestamps stripped) or null if not found.
 */
object LyricsHelper {

    fun loadLyrics(song: Song): String? {
        val audioFile = File(song.path)
        val lrcFile = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")

        if (!lrcFile.exists()) return null

        return lrcFile.readLines().joinToString("\n") { line ->
            // Strip [00:12.34] style timestamps
            line.replace(Regex("\\[\\d{2}:\\d{2}(\\.\\d{2,3})?]"), "").trim()
        }.trim().ifEmpty { null }
    }
}
