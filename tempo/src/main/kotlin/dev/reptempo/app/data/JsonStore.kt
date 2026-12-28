package dev.reptempo.app.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

internal val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

/** One value in one file. A write that is cut off never costs more than that write. */
class JsonStore<T>(dir: File, name: String, private val serializer: KSerializer<T>, private val default: T) {
    private val file = File(dir, "$name.json")
    private val backup = File(dir, "$name.bak")
    private val temp = File(dir, "$name.tmp")

    /** Never throws. */
    fun read(): T = parse(file).recoverCatching { parse(backup).getOrThrow() }.getOrDefault(default)

    /** Throws an IOException when it can't, for example with a full storage. What was saved before stays. */
    fun write(value: T) {
        FileOutputStream(temp).use {
            it.write(json.encodeToString(serializer, value).toByteArray())
            it.fd.sync()
        }
        if (parse(file).isSuccess) move(file, backup)   // a broken file must not replace the good copy
        move(temp, file)
    }

    private fun parse(from: File): Result<T> = runCatching { json.decodeFromString(serializer, from.readText()) }

    private fun move(from: File, to: File) = Files.move(from.toPath(), to.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
}
