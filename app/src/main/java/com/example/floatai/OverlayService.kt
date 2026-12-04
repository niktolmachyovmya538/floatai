package com.example.floatai

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.BounceInterpolator
import android.view.animation.Interpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class OverlayService : Service(), TextToSpeech.OnInitListener {
    private lateinit var wm: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var skin: Skin
    private lateinit var avatarBmp: Bitmap
    private var skinIndex = 0
    private var mainColor = 0

    private lateinit var strip: View
    private lateinit var panel: LinearLayout
    private lateinit var log: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText

    // персонаж живёт в своём окне, поэтому его можно таскать по всему экрану
    private lateinit var avatar: ImageView
    private lateinit var charParams: WindowManager.LayoutParams
    private var charW = 0
    private var charH = 0
    private var lastX: Int? = null
    private var lastY: Int? = null
    private var winAnim: ValueAnimator? = null
    private var floatAnim: ObjectAnimator? = null
    private var closing = false
    private var lastErr = ""

    private val ui = Handler(Looper.getMainLooper())
    private val claudeMsgs = JSONArray()
    private val gemMsgs = JSONArray()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tr(key: String) = Lang.t(this, key)

    // миллиметры на экране (физический размер)
    private fun mm(v: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, v.toFloat(), resources.displayMetrics).toInt()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences("s", MODE_PRIVATE)
        val all = allSkins(this)
        skinIndex = prefs.getInt("skin", 0).coerceIn(0, all.size - 1)
        skin = all[skinIndex]
        avatarBmp = loadSkinBitmap(this, skin)
        mainColor = skinColor(avatarBmp)

        val ch = NotificationChannel("f", tr("channel"), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        val n = Notification.Builder(this, "f")
            .setContentTitle(tr("notif"))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, n)

        tts = TextToSpeech(this, this)
        buildStrip()
        buildPanel()
        buildChar()
        wm.addView(strip, stripParams())
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val lc = Lang.code(this)
            val res = tts?.setLanguage(Lang.ttsLocale(lc)) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (lc == "tk" && (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED)) {
                tts?.setLanguage(Locale("tr")) // туркменского голоса нет, берём близкий турецкий
            }
            ttsReady = true
        }
    }

    override fun onDestroy() {
        floatAnim?.cancel()
        winAnim?.cancel()
        try { wm.removeView(strip) } catch (e: Exception) {}
        try { wm.removeView(panel) } catch (e: Exception) {}
        try { wm.removeView(avatar) } catch (e: Exception) {}
        tts?.shutdown()
        recognizer?.destroy()
        super.onDestroy()
    }

    // ---------- полоса ----------

    private fun stripParams() = WindowManager.LayoutParams(
        mm(prefs.getInt("stw", 5)), mm(prefs.getInt("sth", 10)),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }

    private fun buildStrip() {
        val r = minOf(dp(10), mm(prefs.getInt("stw", 5))).toFloat()
        val v = View(this)
        v.background = GradientDrawable().apply {
            setColor(Color.argb(128, Color.red(mainColor), Color.green(mainColor), Color.blue(mainColor)))
            cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        }
        var downX = 0f
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> downX = e.rawX
                MotionEvent.ACTION_MOVE -> if (downX - e.rawX > dp(30)) openPanel()
                MotionEvent.ACTION_UP -> if (Math.abs(downX - e.rawX) < dp(5)) openPanel()
            }
            true
        }
        strip = v
    }

    // ---------- персонаж (отдельное окно, без фона) ----------

    private fun defaultX() = resources.displayMetrics.widthPixels - charW - dp(4)

    private fun defaultY() =
        maxOf(dp(30), resources.displayMetrics.heightPixels - dp(330) - charH - dp(60))

    private fun buildChar() {
        val h = mm(prefs.getInt("chsz", 25))
        val pad = maxOf(dp(6), h / 5) // запас вокруг картинки, чтобы подпрыгивание и тряска не обрезались
        val ratio = avatarBmp.width.toFloat() / avatarBmp.height
        val w = (h * ratio).toInt().coerceIn(h / 2, h * 3)
        charW = w + 2 * pad
        charH = h + 2 * pad

        val iv = ImageView(this)
        iv.setImageBitmap(avatarBmp)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        iv.setPadding(pad, pad, pad, pad)

        charParams = WindowManager.LayoutParams(
            charW, charH,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        var sx = 0f
        var sy = 0f
        var ox = 0
        var oy = 0
        var moved = false
        var longDone = false
        val longRun = Runnable {
            if (!moved) {
                longDone = true
                closePanel()
            }
        }
        iv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    winAnim?.cancel()
                    sx = e.rawX
                    sy = e.rawY
                    ox = charParams.x
                    oy = charParams.y
                    moved = false
                    longDone = false
                    ui.postDelayed(longRun, 700)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx
                    val dy = e.rawY - sy
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                        moved = true
                        ui.removeCallbacks(longRun)
                    }
                    if (moved) {
                        charParams.x = ox + dx.toInt()
                        charParams.y = oy + dy.toInt()
                        wm.updateViewLayout(iv, charParams)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    ui.removeCallbacks(longRun)
                    if (longDone) {
                        // долгое нажатие уже убрало персонажа
                    } else if (moved) {
                        lastX = charParams.x
                        lastY = charParams.y
                    } else {
                        poke()
                        if (panel.parent != null) hideChat() else showChat()
                    }
                }
            }
            true
        }
        avatar = iv
    }

    private fun slide(fx: Int, fy: Int, tx: Int, ty: Int, interp: Interpolator, dur: Long) {
        val a = ValueAnimator.ofFloat(0f, 1f)
        a.interpolator = interp
        a.duration = dur
        a.addUpdateListener {
            val f = it.animatedValue as Float
            charParams.x = (fx + (tx - fx) * f).toInt()
            charParams.y = (fy + (ty - fy) * f).toInt()
            if (avatar.parent != null) wm.updateViewLayout(avatar, charParams)
        }
        a.start()
        winAnim = a
    }

    private fun animateIn() {
        avatar.animate().cancel()
        winAnim?.cancel()
        avatar.alpha = 1f
        avatar.scaleX = 1f
        avatar.scaleY = 1f
        avatar.rotation = 0f
        avatar.rotationY = 0f
        val tx = lastX ?: defaultX()
        val ty = lastY ?: defaultY()
        charParams.x = tx
        charParams.y = ty
        val sw = resources.displayMetrics.widthPixels
        when (skinIndex % 5) {
            0 -> { // вылетает справа
                charParams.x = sw
                slide(sw, ty, tx, ty, OvershootInterpolator(1.2f), 650)
            }
            1 -> { // выпрыгивает с увеличением
                avatar.scaleX = 0f
                avatar.scaleY = 0f
                avatar.animate().scaleX(1f).scaleY(1f)
                    .setInterpolator(OvershootInterpolator(2f)).setDuration(550).start()
            }
            2 -> { // влетает, крутясь
                avatar.rotation = -360f
                avatar.scaleX = 0f
                avatar.scaleY = 0f
                avatar.animate().rotation(0f).scaleX(1f).scaleY(1f).setDuration(700).start()
            }
            3 -> { // падает сверху и отскакивает
                charParams.y = -charH
                slide(tx, -charH, tx, ty, BounceInterpolator(), 850)
            }
            else -> { // переворот
                avatar.rotationY = 90f
                avatar.alpha = 0f
                avatar.animate().rotationY(0f).alpha(1f).setDuration(600).start()
            }
        }
    }

    private fun startFloat() {
        floatAnim?.cancel()
        val a = ObjectAnimator.ofFloat(avatar, "translationY", 0f, -maxOf(dp(2), charH / 25).toFloat())
        a.duration = 1200
        a.repeatCount = ValueAnimator.INFINITE
        a.repeatMode = ValueAnimator.REVERSE
        a.start()
        floatAnim = a
    }

    private fun poke() {
        val a = ObjectAnimator.ofFloat(avatar, "rotation", 0f, 8f, -8f, 5f, -5f, 0f)
        a.duration = 450
        a.start()
    }

    private fun bounce() {
        avatar.animate().scaleX(1.1f).scaleY(1.1f).setDuration(120).withEndAction {
            avatar.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
        }.start()
    }

    // ---------- прозрачный чат ----------

    private fun panelParams() = WindowManager.LayoutParams(
        (resources.displayMetrics.widthPixels * 0.9).toInt(), dp(330),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.BOTTOM or Gravity.END
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }

    private fun tv(t: String, size: Float) = TextView(this).apply {
        text = t
        textSize = size
        setPadding(dp(8), dp(8), dp(8), dp(8))
    }

    private fun buildPanel() {
        val p = LinearLayout(this)
        p.orientation = LinearLayout.VERTICAL // фона нет: панель полностью прозрачная

        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.setPadding(dp(10), dp(2), dp(4), dp(2))
        pill.background = GradientDrawable().apply {
            setColor(Color.argb(150, 0, 0, 0))
            cornerRadius = dp(20).toFloat()
        }
        val nm = tv(skin.name, 15f)
        nm.setTextColor(Color.WHITE)
        val close = tv("✕", 18f)
        close.setTextColor(Color.WHITE)
        close.setOnClickListener { closePanel() }
        val hide = tv("▾", 18f)
        hide.setTextColor(Color.WHITE)
        hide.setOnClickListener { hideChat() }
        pill.addView(nm)
        pill.addView(hide)
        pill.addView(close)

        log = LinearLayout(this)
        log.orientation = LinearLayout.VERTICAL
        log.setPadding(dp(6), dp(6), dp(6), dp(6))
        scroll = ScrollView(this)
        scroll.addView(log)

        input = EditText(this)
        input.hint = tr("hint")
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.LTGRAY)
        input.maxLines = 3
        input.textSize = 15f
        val mic = tv("🎤", 24f)
        mic.setTextColor(Color.WHITE)
        mic.setOnClickListener { listen() }
        val sendBtn = tv("➤", 24f)
        sendBtn.setTextColor(Color.WHITE)
        sendBtn.setOnClickListener {
            val q = input.text.toString().trim()
            input.setText("")
            send(q)
        }
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(10), dp(2), dp(6), dp(2))
        row.background = GradientDrawable().apply {
            setColor(Color.argb(150, 0, 0, 0))
            cornerRadius = dp(24).toFloat()
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        mic.gravity = Gravity.CENTER
        sendBtn.gravity = Gravity.CENTER
        sendBtn.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(mainColor)
        }
        row.addView(mic, LinearLayout.LayoutParams(dp(42), dp(42)))
        row.addView(sendBtn, LinearLayout.LayoutParams(dp(42), dp(42)))

        p.addView(
            pill,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        p.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val rowLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        rowLp.setMargins(dp(4), dp(4), dp(4), dp(6))
        p.addView(row, rowLp)
        panel = p
    }

    private fun popChat(delay: Long) {
        panel.animate().cancel()
        panel.alpha = 0f
        wm.addView(panel, panelParams())
        panel.post {
            panel.pivotX = panel.width.toFloat()
            panel.pivotY = panel.height.toFloat()
            panel.scaleX = 0.8f
            panel.scaleY = 0.8f
            panel.translationY = dp(30).toFloat()
            panel.animate().setInterpolator(OvershootInterpolator(1.4f))
                .setStartDelay(delay).setDuration(380)
                .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).start()
        }
        if (log.childCount == 0) addMsg(tr("greeting"), false)
    }

    // вытянули шторку: выходит персонаж и всплывает чат
    private fun openPanel() {
        if (avatar.parent != null || closing) return
        try { wm.removeView(strip) } catch (e: Exception) {}
        animateIn()
        startFloat()
        wm.addView(avatar, charParams)
        popChat(150)
        speak(tr("hello"), false)
    }

    // персонаж остаётся, чат снова открывается
    private fun showChat() {
        if (panel.parent != null || closing || avatar.parent == null) return
        popChat(0)
    }

    // персонаж остаётся, чат сворачивается
    private fun hideChat() {
        if (panel.parent == null) return
        tts?.stop()
        panel.animate().setStartDelay(0).setInterpolator(LinearInterpolator())
            .alpha(0f).setDuration(200).withEndAction {
                if (panel.alpha == 0f) {
                    try { wm.removeView(panel) } catch (e: Exception) {}
                }
            }.start()
    }

    // убрать всё: персонаж уезжает, остаётся шторка
    private fun closePanel() {
        if (closing || avatar.parent == null) return
        closing = true
        tts?.stop()
        floatAnim?.cancel()
        winAnim?.cancel()
        if (panel.parent != null) {
            panel.animate().setStartDelay(0).setInterpolator(LinearInterpolator())
                .alpha(0f).setDuration(250).start()
        }
        val fx = charParams.x
        val tx = resources.displayMetrics.widthPixels
        val a = ValueAnimator.ofFloat(0f, 1f)
        a.duration = 300
        a.addUpdateListener {
            val f = it.animatedValue as Float
            charParams.x = (fx + (tx - fx) * f).toInt()
            if (avatar.parent != null) wm.updateViewLayout(avatar, charParams)
        }
        a.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                try { wm.removeView(panel) } catch (e: Exception) {}
                try { wm.removeView(avatar) } catch (e: Exception) {}
                avatar.translationY = 0f
                wm.addView(strip, stripParams())
                closing = false
            }
        })
        a.start()
    }

    private fun addMsg(text: String, user: Boolean): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = 15f
        t.setPadding(dp(12), dp(8), dp(12), dp(8))
        val darkTheme = prefs.getString("theme", "light") == "dark"
        t.setTextColor(if (user || darkTheme) Color.WHITE else Color.BLACK)
        t.background = GradientDrawable().apply {
            if (user) {
                setColor(Color.argb(215, Color.red(mainColor), Color.green(mainColor), Color.blue(mainColor)))
            } else {
                setColor(if (darkTheme) Color.argb(220, 36, 32, 54) else Color.argb(205, 255, 255, 255))
            }
            cornerRadius = dp(14).toFloat()
        }
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.gravity = if (user) Gravity.END else Gravity.START
        lp.setMargins(0, dp(4), 0, dp(4))
        log.addView(t, lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return t
    }

    // ---------- голос ----------

    private fun speak(t: String, force: Boolean) {
        if (ttsReady && (force || prefs.getBoolean("voice", true))) {
            val g = skin.gender
            val mi = Lang.code(this) == "mi"
            tts?.setPitch(if (mi) 1.9f else if (g == "f") 1.35f else if (g == "m") 0.6f else 1.0f)
            tts?.setSpeechRate(if (mi) 1.2f else if (g == "m") 0.9f else 1.0f)
            tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "a")
        }
    }

    private fun listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            addMsg(tr("no_mic"), false)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            addMsg(tr("no_rec"), false)
            return
        }
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also { recognizer = it }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { input.hint = tr("listening") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                input.hint = tr("hint")
                addMsg(tr("didnt_hear"), false)
            }
            override fun onResults(results: Bundle?) {
                input.hint = tr("hint")
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) send(t, true)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        rec.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Lang.sttTag(Lang.code(this@OverlayService)))
        })
    }

    // ---------- запросы к ИИ с вызовом инструментов ----------

    private fun send(q: String, byVoice: Boolean = false) {
        if (q.isBlank()) return
        val gem = prefs.getString("prov", "claude") == "gemini"
        val key = prefs.getString(if (gem) "gkey" else "key", "") ?: ""
        addMsg(q, true)
        if (key.isBlank()) {
            addMsg(tr("no_key"), false)
            return
        }
        val msgs = if (gem) gemMsgs else claudeMsgs
        val mark = msgs.length()
        if (gem) {
            msgs.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", q))))
        } else {
            msgs.put(JSONObject().put("role", "user").put("content", q))
        }
        val wait = addMsg("…", false)
        val notes = StringBuilder()
        val onTool: (String) -> Unit = { s ->
            ui.post {
                notes.append("🔧 ").append(s).append("\n")
                wait.text = notes.toString() + "…"
                scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            }
        }
        Thread {
            val reply = try {
                if (gem) agentGemini(key, onTool) else agentClaude(key, onTool)
            } catch (e: Exception) {
                lastErr = (e.message ?: "").take(160)
                null
            }
            ui.post {
                if (reply == null) {
                    while (msgs.length() > mark) msgs.remove(msgs.length() - 1)
                    wait.text = "${tr("err")} $lastErr"
                } else {
                    val foot = notes.toString().trim()
                    wait.text = if (foot.isEmpty()) reply else reply + "\n\n" + foot
                    bounce()
                    speak(reply, byVoice)
                }
                scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            }
        }.start()
    }

    private fun errText(txt: String): String = try {
        JSONObject(txt).getJSONObject("error").getString("message").take(140)
    } catch (e: Exception) {
        txt.take(140)
    }

    private fun httpJson(url: String, headers: Map<String, String>, body: JSONObject): JSONObject {
        var last = ""
        for (attempt in 0 until 3) {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.setRequestProperty("content-type", "application/json")
            for ((k, v) in headers) c.setRequestProperty(k, v)
            c.connectTimeout = 15000
            c.readTimeout = 60000
            c.doOutput = true
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream).bufferedReader().readText()
            if (code in 200..299) return JSONObject(txt)
            last = errText(txt)
            if (code != 503 && code != 429 && code != 529) break
            Thread.sleep(1500L * (attempt + 1))
        }
        throw Exception(last)
    }

    private fun agentClaude(key: String, onTool: (String) -> Unit): String {
        for (step in 0 until 6) {
            val body = JSONObject()
                .put("model", "claude-haiku-5-5")
                .put("max_tokens", 1500)
                .put("system", Lang.sysPrompt(Lang.code(this)))
                .put("tools", Tools.claudeTools())
                .put("messages", claudeMsgs)
            val resp = httpJson(
                "https://api.anthropic.com/v1/messages",
                mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
                body
            )
            val content = resp.getJSONArray("content")
            claudeMsgs.put(JSONObject().put("role", "assistant").put("content", content))
            val results = JSONArray()
            val sb = StringBuilder()
            for (i in 0 until content.length()) {
                val b = content.getJSONObject(i)
                when (b.optString("type")) {
                    "text" -> sb.append(b.getString("text"))
                    "tool_use" -> {
                        val name = b.getString("name")
                        val input = b.optJSONObject("input") ?: JSONObject()
                        onTool(name + " " + input.toString().take(80))
                        val out = Tools.run(this, name, input)
                        results.put(
                            JSONObject().put("type", "tool_result")
                                .put("tool_use_id", b.getString("id")).put("content", out)
                        )
                    }
                }
            }
            if (results.length() == 0) return sb.toString().ifBlank { "…" }
            claudeMsgs.put(JSONObject().put("role", "user").put("content", results))
        }
        return "…"
    }

    private fun agentGemini(key: String, onTool: (String) -> Unit): String {
        val model = prefs.getString("gmodel", "gemini-3.8-flash") ?: "gemini-3.8-flash"
        val sys = JSONObject().put(
            "parts",
            JSONArray().put(JSONObject().put("text", Lang.sysPrompt(Lang.code(this))))
        )
        for (step in 0 until 6) {
            val body = JSONObject()
                .put("systemInstruction", sys)
                .put("contents", gemMsgs)
                .put("tools", Tools.geminiTools())
            val resp = httpJson(
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
                mapOf("x-goog-api-key" to key),
                body
            )
            val content = resp.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
            if (!content.has("role")) content.put("role", "model")
            gemMsgs.put(content)
            val parts = content.optJSONArray("parts") ?: JSONArray()
            val responses = JSONArray()
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val p = parts.getJSONObject(i)
                if (p.has("functionCall")) {
                    val fc = p.getJSONObject("functionCall")
                    val name = fc.getString("name")
                    val args = fc.optJSONObject("args") ?: JSONObject()
                    onTool(name + " " + args.toString().take(80))
                    val out = Tools.run(this, name, args)
                    responses.put(
                        JSONObject().put(
                            "functionResponse",
                            JSONObject().put("name", name).put("response", JSONObject().put("result", out))
                        )
                    )
                } else if (p.has("text") && !p.optBoolean("thought", false)) {
                    sb.append(p.getString("text"))
                }
            }
            if (responses.length() == 0) return sb.toString().ifBlank { "…" }
            gemMsgs.put(JSONObject().put("role", "user").put("parts", responses))
        }
        return "…"
    }
}
