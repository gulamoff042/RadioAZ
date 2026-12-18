package com.example.onlineradio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Reads the "now playing" title from an Icecast/Shoutcast stream.
 *
 * ICY metadata is embedded in the audio stream every `icy-metaint` bytes,
 * so a short-lived side connection is opened, the audio part is skipped and
 * only the metadata block is parsed.
 */
object IcyMetadata {

    private val CP1251: Charset = Charset.forName("windows-1251")

    suspend fun readTitle(url: String): String? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Icy-MetaData", "1")
                setRequestProperty("User-Agent", "RadioAZ/2.3")
            }
            val metaInt = connection.getHeaderField("icy-metaint")?.toIntOrNull()
                ?: connection.getHeaderField("Ice-MetaInt")?.toIntOrNull()
                ?: return@withContext null
            if (metaInt <= 0) return@withContext null

            connection.inputStream.use { input ->
                skipFully(input, metaInt.toLong())
                val lengthByte = input.read()
                if (lengthByte <= 0) return@withContext null
                val length = lengthByte * 16
                val data = ByteArray(length)
                var read = 0
                while (read < length) {
                    val chunk = input.read(data, read, length - read)
                    if (chunk < 0) break
                    read += chunk
                }
                if (read <= 0) return@withContext null
                val raw = decode(data, read)
                Regex("StreamTitle='(.*?)';", RegexOption.DOT_MATCHES_ALL)
                    .find(raw)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.trim()
                    ?.takeIf { it.isPlausibleTitle() }
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    /**
     * Russian streams still ship Windows-1251 metadata. A strict UTF-8 decode is
     * tried first; if it fails the payload is decoded as CP1251 instead of being
     * turned into a row of replacement glyphs.
     */
    private fun decode(bytes: ByteArray, length: Int): String = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, 0, length))
            .toString()
    } catch (_: CharacterCodingException) {
        String(bytes, 0, length, CP1251)
    }

    /**
     * Dead feeds answer with a JSON error blob (or an endless stream of it) instead
     * of a track name; showing that in the player is worse than showing nothing.
     */
    private fun String.isPlausibleTitle(): Boolean =
        isNotEmpty() &&
            length <= 120 &&
            !trimStart().startsWith("{") &&
            !contains("\"status\"")

    private fun skipFully(input: java.io.InputStream, bytes: Long) {
        var left = bytes
        val buffer = ByteArray(8 * 1024)
        while (left > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
            if (read < 0) return
            left -= read
        }
    }
}
