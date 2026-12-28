package dev.reptempo.app.play

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import kotlin.concurrent.thread

interface Player {
    /** Plays the chunks one after the other as one stream. [next] and [onEnd] run on the player's own thread; null ends the stream. */
    fun play(next: () -> ShortArray?, onEnd: () -> Unit)
    /** Silent at once. onEnd isn't called. */
    fun stop()
    /** How much of the stream has really been heard. */
    fun positionMs(): Int
}

/** One AudioTrack that never pauses between sounds. Only a sound's place in the stream decides when it is heard. */
class CuePlayer : Player {
    private class Stream(val track: AudioTrack) {
        @Volatile var stopped = false
        @Volatile var written = 0L
        val stamp = AudioTimestamp()
    }

    @Volatile private var current: Stream? = null

    /** Gaps since play(). */
    val underruns: Int get() = current?.track?.let { runCatching { it.underrunCount }.getOrNull() } ?: 0

    @Synchronized override fun play(next: () -> ShortArray?, onEnd: () -> Unit) {
        stop()
        val track = AudioTrack.Builder()
            .setAudioAttributes(ATTRIBUTES)
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(RATE * Short.SIZE_BYTES)   // one second
            .build()
        track.startThresholdInFrames = CHUNK   // don't wait for a full buffer: a single beep is shorter than that
        val stream = Stream(track)
        current = stream
        track.play()
        thread(name = "beat") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val finished = try { write(stream, next) } finally { release(stream) }
            if (finished) onEnd()
        }
    }

    /** True if everything was heard. */
    private fun write(stream: Stream, next: () -> ShortArray?): Boolean {
        while (!stream.stopped) {
            val samples = next() ?: break
            var from = 0
            while (from < samples.size && !stream.stopped) {
                val n = stream.track.write(samples, from, minOf(CHUNK, samples.size - from))
                if (n < 0) return !stream.stopped   // the output is gone
                from += n
                stream.written += n
            }
        }
        if (stream.stopped) return false
        stream.track.stop()   // plays what is left in the buffer
        val deadline = System.nanoTime() + 3_000_000_000
        while (!stream.stopped && heard(stream) < stream.written && System.nanoTime() < deadline) Thread.sleep(10)
        return !stream.stopped
    }

    private fun release(stream: Stream) = synchronized(this) {
        stream.stopped = true
        if (current === stream) current = null
        stream.track.release()
    }

    @Synchronized override fun stop() {
        val stream = current ?: return
        current = null
        stream.stopped = true
        runCatching { stream.track.pause(); stream.track.flush() }   // this also wakes up the writing thread
    }

    @Synchronized override fun positionMs(): Int = current?.let { (heard(it) / PER_MS).toInt() } ?: 0

    private fun heard(stream: Stream): Long = synchronized(this) {
        if (stream.stopped) return 0
        val frames = if (stream.track.getTimestamp(stream.stamp) && stream.stamp.framePosition > 0)
            stream.stamp.framePosition + (System.nanoTime() - stream.stamp.nanoTime) * PER_MS / 1_000_000
        else stream.track.playbackHeadPosition.toLong()
        frames.coerceIn(0, stream.written)
    }

    companion object {
        private const val CHUNK = RATE / 10
        val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    }
}
