package com.krish.canopy.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import java.io.File
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Canopy audio engine (v2).
 *
 * A process-wide singleton so playback survives navigation between screens.
 * Two backends behind one state flow:
 *  - Real files ([AudioTrackInfo.filePath] set): [MediaPlayer], ready for
 *    course/breathing audio packs when content lands.
 *  - Dummy tracks (no file): tones synthesised on-device with [AudioTrack].
 *    There are no media assets in the repo yet, so every track the UI plays
 *    today is a generated placeholder and is labelled as such in the UI.
 *
 * Background playback: while playing, [AudioPlaybackService] runs as a
 * media-playback foreground service with a pause/stop notification. If the
 * service cannot start (platform restriction), playback still continues in
 * process; the failure is logged, never fatal.
 */
enum class DummyToneKind { AMBIENT_PAD, BREATHING, RAIN, SESSION_PAD }

data class AudioTrackInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationMs: Long,
    val dummyKind: DummyToneKind = DummyToneKind.AMBIENT_PAD,
    /** Absolute path to a real audio file (e.g. cached Cloudflare R2 pack). */
    val filePath: String? = null,
    /** Bundled APK asset path (e.g. `audio/gongs/gong-478.mp3`). */
    val assetPath: String? = null,
    /** Whether real [MediaPlayer] playback should loop continuously. */
    val looping: Boolean = false,
) {
    val isDummy: Boolean get() = filePath == null && assetPath == null
}

data class PlayerState(
    val track: AudioTrackInfo? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    /** Epoch millis when the sleep timer pauses playback; null = off. */
    val sleepTimerEndsAtMs: Long? = null,
    val completed: Boolean = false,
    val error: String? = null,
) {
    val sleepRemainingMs: Long?
        get() = sleepTimerEndsAtMs?.let { (it - System.currentTimeMillis()).coerceAtLeast(0L) }
}

object CanopyAudioPlayer {

    private const val TAG = "CanopyAudio"
    private const val SAMPLE_RATE = 44_100
    private const val CHUNK_FRAMES = 4_410 // 100 ms of mono audio

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var synthJob: Job? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    // Synth position is tracked in "track time" so speed and seek are exact.
    @Volatile private var synthPositionMs: Long = 0L
    @Volatile private var synthPlaying: Boolean = false
    private var rainLowPass: Double = 0.0
    private val random = java.util.Random(42L)

    // ------------------------------------------------------------------ API

    fun play(context: Context, track: AudioTrackInfo, startAtMs: Long = 0L) {
        appContext = context.applicationContext
        val current = _state.value
        if (current.track?.id == track.id && !current.completed) {
            resume()
            return
        }
        stopInternal(clearTrack = false)
        _state.value = PlayerState(
            track = track,
            isPlaying = true,
            positionMs = startAtMs.coerceIn(0L, track.durationMs),
            durationMs = track.durationMs,
            speed = current.speed,
        )
        if (track.filePath != null && File(track.filePath).exists()) {
            startMediaPlayer(track, startAtMs)
        } else if (track.assetPath != null) {
            startMediaPlayerFromAsset(context.applicationContext, track, startAtMs)
        } else {
            if (track.filePath != null) {
                Log.w(TAG, "Audio file missing, falling back to dummy tone: ${track.filePath}")
            }
            startSynth(track, startAtMs)
        }
        startTicker()
        startForegroundService()
    }

    fun pause() {
        if (!_state.value.isPlaying) return
        synthPlaying = false
        runCatching { audioTrack?.pause() }
        runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
        _state.update { it.copy(isPlaying = false) }
        // The foreground service observes state and stops itself on pause.
    }

    fun resume() {
        val s = _state.value
        val track = s.track ?: return
        if (s.isPlaying) return
        if (s.completed) {
            val ctx = appContext ?: return
            stopInternal(clearTrack = false)
            _state.value = PlayerState(track = track, durationMs = track.durationMs, speed = s.speed)
            play(ctx, track, 0L)
            return
        }
        synthPlaying = true
        if (track.isDummy && synthJob?.isActive != true) {
            // Writer exited (track completed, then user seeked back):
            // restart synthesis from the current position.
            runCatching { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.release() }
            audioTrack = null
            startSynth(track, s.positionMs)
        } else {
            runCatching { audioTrack?.play() }
        }
        mediaPlayer?.let { mp ->
            runCatching {
                applySpeed(mp, s.speed)
                mp.start()
            }
        }
        _state.update { it.copy(isPlaying = true, error = null) }
        startTicker()
        startForegroundService()
    }

    fun toggle(context: Context, track: AudioTrackInfo) {
        val s = _state.value
        when {
            s.track?.id != track.id -> play(context, track)
            s.isPlaying -> pause()
            else -> resume()
        }
    }

    fun seekTo(positionMs: Long) {
        val s = _state.value
        val track = s.track ?: return
        val target = positionMs.coerceIn(0L, s.durationMs)
        synthPositionMs = target
        rainLowPass = 0.0
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            if (s.isPlaying) audioTrack?.play()
        }
        runCatching { mediaPlayer?.seekTo(target.toInt()) }
        _state.update {
            it.copy(positionMs = target, completed = target >= it.durationMs && it.durationMs > 0)
        }
        if (target >= s.durationMs && s.durationMs > 0) pause()
        Log.d(TAG, "Seek ${track.id} to ${target}ms")
    }

    fun skipBy(deltaMs: Long) = seekTo(_state.value.positionMs + deltaMs)

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2f)
        _state.update { it.copy(speed = clamped) }
        // Synth reads speed per chunk. MediaPlayer: only apply while playing,
        // setting params while paused can start playback on some devices.
        mediaPlayer?.let { mp ->
            if (_state.value.isPlaying) runCatching { applySpeed(mp, clamped) }
        }
    }

    /** Sleep timer: pause playback after [minutes]; null or 0 turns it off. */
    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerEndsAtMs = null) }
            return
        }
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndsAtMs = endsAt) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            pause()
            _state.update { it.copy(sleepTimerEndsAtMs = null) }
        }
    }

    fun stop() {
        stopInternal(clearTrack = true)
        appContext?.let { ctx ->
            runCatching { ctx.stopService(Intent(ctx, AudioPlaybackService::class.java)) }
        }
    }

    // -------------------------------------------------------------- backends

    private fun startSynth(track: AudioTrackInfo, startAtMs: Long) {
        synthPositionMs = startAtMs.coerceIn(0L, track.durationMs)
        synthPlaying = true
        rainLowPass = 0.0
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        val trackOut = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuffer, CHUNK_FRAMES * 2 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack = trackOut
        trackOut.play()

        synthJob = scope.launch(Dispatchers.IO) {
            val buffer = ShortArray(CHUNK_FRAMES)
            while (isActive) {
                if (!synthPlaying) {
                    delay(80)
                    continue
                }
                val speed = _state.value.speed
                val chunkTrackMs = (CHUNK_FRAMES * 1000L / SAMPLE_RATE * speed).toLong()
                val startMs = synthPositionMs
                if (startMs >= track.durationMs) {
                    withContext(Dispatchers.Main) { onCompleted() }
                    break
                }
                for (i in buffer.indices) {
                    val posMs = startMs + (i * 1000L / SAMPLE_RATE * speed).toLong()
                    buffer[i] = sampleAt(track, posMs)
                }
                // Non-blocking write: if the device buffer is full we wait a
                // beat instead of blocking pause/seek handling.
                var written = 0
                while (isActive && synthPlaying && written < buffer.size) {
                    val n = trackOut.write(
                        buffer, written, buffer.size - written,
                        AudioTrack.WRITE_NON_BLOCKING,
                    )
                    if (n > 0) written += n else delay(20)
                }
                if (written >= buffer.size) {
                    synthPositionMs = min(track.durationMs, startMs + chunkTrackMs)
                }
            }
        }
    }

    /** One synthesised sample at [posMs] of track time. Pure and testable. */
    internal fun sampleAt(track: AudioTrackInfo, posMs: Long): Short {
        val t = posMs / 1000.0
        val durationSec = track.durationMs / 1000.0
        // Gentle fade in/out so dummy tones never click on or off.
        val fade = min(1.0, min(t / 2.0, (durationSec - t).coerceAtLeast(0.0) / 2.0))
        val value = when (track.dummyKind) {
            DummyToneKind.AMBIENT_PAD -> pad(t, listOf(110.0, 164.81, 220.0, 329.63), 0.05)
            DummyToneKind.SESSION_PAD -> {
                // Slow chord drift (Am - F - C - G roots), 30 s per chord.
                val chords = listOf(
                    listOf(110.0, 164.81, 261.63),
                    listOf(87.31, 130.81, 220.0),
                    listOf(130.81, 196.0, 261.63),
                    listOf(98.0, 146.83, 246.94),
                )
                pad(t, chords[((t / 30).toInt() % chords.size)], 0.04) +
                    0.05 * sin(2 * PI * 528.0 * t) * (0.5 + 0.5 * sin(2 * PI * t / 20.0))
            }
            DummyToneKind.BREATHING -> {
                // 14 s cycle matching Calm 4-4-6: swell in, hold, release.
                val phase = t % 14.0
                val env = when {
                    phase < 4.0 -> phase / 4.0
                    phase < 8.0 -> 1.0
                    else -> 1.0 - (phase - 8.0) / 6.0
                }
                (0.16 * env + 0.03) * sin(2 * PI * 196.0 * t) +
                    0.04 * env * sin(2 * PI * 392.0 * t)
            }
            DummyToneKind.RAIN -> {
                // One-pole low-passed noise; state carries across chunks.
                val white = random.nextDouble() * 2.0 - 1.0
                rainLowPass += 0.08 * (white - rainLowPass)
                rainLowPass * 0.55 * (0.8 + 0.2 * sin(2 * PI * t / 17.0))
            }
        }
        return (value * fade * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    private fun pad(t: Double, freqs: List<Double>, lfoHz: Double): Double {
        var sum = 0.0
        freqs.forEachIndexed { index, freq ->
            val gain = 0.55 + 0.45 * sin(2 * PI * lfoHz * (index + 1) * t + index)
            sum += gain * sin(2 * PI * freq * t)
        }
        return sum / freqs.size * 0.32
    }

    private fun startMediaPlayer(track: AudioTrackInfo, startAtMs: Long) {
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            mp.setDataSource(track.filePath)
            mp.isLooping = track.looping
            mp.setOnPreparedListener { player ->
                if (startAtMs > 0) player.seekTo(startAtMs.toInt())
                applySpeed(player, _state.value.speed)
                player.start()
                _state.update {
                    it.copy(
                        durationMs = player.duration.toLong().takeIf { d -> d > 0 }
                            ?: track.durationMs,
                        isPlaying = true,
                    )
                }
            }
            mp.setOnCompletionListener { onCompleted() }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "MediaPlayer error what=$what extra=$extra for ${track.id}")
                _state.update {
                    it.copy(isPlaying = false, error = "Could not play this audio file.")
                }
                true
            }
            mp.prepareAsync()
        }.onFailure { e ->
            Log.w(TAG, "MediaPlayer setup failed for ${track.id}", e)
            _state.update { it.copy(isPlaying = false, error = "Could not open this audio file.") }
        }
    }

    private fun startMediaPlayerFromAsset(
        context: Context,
        track: AudioTrackInfo,
        startAtMs: Long,
    ) {
        val assetPath = track.assetPath ?: return
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            context.assets.openFd(assetPath).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.isLooping = track.looping
            mp.setOnPreparedListener { player ->
                if (startAtMs > 0) player.seekTo(startAtMs.toInt())
                applySpeed(player, _state.value.speed)
                player.start()
                _state.update {
                    it.copy(
                        durationMs = player.duration.toLong().takeIf { d -> d > 0 }
                            ?: track.durationMs,
                        isPlaying = true,
                    )
                }
            }
            mp.setOnCompletionListener { onCompleted() }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "MediaPlayer asset error what=$what extra=$extra for ${track.id}")
                _state.update {
                    it.copy(isPlaying = false, error = "Could not play this audio asset.")
                }
                true
            }
            mp.prepareAsync()
        }.onFailure { e ->
            Log.w(TAG, "MediaPlayer asset setup failed for ${track.id}", e)
            runCatching { mp.release() }
            mediaPlayer = null
            startSynth(track, startAtMs)
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mp.playbackParams = PlaybackParams().setSpeed(speed)
        }
    }

    // ----------------------------------------------------------------- misc

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val s = _state.value
                if (s.track == null) break
                val pos = mediaPlayer?.let { runCatching { it.currentPosition.toLong() }.getOrNull() }
                    ?: synthPositionMs
                if (pos != s.positionMs) _state.update { it.copy(positionMs = pos) }
                if (!s.isPlaying && s.sleepTimerEndsAtMs == null) break
                delay(250)
            }
        }
    }

    private fun onCompleted() {
        synthPlaying = false
        runCatching { audioTrack?.pause() }
        _state.update {
            it.copy(isPlaying = false, positionMs = it.durationMs, completed = true)
        }
    }

    private fun stopInternal(clearTrack: Boolean) {
        synthPlaying = false
        synthJob?.cancel(); synthJob = null
        tickerJob?.cancel(); tickerJob = null
        sleepJob?.cancel(); sleepJob = null
        runCatching { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.release() }
        audioTrack = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        synthPositionMs = 0L
        if (clearTrack) _state.value = PlayerState(speed = _state.value.speed)
    }

    private fun startForegroundService() {
        val ctx = appContext ?: return
        val intent = Intent(ctx, AudioPlaybackService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }.onFailure { e ->
            // Playback continues in-process; only the notification is lost.
            Log.w(TAG, "Could not start playback foreground service", e)
        }
    }
}

/** Dummy track factories. Every title carries the dummy label on purpose. */
object DummyTracks {
    fun session(courseId: String, sessionId: String, title: String, minutes: Int) =
        AudioTrackInfo(
            id = "session:$courseId:$sessionId",
            title = title,
            subtitle = "Dummy tone placeholder - guided audio arrives with content packs",
            durationMs = minutes.coerceAtLeast(1) * 60_000L,
            dummyKind = DummyToneKind.SESSION_PAD,
        )

    fun breathing(patternName: String) = AudioTrackInfo(
        id = "breathing:$patternName",
        title = "Breathing tone - $patternName",
        subtitle = "Dummy tone placeholder, generated on this phone",
        durationMs = 10 * 60_000L,
        dummyKind = DummyToneKind.BREATHING,
    )

    fun ambient() = AudioTrackInfo(
        id = "ambient:pad",
        title = "Ambient pad",
        subtitle = "Dummy tone placeholder, generated on this phone",
        durationMs = 15 * 60_000L,
        dummyKind = DummyToneKind.AMBIENT_PAD,
    )

    fun rain() = AudioTrackInfo(
        id = "ambient:rain",
        title = "Rain noise",
        subtitle = "Dummy noise placeholder, generated on this phone",
        durationMs = 15 * 60_000L,
        dummyKind = DummyToneKind.RAIN,
    )
}
