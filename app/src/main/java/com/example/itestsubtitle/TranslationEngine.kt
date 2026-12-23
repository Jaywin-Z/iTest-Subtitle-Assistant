package com.example.itestsubtitle

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

/**
 * Offline-first English -> Simplified Chinese translation.
 * ML Kit downloads its language model on first use; after download, translation runs on-device.
 * Online LibreTranslate is available only when the user explicitly enables it.
 */
class TranslationEngine {
    @Volatile private var translator: Translator? = null
    private val main = Handler(Looper.getMainLooper())

    fun translateLocal(context: Context, english: String, callback: (String?) -> Unit) {
        try {
            val active = translator ?: run {
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(TranslateLanguage.CHINESE)
                    .build()
                Translation.getClient(options).also { translator = it }
            }
            active.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    active.translate(english)
                        .addOnSuccessListener { result -> callback(result) }
                        .addOnFailureListener { e -> callback("本地翻译失败：${e.localizedMessage ?: "请稍后重试"}") }
                }
                .addOnFailureListener { e ->
                    callback("本地翻译模型下载失败：请检查网络后重试。${e.localizedMessage ?: ""}")
                }
        } catch (e: Exception) {
            main.post { callback("本地翻译初始化失败：${e.localizedMessage ?: "未知错误"}") }
        }
    }

    fun translateOnline(context: Context, english: String, callback: (String?) -> Unit) {
        val prefs = context.getSharedPreferences("translation", Context.MODE_PRIVATE)
        val base = prefs.getString("endpoint", "")!!.trim().trimEnd('/')
        val apiKey = prefs.getString("api_key", "")!!.trim()
        if (base.isBlank()) {
            callback("未设置在线翻译服务地址")
            return
        }
        thread(name = "iTest-Online-Translate") {
            var connection: HttpURLConnection? = null
            try {
                require(base.startsWith("https://")) { "翻译服务必须使用 HTTPS 地址" }
                connection = (URL("$base/translate").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }
                val fields = linkedMapOf("q" to english, "source" to "en", "target" to "zh", "format" to "text")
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
                    throw IllegalStateException("HTTP $code：${detail.take(160)}；请检查服务商 API Key 和地址")
                }
                val translated = JSONObject(response).optString("translatedText").trim()
                if (translated.isBlank()) error("翻译服务没有返回译文")
                main.post { callback(translated) }
            } catch (e: Exception) {
                main.post { callback("在线翻译失败：${e.message ?: "请检查网络和 API Key"}") }
            } finally { connection?.disconnect() }
        }
    }

    fun close() {
        try { translator?.close() } catch (_: Exception) {}
        translator = null
    }
}
