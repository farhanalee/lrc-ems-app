package pk.lrc.roadupdates.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pk.lrc.ems.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Talks to api/index.php on the LRC website.
 * The API uses the SAME MySQL database as the website.
 */
object Api {
    val BASE: String = BuildConfig.BASE_URL
    private const val ENDPOINT = "api/index.php"

    @Volatile
    var token: String? = null

    class ApiException(message: String, val code: Int = 0) : Exception(message)

    fun imageUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        return BASE + path.trimStart('/')
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun url(action: String, params: Map<String, String>): URL {
        val sb = StringBuilder(BASE).append(ENDPOINT).append("?a=").append(enc(action))
        for ((k, v) in params) {
            if (v.isNotEmpty()) sb.append('&').append(enc(k)).append('=').append(enc(v))
        }
        return URL(sb.toString())
    }

    suspend fun get(action: String, params: Map<String, String> = emptyMap()): JSONObject =
        withContext(Dispatchers.IO) { requestJson(url(action, params), null, null) }

    /** GET a separate API file next to index.php, e.g. "api/banners.php" (no ?a= action). */
    suspend fun getFile(path: String): JSONObject =
        withContext(Dispatchers.IO) { requestJson(URL(BASE + path.trimStart('/')), null, null) }

    /**
     * POST as multipart/form-data (works for both plain fields and photos).
     * arrays -> sent as name[] (e.g. vehicles[], remove_images[]); photos -> pictures[]
     */
    suspend fun post(
        action: String,
        fields: Map<String, String> = emptyMap(),
        arrays: Map<String, List<String>> = emptyMap(),
        photos: List<ByteArray> = emptyList()
    ): JSONObject = withContext(Dispatchers.IO) {
        val boundary = "----LRCApp" + System.currentTimeMillis()
        val out = ByteArrayOutputStream()
        fun w(s: String) = out.write(s.toByteArray(Charsets.UTF_8))
        for ((k, v) in fields) {
            w("--$boundary\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n")
        }
        for ((k, list) in arrays) {
            for (v in list) {
                w("--$boundary\r\nContent-Disposition: form-data; name=\"$k[]\"\r\n\r\n$v\r\n")
            }
        }
        photos.forEachIndexed { i, bytes ->
            w("--$boundary\r\nContent-Disposition: form-data; name=\"pictures[]\"; filename=\"app_photo_$i.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n")
            out.write(bytes)
            w("\r\n")
        }
        w("--$boundary--\r\n")
        requestJson(url(action, emptyMap()), out.toByteArray(), "multipart/form-data; boundary=$boundary")
    }

    /** Downloads a PDF (report / summary). Returns the raw bytes. */
    suspend fun downloadPdf(action: String, params: Map<String, String>): ByteArray = withContext(Dispatchers.IO) {
        val c = open(url(action, params))
        try {
            c.readTimeout = 180_000
            val code = c.responseCode
            val type = c.contentType ?: ""
            val stream = if (code in 200..299) c.inputStream else (c.errorStream ?: throw ApiException("Server error ($code)", code))
            val bytes = stream.use { it.readBytes() }
            if (type.contains("pdf", ignoreCase = true) || (bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF")) {
                bytes
            } else {
                val text = String(bytes, Charsets.UTF_8)
                val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
                    ?: text.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim().take(300)
                throw ApiException(if (msg.isBlank()) "PDF could not be created." else msg, code)
            }
        } catch (e: IOException) {
            throw ApiException("Internet connection problem. Please try again.")
        } finally {
            c.disconnect()
        }
    }

    private fun open(u: URL): HttpURLConnection {
        val c = u.openConnection() as HttpURLConnection
        c.connectTimeout = 20_000
        c.readTimeout = 90_000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "LRC-Android/" + BuildConfig.VERSION_NAME)
        token?.let { c.setRequestProperty("X-Auth-Token", it) }
        return c
    }

    private fun requestJson(u: URL, body: ByteArray?, contentType: String?): JSONObject {
        val c = open(u)
        try {
            if (body != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", contentType)
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            val json = try {
                JSONObject(text)
            } catch (e: Exception) {
                if (code == 404) {
                    throw ApiException("Server API not found (404). Please upload the 'api' folder (api/index.php) into the website folder on the server.", code)
                }
                val clean = text.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim().take(250)
                throw ApiException(if (clean.isEmpty()) "Server did not respond ($code)." else clean, code)
            }
            if (!json.optBoolean("ok", false)) {
                throw ApiException(json.optString("error", "Something went wrong."), code)
            }
            return json
        } catch (e: IOException) {
            throw ApiException("Internet connection problem. Please check your connection and try again.")
        } finally {
            c.disconnect()
        }
    }
}
