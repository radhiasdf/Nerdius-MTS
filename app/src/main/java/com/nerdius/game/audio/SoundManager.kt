package com.nerdius.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** Short sound effects, loaded once into a [SoundPool] (assets/audio/sfx). */
enum class Sfx(val file: String) {
    Click("click"), Chain("chain"), Correct("correct"), Wrong("wrong"), Attack("attack"),
    Thud("thud"), Hurt("hurt"), Victory("victory"), Cash("cash"), Whoosh("whoosh"), Flip("flip"),
    Sparkle("sparkle"), Treasure("treasure"), Equip("equip"), Unequip("unequip"), Potion("potion"),
    Pop("pop"), Ding("ding"), Fire("fire"), Nerd("nerd"),
}

/** Looping background tracks (assets/audio/music). */
enum class Music(val file: String) { Menu("menu"), Battle("battle"), Boss("boss") }

/** Lets any screen play a sound; null in previews. */
val LocalSound = staticCompositionLocalOf<SoundManager?> { null }

/**
 * Plays the game's music and sound effects with the player's volume settings.
 * Music fades between tracks and pauses while the app is in the background.
 */
class SoundManager(context: Context) {
    private val app = context.applicationContext
    private val scope = MainScope()

    private val pool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val sfxIds = HashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    private var sfxVolume = 0.8f
    private var sfxMuted = false
    private var musicVolume = 0.6f
    private var musicMuted = false
    private var foreground = true

    private var player: MediaPlayer? = null
    private var current: Music? = null
    private var fadeJob: Job? = null

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded += id }
        for (sfx in Sfx.entries) {
            runCatching {
                app.assets.openFd("audio/sfx/${sfx.file}.mp3").use { sfxIds[sfx] = pool.load(it, 1) }
            }.onFailure { Log.w(TAG, "Missing sound ${sfx.file}", it) }
        }
    }

    fun play(sfx: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (sfxMuted || sfxVolume <= 0f) return
        val id = sfxIds[sfx]?.takeIf { it in loaded } ?: return
        val v = (sfxVolume * volume).coerceIn(0f, 1f)
        pool.play(id, v, v, 1, 0, rate)
    }

    /** Plays [sfx] after [delayMs], e.g. so a hit lands mid-swing. */
    fun playLater(sfx: Sfx, delayMs: Long) {
        scope.launch { delay(delayMs); play(sfx) }
    }

    fun applySettings(sfxVolume: Float, sfxMuted: Boolean, musicVolume: Float, musicMuted: Boolean) {
        this.sfxVolume = sfxVolume
        this.sfxMuted = sfxMuted
        this.musicVolume = musicVolume
        this.musicMuted = musicMuted
        if (fadeJob?.isActive != true) player?.setVol(musicLevel)
        syncPlayback()
    }

    private val musicLevel get() = if (musicMuted) 0f else musicVolume
    private val shouldPlay get() = foreground && !musicMuted && musicVolume > 0f

    /** Switches the background track with a short fade; null stops the music. */
    fun setMusic(music: Music?) {
        if (music == current) return
        current = music
        fadeJob?.cancel()
        val old = player
        player = null
        fadeJob = scope.launch {
            try {
                if (old != null && old.isPlaying) ramp(old, musicLevel, 0f, 300)
            } finally {
                old?.release()
            }
            if (music == null) return@launch
            val next = createPlayer(music) ?: return@launch
            player = next
            if (shouldPlay) {
                next.setVol(0f)
                next.start()
                ramp(next, 0f, musicLevel, 700)
            }
        }
    }

    /** Called from the activity's onStart/onStop. */
    fun setForeground(visible: Boolean) {
        foreground = visible
        syncPlayback()
    }

    private fun syncPlayback() {
        val p = player ?: return
        runCatching {
            if (shouldPlay && !p.isPlaying) {
                p.setVol(musicLevel)
                p.start()
            } else if (!shouldPlay && p.isPlaying) {
                p.pause()
            }
        }
    }

    private suspend fun ramp(p: MediaPlayer, from: Float, to: Float, ms: Long) {
        val steps = 15
        for (i in 1..steps) {
            delay(ms / steps)
            runCatching { p.setVol(from + (to - from) * i / steps) }
        }
    }

    private fun createPlayer(music: Music): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            app.assets.openFd("audio/music/${music.file}.mp3").use {
                setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            isLooping = true
            prepare()
        }
    }.onFailure { Log.w(TAG, "Could not play ${music.file}", it) }.getOrNull()

    private fun MediaPlayer.setVol(v: Float) = setVolume(v, v)

    fun release() {
        scope.cancel()
        player?.release()
        player = null
        pool.release()
    }

    private companion object {
        const val TAG = "SoundManager"
    }
}
