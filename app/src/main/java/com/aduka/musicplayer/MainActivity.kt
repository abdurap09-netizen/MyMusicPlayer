package com.aduka.musicplayer

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var nowPlayingTitle: TextView
    private lateinit var btnPlayPause: Button
    private var songs: List<Song> = emptyList()

    private var playerService: PlayerService? = null
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as PlayerService.PlayerBinder
            playerService = binder.getService()
            bound = true

            playerService?.onSongChanged = { song ->
                runOnUiThread {
                    nowPlayingTitle.text = song?.let { "${it.title} — ${it.artist}" } ?: "ምንም እየተጫወተ አይደለም"
                }
            }
            playerService?.onPlaybackStateChanged = { isPlaying ->
                runOnUiThread {
                    btnPlayPause.text = if (isPlaying) "⏸" else "▶"
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        nowPlayingTitle = findViewById(R.id.nowPlayingTitle)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        val btnNext: Button = findViewById(R.id.btnNext)
        val btnPrevious: Button = findViewById(R.id.btnPrevious)
        val btnEqualizer: Button = findViewById(R.id.btnEqualizer)

        recyclerView.layoutManager = LinearLayoutManager(this)

        btnPlayPause.setOnClickListener { playerService?.playPause() }
        btnNext.setOnClickListener { playerService?.playNext() }
        btnPrevious.setOnClickListener { playerService?.playPrevious() }
        btnEqualizer.setOnClickListener { showEqualizerDialog() }

        checkPermissionAndLoadMusic()

        val serviceIntent = Intent(this, PlayerService::class.java)
        startService(serviceIntent)
        bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE)
    }

    private fun checkPermissionAndLoadMusic() {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_AUDIO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadMusic()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(permission), 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            loadMusic()
        } else {
            Toast.makeText(this, "ሙዚቃ ለማንበብ ፈቃድ ያስፈልጋል", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadMusic() {
        songs = MusicScanner.scanDeviceMusic(this)
        recyclerView.adapter = SongAdapter(songs) { position ->
            playerService?.setPlaylist(songs, position)
        }
    }

    private fun showEqualizerDialog() {
        val service = playerService ?: return
        val numBands = service.getNumberOfBands()
        if (numBands <= 0) {
            Toast.makeText(this, "መጀመሪያ አንድ ሙዚቃ ጀምር", Toast.LENGTH_SHORT).show()
            return
        }

        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val range = service.getEqualizerBandLevelRange()

        for (band in 0 until numBands) {
            val seekBar = SeekBar(this).apply {
                max = (range[1] - range[0]).toInt()
                progress = (service.getBandLevel(band.toShort()) - range[0]).toInt()
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                        if (fromUser) service.setBandLevel(band.toShort(), (value + range[0]).toShort())
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            layout.addView(TextView(this).apply { text = "ባንድ ${band + 1}" })
            layout.addView(seekBar)
        }

        AlertDialog.Builder(this)
            .setTitle("Equalizer")
            .setView(layout)
            .setPositiveButton("ዝጋ", null)
            .show()
    }

    override fun onDestroy() {
        if (bound) {
            unbindService(connection)
            bound = false
        }
        super.onDestroy()
    }
}
