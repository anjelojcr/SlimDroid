package dev.anjelojcr.slimdroid.core

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object ConditionalDownload {
    private const val TIMEOUT_MS = 15_000

    data class Response(
        val body: String?,
        val etag: String?
    )

    fun fetch(
        url: String,
        knownEtag: String?,
        maxBytes: Long,
        tag: String
    ): Response? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "SlimDroid/1.0")
                if (!knownEtag.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", knownEtag)
                }
            }

            val statusCode = connection.responseCode
            if (statusCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return Response(body = null, etag = knownEtag)
            }
            if (statusCode != HttpURLConnection.HTTP_OK) {
                Log.w(tag, "Unexpected HTTP response: $statusCode")
                return null
            }

            val contentLength = connection.contentLengthLong
            if (contentLength > maxBytes) {
                Log.w(tag, "Response exceeds maxBytes ($contentLength > $maxBytes)")
                return null
            }

            val etag = connection.getHeaderField("ETag")
            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8), 8192).use { reader ->
                val sb = StringBuilder()
                val buffer = CharArray(8192)
                var totalChars = 0L
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    totalChars += read
                    if (totalChars > maxBytes) {
                        Log.w(tag, "Streamed response exceeded maxBytes ($maxBytes)")
                        return null
                    }
                    sb.append(buffer, 0, read)
                }
                sb.toString()
            }

            Response(body = body, etag = etag)
        } catch (e: Exception) {
            Log.e(tag, "Download failed for $url", e)
            null
        } finally {
            connection?.disconnect()
        }
    }
}
