package com.hafizai.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

private data class ChatMessage(val role: String, var content: String)

class MainActivity : Activity() {
    private val blue = Color.rgb(23, 105, 232)
    private val blueLight = Color.rgb(57, 135, 255)
    private val ink = Color.rgb(23, 36, 59)
    private val muted = Color.rgb(115, 130, 154)
    private val line = Color.rgb(226, 235, 247)
    private val soft = Color.rgb(245, 248, 254)
    private val white = Color.WHITE

    private val messages = mutableListOf<ChatMessage>()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("hafiz_ai", MODE_PRIVATE) }

    private lateinit var root: LinearLayout
    private lateinit var transcript: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var sendButton: TextView
    private lateinit var statusText: TextView
    private var serverUrl = ""
    private var waiting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = soft
        window.navigationBarColor = soft
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        serverUrl = prefs.getString("server_url", "") ?: ""
        readHistory()
        buildScreen()
        if (messages.isEmpty()) showWelcome() else renderMessages()
        updateStatus()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, strokeColor: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = true
        }
    }

    private fun buildScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(soft)
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(17), dp(12), dp(15), dp(12))
            setBackgroundColor(white)
        }
        val logo = TextView(this).apply {
            text = "H"
            textSize = 23f
            setTextColor(white)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            background = rounded(blue, 15)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(43), dp(43)))

        val brandBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }
        brandBox.addView(text("Hafiz AI", 18f, ink, true))
        brandBox.addView(text("Asisten AI pribadimu", 11f, muted))
        header.addView(brandBox, LinearLayout.LayoutParams(0, -2, 1f))

        val newChat = headerButton("＋")
        newChat.contentDescription = "Percakapan baru"
        newChat.setOnClickListener { startNewChat() }
        header.addView(newChat, LinearLayout.LayoutParams(dp(42), dp(42)))
        val settings = headerButton("⚙")
        settings.contentDescription = "Pengaturan server AI"
        settings.setOnClickListener { showSettings() }
        val settingsLp = LinearLayout.LayoutParams(dp(42), dp(42)).apply { leftMargin = dp(8) }
        header.addView(settings, settingsLp)
        root.addView(header)

        statusText = text("● AI belum terhubung", 11f, blue, true).apply {
            setPadding(dp(17), dp(8), dp(17), dp(8))
            setBackgroundColor(white)
        }
        root.addView(statusText)

        scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            setBackgroundColor(soft)
        }
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(18))
        }
        scroll.addView(transcript, ScrollView.LayoutParams(-1, -2))
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val composerArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(9), dp(13), dp(9))
            setBackgroundColor(soft)
        }
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(white, 18, line)
            setPadding(dp(14), dp(5), dp(7), dp(5))
        }
        input = EditText(this).apply {
            hint = "Tanyakan apa saja..."
            textSize = 14f
            setTextColor(ink)
            setHintTextColor(Color.rgb(153, 168, 188))
            setPadding(0, dp(8), dp(6), dp(8))
            background = null
            minLines = 1
            maxLines = 5
            gravity = Gravity.CENTER_VERTICAL
            isSingleLine = false
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        sendButton = TextView(this).apply {
            text = "➤"
            textSize = 20f
            setTextColor(white)
            gravity = Gravity.CENTER
            background = rounded(blue, 13)
            setOnClickListener { sendMessage() }
        }
        composer.addView(sendButton, LinearLayout.LayoutParams(dp(43), dp(43)))
        composerArea.addView(composer)
        composerArea.addView(text("Periksa jawaban penting dari sumber tepercaya.", 10f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, 0)
        })
        root.addView(composerArea)
        setContentView(root)
    }

    private fun headerButton(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 20f
        setTextColor(blue)
        gravity = Gravity.CENTER
        background = rounded(soft, 13)
    }

    private fun showWelcome() {
        transcript.removeAllViews()
        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(36), dp(10), dp(22))
        }
        val mark = TextView(this).apply {
            text = "H"
            textSize = 36f
            setTextColor(white)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            background = rounded(blue, 25)
        }
        welcome.addView(mark, LinearLayout.LayoutParams(dp(78), dp(78)))
        welcome.addView(text("Halo, selamat datang di", 18f, ink, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        })
        welcome.addView(text("Hafiz AI", 28f, blue, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(8))
        })
        welcome.addView(text("Tanyakan pelajaran, teknologi, sejarah, ide kreatif, atau hal yang ingin kamu pahami.", 13f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), dp(22))
        })
        transcript.addView(welcome)
        addSuggestion("🤖  Jelaskan cara kerja AI", "Jelaskan cara kerja kecerdasan buatan dengan bahasa sederhana.")
        addSuggestion("🌌  Belajar tentang luar angkasa", "Ceritakan fakta menarik tentang tata surya dan luar angkasa.")
        addSuggestion("📚  Bantu memahami pelajaran", "Bantu aku memahami konsep pelajaran dengan contoh yang mudah.")
        addSuggestion("💡  Cari ide kreatif", "Berikan beberapa ide proyek kreatif yang bisa dikerjakan di rumah.")
    }

    private fun addSuggestion(label: String, prompt: String) {
        val item = TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(ink)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(white, 14, line)
            setOnClickListener {
                input.setText(prompt)
                input.setSelection(input.text.length)
                input.requestFocus()
            }
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
        transcript.addView(item, lp)
    }

    private fun renderMessages() {
        transcript.removeAllViews()
        messages.forEach { addMessageBubble(it) }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun addMessageBubble(message: ChatMessage) {
        val isUser = message.role == "user"
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, dp(4), 0, dp(9))
        }
        val label = text(if (isUser) "Kamu" else "Hafiz AI", 10f, muted, true)
        label.setPadding(dp(4), 0, dp(4), dp(4))
        if (isUser) label.gravity = Gravity.END
        wrap.addView(label)
        val bubble = TextView(this).apply {
            text = message.content
            textSize = 14f
            setTextColor(if (isUser) white else ink)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            maxWidth = (resources.displayMetrics.widthPixels * 0.82f).toInt()
            background = if (isUser) rounded(blue, 17) else rounded(white, 17, line)
            setTextIsSelectable(true)
            setLineSpacing(dp(2).toFloat(), 1.0f)
        }
        wrap.addView(bubble)
        transcript.addView(wrap, LinearLayout.LayoutParams(-1, -2))
    }

    private fun sendMessage() {
        if (waiting) return
        val prompt = input.text?.toString()?.trim().orEmpty()
        if (prompt.isEmpty()) return
        if (serverUrl.isBlank()) {
            showSettings()
            return
        }
        messages.add(ChatMessage("user", prompt))
        messages.add(ChatMessage("assistant", "Hafiz AI sedang berpikir…"))
        input.setText("")
        waiting = true
        sendButton.isEnabled = false
        sendButton.alpha = 0.55f
        renderMessages()
        updateStatus()

        val requestMessages = messages.dropLast(1).takeLast(16).map { it.copy() }
        executor.execute {
            val reply = try {
                callBackend(requestMessages)
            } catch (e: Exception) {
                "Maaf, Hafiz AI belum bisa terhubung. ${friendlyError(e)}"
            }
            mainHandler.post {
                if (messages.isNotEmpty() && messages.last().role == "assistant") {
                    messages.last().content = reply
                } else {
                    messages.add(ChatMessage("assistant", reply))
                }
                waiting = false
                sendButton.isEnabled = true
                sendButton.alpha = 1f
                saveHistory()
                renderMessages()
                updateStatus()
            }
        }
    }

    private fun callBackend(history: List<ChatMessage>): String {
        val base = serverUrl.trim().removeSuffix("/")
        val endpoint = if (base.endsWith("/chat")) base else "$base/chat"
        val body = JSONObject().put("messages", JSONArray().apply {
            history.forEach { item ->
                put(JSONObject().put("role", item.role).put("content", item.content))
            }
        }).toString().toByteArray(StandardCharsets.UTF_8)

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(body) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(response) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                val detail = json.optString("detail").ifBlank { json.optString("error") }
                throw IllegalStateException(detail.ifBlank { "Server memberi kode $code." })
            }
            return json.optString("reply").ifBlank { "Server belum mengirim jawaban." }
        } finally {
            connection.disconnect()
        }
    }

    private fun friendlyError(e: Exception): String {
        val raw = e.message.orEmpty()
        return when {
            raw.contains("Unable to resolve host", true) -> "Periksa koneksi internet atau alamat server."
            raw.contains("failed to connect", true) -> "Server belum aktif atau alamat server salah."
            raw.contains("timeout", true) -> "Waktu koneksi habis. Coba lagi."
            else -> raw.take(220).ifBlank { "Periksa pengaturan server dan coba lagi." }
        }
    }

    private fun showSettings() {
        val field = EditText(this).apply {
            setSingleLine(true)
            textSize = 14f
            hint = "https://alamat-server-kamu"
            setText(serverUrl)
            setSelection(text.length)
            inputType = android.text.InputType.TYPE_CLASS_URI
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
            addView(text("Masukkan alamat HTTPS server Hafiz AI. Jangan masukkan API key di sini.", 13f, muted))
            addView(field, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }
        AlertDialog.Builder(this)
            .setTitle("Hubungkan Hafiz AI")
            .setView(container)
            .setNegativeButton("Batal", null)
            .setNeutralButton("Hapus", null)
            .setPositiveButton("Simpan") { _, _ ->
                serverUrl = field.text.toString().trim().removeSuffix("/")
                prefs.edit().putString("server_url", serverUrl).apply()
                updateStatus()
            }
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                        serverUrl = ""
                        prefs.edit().remove("server_url").apply()
                        updateStatus()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }

    private fun startNewChat() {
        if (waiting) return
        messages.clear()
        prefs.edit().remove("history").apply()
        showWelcome()
    }

    private fun updateStatus() {
        statusText.text = if (serverUrl.isBlank()) "● AI belum dihubungkan · Atur server" else "● Server disetel · siap mengirim pesan"
    }

    private fun saveHistory() {
        val array = JSONArray()
        messages.takeLast(60).forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) }
        prefs.edit().putString("history", array.toString()).apply()
    }

    private fun readHistory() {
        val raw = prefs.getString("history", null) ?: return
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val role = item.optString("role")
                val content = item.optString("content")
                if ((role == "user" || role == "assistant") && content.isNotBlank()) messages.add(ChatMessage(role, content))
            }
        } catch (_: Exception) {
            messages.clear()
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
