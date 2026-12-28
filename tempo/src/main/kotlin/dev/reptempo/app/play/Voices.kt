package dev.reptempo.app.play

import dev.reptempo.app.domain.Say
import dev.reptempo.app.domain.VoiceInfo
import dev.reptempo.app.domain.Word
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The folders in assets/voice/. See docs/adding-a-voice.md. */
interface VoiceFiles {
    fun folders(): List<String>
    /** [path]: "folder/file.wav" */
    @Throws(IOException::class) fun open(path: String): InputStream
}

/** All 56 clips a voice needs. */
val everySay: List<Say> = Word.entries.map { Say.Cue(it) } + (1..30).map { Say.Number(it) } + listOf(Say.GetReady, Say.TwoMore, Say.LastOne, Say.Done)

fun fileName(say: Say): String = when (say) {
    is Say.Cue -> say.word.small
    is Say.Number -> "n" + "${say.n}".padStart(2, '0')
    Say.GetReady -> "get_ready"
    Say.TwoMore -> "two_more"
    Say.LastOne -> "last_one"
    Say.Done -> "done"
}

private fun maxMs(say: Say) = if (say is Say.Cue) 480 else 800

/** Only complete ones. */
fun findVoices(files: VoiceFiles): List<VoiceInfo> =
    files.folders().filter { problemsOf(files, it).isEmpty() }.map { VoiceInfo(it, nameOf(files, it)!!) }.sortedBy { it.name }

/** A sentence for each missing file, wrong format and clip that is too long. */
fun problemsOf(files: VoiceFiles, id: String): List<String> = buildList {
    if (nameOf(files, id).isNullOrBlank()) add("voice.json is missing or has no name.")
    for (say in everySay) {
        val file = fileName(say) + ".wav"
        val clip = try { readWav(files.open("$id/$file")) } catch (_: IOException) { add("$file is missing."); continue } catch (e: IllegalArgumentException) { add("$file: ${e.message}"); continue }
        if (clip.size > maxMs(say) * PER_MS) add("$file is longer than ${maxMs(say)} ms.")
    }
}

private fun nameOf(files: VoiceFiles, id: String): String? = runCatching {
    Json.parseToJsonElement(files.open("$id/voice.json").use { it.readBytes().decodeToString() }).jsonObject["name"]?.jsonPrimitive?.content
}.getOrNull()

class VoiceClips(files: VoiceFiles, id: String) {
    private val clips = everySay.associateWith { readWav(files.open("$id/${fileName(it)}.wav")) }
    operator fun get(say: Say): ShortArray = clips.getValue(say)
    /** Rounded up. */
    fun ms(say: Say): Int = (get(say).size + PER_MS - 1) / PER_MS
}

/** The samples of a WAV file with 48,000 Hz, mono, 16 bit. */
internal fun readWav(input: InputStream): ShortArray {
    val data = ByteBuffer.wrap(input.use { it.readBytes() }).order(ByteOrder.LITTLE_ENDIAN)
    fun id() = String(ByteArray(4).also(data::get), Charsets.US_ASCII)
    require(data.remaining() >= 12 && id() == "RIFF") { "not a WAV file." }
    data.int
    require(id() == "WAVE") { "not a WAV file." }
    var right = false
    while (data.remaining() >= 8) {
        val chunk = id()
        val size = data.int.let { if (it in 0..data.remaining()) it else data.remaining() }
        val start = data.position()
        if (chunk == "fmt " && size >= 16)
            right = data.short.toInt() == 1 && data.short.toInt() == 1 && data.int == RATE && data.getShort(start + 14).toInt() == 16
        if (chunk == "data") {
            require(right) { "needs 48,000 Hz, mono, 16 bit." }
            return ShortArray(size / 2) { data.short }
        }
        data.position((start + size + size % 2).coerceAtMost(data.limit()))
    }
    throw IllegalArgumentException("has no sound in it.")
}
