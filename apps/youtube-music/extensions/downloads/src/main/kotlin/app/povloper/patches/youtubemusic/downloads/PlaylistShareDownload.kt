// SPDX-License-Identifier: GPL-3.0-only

@file:JvmName("PlaylistShareDownload")

package app.povloper.patches.youtubemusic.downloads

import android.net.Uri
import android.util.Base64
import android.util.Log
import app.reseam.runtime.Export
import java.io.ByteArrayOutputStream
import java.lang.reflect.Method
import java.nio.charset.StandardCharsets

private const val SHARE_ENTITY_ENDPOINT_FIELD = 387863284L
private const val OFFLINE_PLAYLIST_ENDPOINT_FIELD = 73082583L
private const val OFFLINEABILITY_CONTAINER_FIELD = 60572968L
private const val SHARE_CACHE_DURATION_MILLISECONDS = 30_000L
private const val DOWNLOADS_BRIDGE = "app.morphe.extension.music.patches.downloads.NativeDownloadsBridge"
private const val LOG_TAG = "PovloperPlaylistShare"
private val playlistIdPattern = Regex("^(?:VL)?(?:LM|PL[A-Za-z0-9_-]{11,}|OLAK5uy_[A-Za-z0-9_-]{11,}|MPRE[A-Za-z0-9_-]{8,}|RD[A-Za-z0-9_-]{10,})$")

@Volatile private var lastPlaylistId: String? = null
@Volatile private var lastShareTime = 0L

/** Observes Share commands and replaces a later playlist premium upsell with a native save command. */
@Export
fun resolveCommand(command: Any?): Any? {
    val message = command ?: return null
    val commandBytes = serializedBytes(message) ?: return null

    if (containsShareEndpoint(commandBytes, 0)) {
        val playlistId = findPlaylistId(commandBytes, 0)
        lastPlaylistId = playlistId
        lastShareTime = if (playlistId == null) 0L else System.currentTimeMillis()
        if (playlistId != null) Log.d(LOG_TAG, "Captured a playlist ID from the Share endpoint")
        return null
    }

    if (!containsAscii(commandBytes, "premium_upsell")) return null

    val age = System.currentTimeMillis() - lastShareTime
    val playlistId = lastPlaylistId
    if (playlistId == null || age < 0 || age > SHARE_CACHE_DURATION_MILLISECONDS) {
        lastPlaylistId = null
        lastShareTime = 0L
        return null
    }

    val replacement = parseNativeCommand(message, savePlaylistCommand(playlistId)) ?: return null
    lastPlaylistId = null
    lastShareTime = 0L
    Log.d(LOG_TAG, "Routed a playlist download using the recent Share endpoint")
    return replacement
}

private fun serializedBytes(message: Any): ByteArray? = try {
    message.javaClass.getMethod("toByteArray").invoke(message) as? ByteArray
} catch (_: ReflectiveOperationException) {
    null
}

private fun parseNativeCommand(defaultCommand: Any, bytes: ByteArray): Any? = try {
    val bridgeClass = Class.forName(DOWNLOADS_BRIDGE)
    val parseMessage: Method = bridgeClass.getMethod("parseMessage", Any::class.java, ByteArray::class.java)
    parseMessage.invoke(null, defaultCommand, bytes)
} catch (exception: ReflectiveOperationException) {
    Log.e(LOG_TAG, "Anddea Native downloads bridge is unavailable", exception)
    null
}

private fun containsShareEndpoint(bytes: ByteArray, depth: Int): Boolean {
    if (depth > 10) return false
    forEachField(bytes) { number, wireType, payload ->
        if (wireType != 2 || payload == null) return@forEachField false
        if (number == SHARE_ENTITY_ENDPOINT_FIELD || containsShareEndpoint(payload, depth + 1)) return true
        false
    }.let { return it }
}

private fun findPlaylistId(bytes: ByteArray, depth: Int): String? {
    if (depth > 10) return null
    var match: String? = null
    forEachField(bytes) { number, wireType, payload ->
        if (wireType != 2 || payload == null) return@forEachField false
        if (number == SHARE_ENTITY_ENDPOINT_FIELD) {
            match = playlistIdFromShareEndpoint(payload)
            if (match != null) return@forEachField true
        }
        if (match == null) match = findPlaylistId(payload, depth + 1)
        match != null
    }
    return match
}

private fun playlistIdFromShareEndpoint(bytes: ByteArray): String? {
    var playlistId: String? = null
    forEachField(bytes) { number, wireType, payload ->
        if (number != 1L || wireType != 2 || payload == null) return@forEachField false
        playlistId = playlistIdFromEntity(payload)
        playlistId != null
    }
    return playlistId
}

private fun playlistIdFromEntity(encodedEntity: ByteArray): String? {
    val encoded = encodedEntity.toString(StandardCharsets.UTF_8)
    val decoded = try {
        Base64.decode(Uri.decode(encoded).replace('-', '+').replace('_', '/'), Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        return null
    }
    var playlistId: String? = null
    forEachField(decoded) { number, wireType, payload ->
        if (number != 2L || wireType != 2 || payload == null) return@forEachField false
        val candidate = payload.toString(StandardCharsets.UTF_8)
        if (playlistIdPattern.matches(candidate)) playlistId = candidate
        playlistId != null
    }
    return playlistId
}

private fun savePlaylistCommand(playlistId: String): ByteArray {
    val normalizedId = playlistId.removePrefix("VL")
    val renderer = varintField(1, 1)
    val offlineability = bytesField(OFFLINEABILITY_CONTAINER_FIELD, renderer)
    val endpoint = bytesField(1, normalizedId.toByteArray(StandardCharsets.UTF_8)) +
        varintField(2, 1) + bytesField(4, offlineability)
    return bytesField(OFFLINE_PLAYLIST_ENDPOINT_FIELD, endpoint)
}

private fun bytesField(number: Long, payload: ByteArray): ByteArray =
    varint((number shl 3) or 2) + varint(payload.size.toLong()) + payload

private fun varintField(number: Long, value: Long): ByteArray =
    varint(number shl 3) + varint(value)

private fun varint(value: Long): ByteArray {
    val output = ByteArrayOutputStream()
    var remaining = value
    while (remaining and 0x7f.inv().toLong() != 0L) {
        output.write(((remaining and 0x7f) or 0x80).toInt())
        remaining = remaining ushr 7
    }
    output.write(remaining.toInt())
    return output.toByteArray()
}

private inline fun forEachField(bytes: ByteArray, action: (Long, Int, ByteArray?) -> Boolean): Boolean {
    var offset = 0
    while (offset < bytes.size) {
        val key = readVarint(bytes, offset) ?: return false
        offset = key.second
        val number = key.first ushr 3
        val wireType = (key.first and 7).toInt()
        when (wireType) {
            0 -> offset = readVarint(bytes, offset)?.second ?: return false
            1 -> offset += 8
            2 -> {
                val size = readVarint(bytes, offset) ?: return false
                offset = size.second
                if (size.first < 0 || size.first > bytes.size - offset) return false
                val end = offset + size.first.toInt()
                val payload = bytes.copyOfRange(offset, end)
                offset = end
                if (action(number, wireType, payload)) return true
                continue
            }
            5 -> offset += 4
            else -> return false
        }
        if (offset > bytes.size) return false
        if (action(number, wireType, null)) return true
    }
    return false
}

private fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int>? {
    var value = 0L
    var offset = start
    var shift = 0
    while (offset < bytes.size && shift < 64) {
        val next = bytes[offset++].toInt() and 0xff
        value = value or ((next and 0x7f).toLong() shl shift)
        if (next and 0x80 == 0) return value to offset
        shift += 7
    }
    return null
}

private fun containsAscii(bytes: ByteArray, value: String): Boolean {
    val needle = value.toByteArray(StandardCharsets.US_ASCII)
    if (needle.size > bytes.size) return false
    for (start in 0..bytes.size - needle.size) {
        if (needle.indices.all { bytes[start + it] == needle[it] }) return true
    }
    return false
}
