package com.example.itestsubtitle

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

/**
 * Online English -> Simplified Chinese translation.
 * Only recognized subtitle TEXT is sent. Audio is never sent by this class.
 * Compatible with LibreTranslate-style /translate endpoints.
 */
class TranslationEngine {
    fun translate(context: Context, english: String, callback: (String?) -> Unit) {
        val prefs = context.getSharedPreferences("translation", Context.MODE_PRIVATE)
        val base = prefs.getString("endpoint", "https://libretranslate.com")!!.trim().trimEnd('/')
        val apiKey = prefs.getString("api_key", "")!!.trim()
        thread(name = "iTest-Online-Translate") {
            var connection: HttpURLConnection? = null
            try {
                require(base.startsWith("https://")) {
                    "为保护字幕文本，翻译服务必须使用 HTTPS 地址"
                }
                connection = (URL("$base/translate").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }
                val fields = linkedMapOf(
                    "q" to english,
                    "source" to "en",
                    "target" to "zh",
                    "format" to "text"
                )
                if (apiKey.isNotBlank()) fields["api_key"] = apiKey
                val body = fields.entries.joinToString("&") {
                    URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
                }
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(body) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                if (code !in 200..299) {
                    val detail = try { JSONObject(response).optString("error", response) } catch (_: Exception) { response }
                    throw IllegalStateException("翻译服务 HTTP $code：${detail.take(180)}")
                }
                val translated = JSONObject(response).optString("translatedText").trim()
                if (translated.isBlank()) throw IllegalStateException("翻译服务没有返回译文")
                android.os.Handler(context.mainLooper).post { callback(translated) }
            } catch (e: Exception) {
                android.os.Handler(context.mainLooper).post { callback("在线翻译失败：${e.message ?: "请检查网络和翻译服务设置"}") }
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun close() { /* HttpURLConnection is closed per request. */ }
}
