package com.example.itestsubtitle

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private val requestCapture = 1001
    private lateinit var status: TextView
    private lateinit var historyBox: LinearLayout
    private lateinit var onlineSwitch: Switch

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(0xFF155FB8.toInt())
        background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFE7F0FF.toInt()); cornerRadius = dp(16).toFloat(); setStroke(dp(1), 0xFFD6E4F8.toInt()) }
        minHeight = dp(48)
        setOnClickListener { action() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(0xFFEFF4FC.toInt())
        }
        root.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(0xFFF7F9FD.toInt())
            cornerRadius = dp(24).toFloat()
        }
        scroll.addView(root)

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = dp(20).toFloat(); setStroke(dp(1), 0xFFE1EAF7.toInt()) }
        }
        brand.addView(TextView(this).apply {
            text = "iTest"; textSize = 22f; gravity = Gravity.CENTER
            setTextColor(0xFF1469E1.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD_ITALIC)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFEAF3FF.toInt()); cornerRadius = dp(32).toFloat() }
        }, LinearLayout.LayoutParams(dp(76), dp(54)))
        val brandText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        brandText.addView(TextView(this).apply { text = "iTest 听力字幕助手"; textSize = 20f; setTextColor(0xFF142B50.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD) })
        brandText.addView(TextView(this).apply { text = "大学英语在线测试系统 · 实时字幕辅助"; textSize = 13f; setTextColor(0xFF61738D.toInt()) })
        brand.addView(brandText)
        root.addView(brand)
        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(15), dp(17), dp(15))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFF142B50.toInt()); cornerRadius = dp(23).toFloat(); setStroke(dp(1), 0xFF527DB5.toInt()) }
        }
        preview.addView(TextView(this).apply { text = "●  iTest 听力字幕助手 · 运行中"; textSize = 15f; setTextColor(0xFF2BE28B.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD) })
        preview.addView(TextView(this).apply { text = "Could you tell me where the nearest station is?"; textSize = 21f; setTextColor(0xFFFFFFFF.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(12), 0, dp(10)) })
        preview.addView(View(this).apply { setBackgroundColor(0xFF465B7B.toInt()) }, LinearLayout.LayoutParams(-1, dp(1)))
        preview.addView(TextView(this).apply { text = "你能告诉我最近的车站在哪里吗？"; textSize = 17f; setTextColor(0xFFC2D2EB.toInt()); setPadding(0, dp(9), 0, 0) })
        val previewLp = LinearLayout.LayoutParams(-1, -2); previewLp.topMargin = dp(14); previewLp.bottomMargin = dp(14)
        root.addView(preview, previewLp)

        val privacy = TextView(this).apply {
            text = "隐私保护：Vosk 英文识别默认在本地运行，音频不会上传。中文翻译默认使用设备端 ML Kit 模型；首次下载模型需要网络，下载后可离线翻译。手动开启在线翻译时，仅发送英文字幕文本，不上传音频。"
            textSize = 14f; setTextColor(0xFF24466E.toInt())
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFE0EFFF.toInt()); cornerRadius = dp(16).toFloat() }
        }
        root.addView(privacy)

        onlineSwitch = Switch(this).apply {
            text = "联网语音识别（v5.2 尚未接入）"
            isChecked = SubtitleStore.isOnlineRequested(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    // Online backend is intentionally not wired until a provider and disclosure are configured.
                    isChecked = false
                    SubtitleStore.setOnlineRequested(this@MainActivity, false)
                    Toast.makeText(this@MainActivity, "在线识别服务尚未配置；当前不会上传音频。", Toast.LENGTH_LONG).show()
                } else SubtitleStore.setOnlineRequested(this@MainActivity, false)
            }
        }
        root.addView(onlineSwitch)
        val bilingualSwitch = Switch(this).apply {
            text = "双语字幕（默认使用本地翻译）"
            setTextColor(0xFF142B50.toInt())
            isChecked = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("bilingual", true)
            setOnCheckedChangeListener { _, checked ->
                getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("bilingual", checked).apply()
                Toast.makeText(this@MainActivity, if (checked) "已开启双语字幕：优先使用本地翻译" else "已关闭中文翻译", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(bilingualSwitch)
        val onlineTranslationSwitch = Switch(this).apply {
            text = "使用在线翻译（发送英文字幕文本）"
            setTextColor(0xFF142B50.toInt())
            isChecked = getSharedPreferences("translation", MODE_PRIVATE).getBoolean("online_enabled", false)
            setOnCheckedChangeListener { _, checked ->
                getSharedPreferences("translation", MODE_PRIVATE).edit().putBoolean("online_enabled", checked).apply()
                Toast.makeText(this@MainActivity, if (checked) "已开启在线翻译：仅发送英文字幕文本，不上传音频" else "已切换为本地翻译", Toast.LENGTH_LONG).show()
            }
        }
        root.addView(onlineTranslationSwitch)
        root.addView(TextView(this).apply {
            text = "本地翻译首次使用需要联网下载英中模型；下载完成后可离线翻译。在线翻译默认关闭。"
            textSize = 13f; setTextColor(0xFF425875.toInt()); setPadding(0, dp(4), 0, dp(8))
        })
        root.addView(button("在线翻译服务设置（地址 / API Key）") { showTranslationSettings() })
        root.addView(button("悬浮窗尺寸：小 / 中 / 大") { showOverlaySizeSettings() })
        root.addView(button("字幕设置：字体 / 颜色 / 透明度") { showSubtitleSettings() })

        status = TextView(this).apply {
            text = "状态：未开始"
            textSize = 16f; setTextColor(0xFF24364F.toInt())
            setPadding(0, dp(14), 0, dp(10))
        }
        root.addView(status)
        root.addView(button("开启悬浮窗权限") {
            if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else Toast.makeText(this, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show()
        })
        root.addView(button("选择英语模型文件夹") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 1002)
        })
        root.addView(button("开始监听系统声音") {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_LONG).show(); return@button
            }
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(mgr.createScreenCaptureIntent(), requestCapture)
        })
        root.addView(button("停止监听") {
            stopService(Intent(this, CaptureService::class.java))
            stopService(Intent(this, OverlayService::class.java))
            status.text = "状态：已停止"
        })
        root.addView(button("一键复制全部英文字幕") {
            SubtitleStore.copy(this, SubtitleStore.get(this).joinToString("\n"))
        })
        root.addView(button("导出 TXT 文件") { exportTxt() })
        root.addView(button("清空本次设备字幕记录") {
            SubtitleStore.clear(this); renderHistory()
        })

        root.addView(TextView(this).apply {
            text = "英文字幕记录"
            textSize = 20f; setTextColor(0xFF142B50.toInt())
            setPadding(0, dp(22), 0, dp(8))
        })
        historyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(historyBox)
        root.addView(TextView(this).apply {
            text = "制作人：Jyan"
            textSize = 16f; gravity = Gravity.CENTER
            setTextColor(0xFF1469E1.toInt())
            setPadding(0, dp(24), 0, dp(8))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        setContentView(scroll)
        renderHistory()
    }

    private fun renderHistory() {
        if (!::historyBox.isInitialized) return
        historyBox.removeAllViews()
        val lines = SubtitleStore.get(this).takeLast(100).asReversed()
        if (lines.isEmpty()) {
            historyBox.addView(TextView(this).apply { text = "暂无字幕。开始播放听力并授权系统音频捕获后，识别完成的英文句子会显示在这里。"; textSize = 14f; setTextColor(0xFF6C7C91.toInt()) })
        }
        lines.forEachIndexed { index, line ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(8))
                background = android.graphics.drawable.GradientDrawable().apply { setColor(if (index % 2 == 0) 0xFFFFFFFF.toInt() else 0xFFF7F9FD.toInt()); cornerRadius = dp(16).toFloat(); setStroke(dp(1), 0xFFE6ECF6.toInt()) }
            }
            card.addView(TextView(this).apply { text = line; textSize = 15f; setTextColor(0xFF1C2F49.toInt()) })
            card.addView(Button(this).apply {
                text = "复制英文"; isAllCaps = false; gravity = Gravity.END
                setOnClickListener { SubtitleStore.copy(this@MainActivity, line) }
            })
            historyBox.addView(card)
        }
    }


    private fun copyModelTree(source: DocumentFile, destination: File) {
        if (!destination.exists() && !destination.mkdirs()) error("无法创建模型目录")
        for (child in source.listFiles()) {
            val name = child.name ?: continue
            val target = File(destination, name)
            if (child.isDirectory) copyModelTree(child, target)
            else {
                val input = contentResolver.openInputStream(child.uri) ?: error("无法读取模型文件：$name")
                input.use { stream -> FileOutputStream(target).use { output -> stream.copyTo(output) } }
            }
        }
    }

    private fun showOverlaySizeSettings() {
        val labels = arrayOf("小窗（约 260dp）", "中窗（约 320dp）", "大窗（约 380dp）")
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        val current = prefs.getInt("overlay_size", 1).coerceIn(0, 2)
        android.app.AlertDialog.Builder(this)
            .setTitle("悬浮窗预设尺寸")
            .setSingleChoiceItems(labels, current) { dialog, which ->
                prefs.edit().putInt("overlay_size", which).remove("overlay_width").remove("overlay_height").apply()
                Toast.makeText(this, "尺寸已保存；重新打开悬浮窗后生效", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showTranslationSettings() {
        val prefs = getSharedPreferences("translation", MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        box.addView(TextView(this).apply {
            text = "仅在手动开启在线翻译时使用。只发送已识别的英文字幕文本，不上传音频。HTTP 400 通常表示服务商要求 API Key 或接口地址不匹配。"
            textSize = 13f
            setTextColor(0xFF425875.toInt())
        })
        val endpoint = EditText(this).apply {
            hint = "服务商提供的 HTTPS API 根地址"
            setSingleLine(true)
            setText(prefs.getString("endpoint", ""))
        }
        box.addView(endpoint)
        val key = EditText(this).apply {
            hint = "API Key（服务需要时填写）"
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("api_key", ""))
        }
        box.addView(key)
        android.app.AlertDialog.Builder(this)
            .setTitle("在线翻译设置")
            .setView(box)
            .setNegativeButton("取消", null)
            .setNeutralButton("测试翻译") { _, _ ->
                val url = endpoint.text.toString().trim()
                val apiKey = key.text.toString().trim()
                if (url.isBlank()) {
                    Toast.makeText(this, "请填写翻译服务地址", Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putString("endpoint", url.trimEnd('/')).putString("api_key", apiKey).apply()
                    TranslationEngine().translateOnline(this, "Hello, how are you?") { result ->
                        Toast.makeText(this, result ?: "在线翻译测试失败", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setPositiveButton("保存") { _, _ ->
                val url = endpoint.text.toString().trim()
                if (!url.startsWith("https://")) {
                    Toast.makeText(this, "为保护字幕文本，地址必须以 https:// 开头", Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putString("endpoint", url.trimEnd('/')).putString("api_key", key.text.toString().trim()).apply()
                    Toast.makeText(this, "翻译服务设置已保存", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun showSubtitleSettings() {
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        val current = prefs.getInt("font_size", 21)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), 0) }
        val preview = TextView(this).apply { text = "English subtitle preview"; textSize = current.toFloat(); setTextColor(prefs.getInt("font_color", android.graphics.Color.WHITE)); setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(0xFF142B50.toInt()) }
        val seek = SeekBar(this).apply { max = 18; progress = (current - 16).coerceIn(0, 18) }
        box.addView(TextView(this).apply { text = "字体大小"; setTextColor(0xFF142B50.toInt()) })
        box.addView(preview)
        box.addView(seek)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) { preview.textSize = (16 + progress).toFloat() }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        box.addView(TextView(this).apply { text = "字幕颜色"; setTextColor(0xFF142B50.toInt()); setPadding(0, dp(12), 0, dp(4)) })
        val colors = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val colorOptions = listOf("白色" to android.graphics.Color.WHITE, "浅蓝" to 0xFFB8D9FF.toInt(), "黄色" to 0xFFFFE082.toInt())
        colorOptions.forEachIndexed { index, pair ->
            val rb = RadioButton(this).apply { text = pair.first; id = 200 + index; setTextColor(0xFF142B50.toInt()) }
            colors.addView(rb)
            rb.setOnClickListener { preview.setTextColor(pair.second) }
            if (prefs.getInt("font_color", android.graphics.Color.WHITE) == pair.second) colors.check(rb.id)
        }
        if (colors.checkedRadioButtonId == -1) colors.check(200)
        box.addView(colors)
        box.addView(TextView(this).apply { text = "悬浮窗透明度"; setTextColor(0xFF142B50.toInt()); setPadding(0, dp(12), 0, dp(4)) })
        val alphaSeek = SeekBar(this).apply { max = 60; progress = (prefs.getInt("overlay_alpha", 92) - 40).coerceIn(0, 60) }
        box.addView(alphaSeek)
        android.app.AlertDialog.Builder(this).setTitle("字幕设置").setView(box)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val selectedColor = colorOptions.getOrNull(colors.checkedRadioButtonId - 200)?.second ?: android.graphics.Color.WHITE
                prefs.edit().putInt("font_size", 16 + seek.progress).putInt("font_color", selectedColor).putInt("overlay_alpha", 40 + alphaSeek.progress).apply()
                OverlayService.refreshSettings()
                Toast.makeText(this, "字幕样式已保存", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun exportTxt() {
        val text = SubtitleStore.get(this).joinToString("\n")
        if (text.isBlank()) { Toast.makeText(this, "暂无可导出的字幕", Toast.LENGTH_SHORT).show(); return }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "iTest-English-Subtitles.txt")
        }
        pendingExport = text
        startActivityForResult(intent, 1003)
    }

    private var pendingExport = ""
    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == RESULT_OK && data != null) {
            startService(Intent(this, OverlayService::class.java))
            val svc = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", resultCode); putExtra("projectionData", data)
            }
            startForegroundService(svc)
            status.text = "状态：正在本地识别（仅限允许捕获的应用）"
        } else if (requestCode == 1002 && resultCode == RESULT_OK && data != null) {
            contentResolver.takePersistableUriPermission(data.data!!, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                copyModelTree(DocumentFile.fromTreeUri(this, data.data!!)!!, File(getExternalFilesDir(null), "vosk-model-en"))
                Toast.makeText(this, "英语模型已导入。请确认所选文件夹为解压后的模型根目录。", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "模型导入失败：${e.message}", Toast.LENGTH_LONG).show()
            }
        } else if (requestCode == 1003 && resultCode == RESULT_OK && data?.data != null) {
            contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use { it.write(pendingExport) }
            Toast.makeText(this, "TXT 已导出", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() { super.onResume(); if (::historyBox.isInitialized) renderHistory() }
}
