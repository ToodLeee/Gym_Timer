package dev.reptempo.app.play

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import kotlin.concurrent.thread

interface Player {
    /** Plays the chunks one after the other as one stream. [next] and [onEnd] run on the player's own thread; null ends the stream. onEnd: true if all of it was heard. */
    fun play(next: () -> ShortArray?, onEnd: (Boolean) -> Unit)
    /** Silent at once. onEnd isn't called. */
    fun stop()
    /** How much of the stream has really been heard. */
    fun positionMs(): Int
}

/** One AudioTrack that never pauses between sounds. Only a sound's place in the stream decides when it is heard. */
class CuePlayer : Player {
    private class Stream(val track: AudioTrack) {
        @Volatile var stopped = false
        /** By stop(), not by its own end. */
        @Volatile var silenced = false
        @Volatile var written = 0L
        val startedNs = System.nanoTime()
        val stamp = AudioTimestamp()
    }

    @Volatile private var current: Stream? = null

    /** Where the last stream came to its end. Without it, a finished set would show its countdown again for a moment. */
    private var endMs = 0

    @Synchronized override fun play(next: () -> ShortArray?, onEnd: (Boolean) -> Unit) {
        stop()
        val track = try { newTrack() } catch (_: UnsupportedOperationException) { null } catch (_: IllegalStateException) { null }
        if (track == null) {   // no sound output right now
            thread(name = "beat") { onEnd(false) }
            return
        }
        val stream = Stream(track)
        current = stream
        thread(name = "beat") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val heardAll = try { write(stream, next) } finally { release(stream) }
            if (!stream.silenced) onEnd(heardAll)
        }
    }

    /** Already playing. */
    private fun newTrack(): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(ATTRIBUTES)
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(RATE * Short.SIZE_BYTES)   // one second
            .build()
        try {
            track.startThresholdInFrames = CHUNK   // don't wait for a full buffer: a single beep is shorter than that
            track.play()
        } catch (e: IllegalStateException) { track.release(); throw e }
        return track
    }

    /** True if everything was heard, false if it was stopped or the output is gone. */
    private fun write(stream: Stream, next: () -> ShortArray?): Boolean {
        while (!stream.stopped) {
            val samples = next() ?: break
            var from = 0
            while (from < samples.size && !stream.stopped) {
                val n = stream.track.write(samples, from, minOf(CHUNK, samples.size - from))
                if (n < 0) return false   // the output is gone
                from += n
                stream.written += n
            }
        }
        if (stream.stopped) return false
        // Not AudioTrack.stop(): that sets the position back to 0 while the rest is still being played.
        // The silence after the end keeps the output busy until then.
        stream.track.write(ShortArray(3 * CHUNK), 0, 3 * CHUNK)
        val deadline = System.nanoTime() + 3_000_000_000
        while (!stream.stopped && heard(stream) < stream.written && System.nanoTime() < deadline) Thread.sleep(10)
        // For checking the beat with adb logcat: both times have to agree, apart from the moment the output needs to start.
        Log.i("RepTempo", "played ${stream.written / PER_MS} ms in ${(System.nanoTime() - stream.startedNs) / 1_000_000} ms, gaps: ${stream.track.underrunCount}")
        return !stream.stopped
    }

    private fun release(stream: Stream) = synchronized(this) {
        if (current === stream) { endMs = (heard(stream) / PER_MS).toInt(); current = null }
        stream.stopped = true
        stream.track.release()
    }

    @Synchronized override fun stop() {
        endMs = 0
        val stream = current ?: return
        current = null
        stream.silenced = true
        stream.stopped = true
        runCatching { stream.track.pause(); stream.track.flush() }   // this also wakes up the writing thread
    }

    @Synchronized override fun positionMs(): Int = current?.let { (heard(it) / PER_MS).toInt() } ?: endMs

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
