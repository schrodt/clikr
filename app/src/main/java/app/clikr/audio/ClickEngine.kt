package app.clikr.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import app.clikr.domain.BeatPosition
import app.clikr.domain.ClickSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference

/**
 * Spielt Klicks über einen AudioTrack im Streaming-Modus. Ein eigener Thread rendert Blöcke
 * mit dem [ClickRenderer] und schreibt sie blockierend in den Track; die Anzeige folgt der
 * tatsächlichen Abspielposition des Tracks, nicht der Rendering-Position.
 */
class ClickEngine(private val scope: CoroutineScope) {
    val sampleRate: Int = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it > 0 } ?: 48_000

    private val _position = MutableStateFlow<BeatPosition?>(null)
    /** Der zuletzt hörbar gewordene Hauptschlag. */
    val position: StateFlow<BeatPosition?> = _position.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** Wird aufgerufen, wenn eine endliche Quelle (Song, Klangvorschau) vollständig gespielt ist. */
    var onFinished: (() -> Unit)? = null

    @Volatile var sounds: SoundBank? = null
    @Volatile var volume: Float = 1f

    private class Request(val source: ClickSource?)

    private val request = AtomicReference<Request?>(null)
    private val scheduled = ConcurrentLinkedQueue<ClickRenderer.Scheduled>()
    @Volatile private var thread: Thread? = null
    @Volatile private var track: AudioTrack? = null
    @Volatile private var endFrame: Long? = null
    @Volatile private var keepRunning = false
    private var poller: Job? = null

    /** Startet die Wiedergabe von [source]; läuft schon etwas, wird die Quelle ersetzt. */
    @Synchronized
    fun play(source: ClickSource) {
        request.set(Request(source))
        if (thread != null) return
        keepRunning = true
        _running.value = true
        thread = Thread({ runAudio() }, "clikr-audio").apply { start() }
        poller = scope.launch(Dispatchers.Default) { pollPosition() }
    }

    @Synchronized
    fun stop() {
        keepRunning = false
        thread?.join(300)
        thread = null
        poller?.cancel()
        poller = null
        scheduled.clear()
        endFrame = null
        _position.value = null
        _running.value = false
    }

    private fun runAudio() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val block = FloatArray(BLOCK_FRAMES)
        val minBytes = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBytes, BLOCK_FRAMES * 4 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        track = t
        val renderer = ClickRenderer(sampleRate)
        val newlyScheduled = ArrayList<ClickRenderer.Scheduled>()
        try {
            t.play()
            while (keepRunning) {
                request.getAndSet(null)?.let {
                    renderer.setSource(it.source)
                    scheduled.clear()
                }
                renderer.sounds = sounds
                renderer.volume = volume
                renderer.render(block, newlyScheduled)
                scheduled.addAll(newlyScheduled)
                newlyScheduled.clear()
                endFrame = renderer.endFrame
                if (t.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) break
            }
        } finally {
            track = null
            runCatching { t.pause(); t.flush() }
            t.release()
        }
    }

    private suspend fun pollPosition() {
        while (scope.isActive && keepRunning) {
            val t = track
            if (t != null) {
                val head = t.playbackHeadPosition.toLong() and 0xFFFF_FFFFL
                var latest: ClickRenderer.Scheduled? = null
                while (true) {
                    val next = scheduled.peek() ?: break
                    if (next.frame > head) break
                    latest = scheduled.poll()
                }
                latest?.let { _position.value = it.position }
                val end = endFrame
                if (end != null && head >= end) {
                    scope.launch(Dispatchers.Main) {
                        stop()
                        onFinished?.invoke()
                    }
                    return
                }
            }
            delay(4)
        }
    }

    private companion object {
        const val BLOCK_FRAMES = 256
    }
}
