package com.aduka.musicplayer

import android.app.*
import android.content.Intent
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.os.Binder
import android.os.IBinder

class PlayerService : Service() {

    private val binder = PlayerBinder()
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null

    var currentSong: Song? = null
        private set

    var onSongChanged: ((Song?) -> Unit)? = null
    var onPlaybackStateChanged: ((isPlaying: Boolean) -> Unit)? = null

    private var playlist: List<Song> = emptyList()
    private var currentIndex: Int = -1

    inner class PlayerBinder : Binder() {
        fun getService(): PlayerService = this@PlayerService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int) {
        playlist = songs
        currentIndex = startIndex
        playCurrent()
    }

    private fun playCurrent() {
        if (currentIndex !in playlist.indices) return
        val song = playlist[currentIndex]
        currentSong = song

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(song.path)
            prepare()
            start()

            setOnCompletionListener { playNext() }
        }

        // Attach equalizer to this session
        mediaPlayer?.audioSessionId?.let { sessionId ->
            equalizer?.release()
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
        }

        onSongChanged?.invoke(song)
        onPlaybackStateChanged?.invoke(true)
        startForeground(1, buildNotification(song))
    }

    fun playPause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                onPlaybackStateChanged?.invoke(false)
            } else {
                it.start()
                onPlaybackStateChanged?.invoke(true)
            }
        }
    }

    fun playNext() {
        if (playlist.isEmpty()) return
        currentIndex = (currentIndex + 1) % playlist.size
        playCurrent()
    }

    fun playPrevious() {
        if (playlist.isEmpty()) return
        currentIndex = if (currentIndex - 1 < 0) playlist.size - 1 else currentIndex - 1
        playCurrent()
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0

    fun getDuration(): Int = mediaPlayer?.duration ?: 0

    fun seekTo(positionMs: Int) {
        mediaPlayer?.seekTo(positionMs)
    }

    // --- Equalizer controls ---

    fun getEqualizerBandLevelRange(): ShortArray =
        equalizer?.bandLevelRange ?: shortArrayOf(0, 0)

    fun getNumberOfBands(): Short = equalizer?.numberOfBands ?: 0

    fun setBandLevel(band: Short, level: Short) {
        equalizer?.setBandLevel(band, level)
    }

    fun getBandLevel(band: Short): Short = equalizer?.getBandLevel(band) ?: 0

    fun getPresetNames(): List<String> {
        val count = equalizer?.numberOfPresets ?: 0
        return (0 until count).map { equalizer?.getPresetName(it.toShort()) ?: "" }
    }

    fun usePreset(presetIndex: Short) {
        equalizer?.usePreset(presetIndex)
    }

    // --- Notification (required for foreground playback) ---

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "music_channel",
            "Music Playback",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(song: Song): Notification {
        return Notification.Builder(this, "music_channel")
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        equalizer?.release()
        super.onDestroy()
    }
}
