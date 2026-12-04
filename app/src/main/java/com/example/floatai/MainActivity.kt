package com.example.floatai

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var keyField: EditText
    private lateinit var gKeyField: EditText
    private lateinit var modelField: EditText
    private lateinit var chipC: TextView
    private lateinit var chipG: TextView
    private lateinit var claudeBox: LinearLayout
    private lateinit var geminiBox: LinearLayout
    private lateinit var headerAvatar: ImageView
    private val thumbs = ArrayList<ImageView>()

    private var dark = false
    private var purple = 0
    private var pageBg = 0
    private var cardBg = 0
    private var fieldBg = 0
    private var ink = 0
    private var muted = 0
    private var soft = 0
    private var line = 0
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tr(key: String) = Lang.t(this, key)

    // тема меняется только здесь, в настройках приложения
    private fun initTheme() {
        dark = prefs.getString("theme", "light") == "dark"
        purple = Color.parseColor(if (dark) "#8266FF" else "#6C4DF6")
        pageBg = Color.parseColor(if (dark) "#14121C" else "#F3F0FB")
        cardBg = Color.parseColor(if (dark) "#1F1B2E" else "#FFFFFF")
        fieldBg = Color.parseColor(if (dark) "#2A2640" else "#F3F0FB")
        ink = Color.parseColor(if (dark) "#F2EFFA" else "#1F1B2E")
        muted = Color.parseColor(if (dark) "#A39FB8" else "#6E6A80")
        soft = Color.parseColor(if (dark) "#2B2644" else "#EFEAFF")
        line = Color.parseColor(if (dark) "#3A3552" else "#D9D3EE")
    }

    private fun showTerms(first: Boolean) {
        val t = TextView(this)
        t.text = tr("terms")
        t.textSize = 13f
        t.setPadding(dp(20), dp(8), dp(20), dp(8))
        val sv = ScrollView(this)
        sv.addView(t)
        val theme = if (dark) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        val b = AlertDialog.Builder(this, theme).setTitle(tr("terms_title")).setView(sv)
        if (first) {
            b.setCancelable(false)
            b.setPositiveButton(tr("accept")) { _, _ ->
                prefs.edit().putInt("terms_v", 1).apply()
                if (!prefs.getBoolean("guide_seen", false)) {
                    prefs.edit().putBoolean("guide_seen", true).apply()
                    showGuide()
                }
            }
            b.setNegativeButton(tr("decline")) { _, _ -> finishAffinity() }
        } else {
            b.setPositiveButton(tr("ok"), null)
        }
        b.show()
    }

    private fun showGuide() {
        val t = TextView(this)
        t.text = tr("guide")
        t.textSize = 14f
        t.setPadding(dp(20), dp(8), dp(20), dp(8))
        val sv = ScrollView(this)
        sv.addView(t)
        val theme = if (dark) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        AlertDialog.Builder(this, theme)
            .setTitle(tr("guide_title"))
            .setView(sv)
            .setPositiveButton(tr("ok"), null)
            .show()
    }

    // доступ ко всем файлам нужен, чтобы помощник мог искать файлы на телефоне
    private fun askFiles() {
        if (Build.VERSION.SDK_INT >= 30) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
            )
        } else {
            requestPermissions(arrayOf("android.permission.READ_EXTERNAL_STORAGE"), 2)
        }
    }

    private fun setLang(code: String) {
        if (code == Lang.code(this)) return
        saveKey()
        prefs.edit().putString("lang", code).apply()
        recreate()
    }

    private fun setTheme(t: String) {
        if ((t == "dark") == dark) return
        saveKey()
        prefs.edit().putString("theme", t).apply()
        recreate()
    }

    private fun rounded(color: Int, r: Int, stroke: Int = 0, strokeColor: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(r).toFloat()
        if (stroke > 0) g.setStroke(dp(stroke), strokeColor)
        return g
    }

    private fun ring(on: Boolean): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(soft)
        g.setStroke(dp(if (on) 3 else 1), if (on) purple else line)
        return g
    }

    private fun lp(w: Int, h: Int, top: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(w, h)
        p.setMargins(0, dp(top), 0, 0)
        return p
    }

    private fun card(parent: LinearLayout, title: String): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(16), dp(14), dp(16), dp(16))
        c.background = rounded(cardBg, 20)
        c.elevation = dp(2).toFloat()
        val t = TextView(this)
        t.text = title
        t.textSize = 12f
        t.setTextColor(muted)
        t.typeface = Typeface.DEFAULT_BOLD
        c.addView(t, lp(WRAP, WRAP))
        parent.addView(c, lp(MATCH, WRAP, 14))
        return c
    }

    private fun primary(text: String, f: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 15f
        b.setTextColor(Color.WHITE)
        b.background = rounded(purple, 14)
        b.stateListAnimator = null
        b.setOnClickListener { f() }
        return b
    }

    private fun secondary(text: String, f: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.textSize = 14f
        b.setTextColor(purple)
        b.background = rounded(cardBg, 14, 2, purple)
        b.stateListAnimator = null
        b.setOnClickListener { f() }
        return b
    }

    private fun field(hint: String, value: String): EditText {
        val e = EditText(this)
        e.setText(value)
        e.hint = hint
        e.textSize = 14f
        e.setTextColor(ink)
        e.setHintTextColor(Color.parseColor("#A5A1B5"))
        e.setSingleLine()
        e.setPadding(dp(14), dp(12), dp(14), dp(12))
        e.background = rounded(fieldBg, 12)
        return e
    }

    private fun small(text: String, top: Int = 10): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = 12f
        t.setTextColor(muted)
        t.setPadding(0, dp(top), 0, dp(4))
        return t
    }

    private fun thumb(s: Skin): Bitmap {
        val b = loadSkinBitmap(this, s)
        val sc = 160f / maxOf(b.width, b.height)
        return Bitmap.createScaledBitmap(
            b, (b.width * sc).toInt().coerceAtLeast(1), (b.height * sc).toInt().coerceAtLeast(1), true
        )
    }

    private fun saveKey() {
        prefs.edit()
            .putString("key", keyField.text.toString().trim())
            .putString("gkey", gKeyField.text.toString().trim())
            .putString("gmodel", modelField.text.toString().trim().ifBlank { "gemini-3.8-flash" })
            .apply()
    }

    private fun styleChip(t: TextView, on: Boolean) {
        t.background = rounded(if (on) purple else soft, 12)
        t.setTextColor(if (on) Color.WHITE else purple)
    }

    private fun applyProvider() {
        val gem = prefs.getString("prov", "claude") == "gemini"
        styleChip(chipC, !gem)
        styleChip(chipG, gem)
        claudeBox.visibility = if (gem) View.GONE else View.VISIBLE
        geminiBox.visibility = if (gem) View.VISIBLE else View.GONE
    }

    private fun chip(text: String): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = 14f
        t.gravity = Gravity.CENTER
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(0, dp(12), 0, dp(12))
        return t
    }

    private fun skinRow(skins: List<Skin>, sel: Int): HorizontalScrollView {
        val sv = HorizontalScrollView(this)
        sv.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        skins.forEachIndexed { i, s ->
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.gravity = Gravity.CENTER_HORIZONTAL
            item.setPadding(dp(4), dp(8), dp(4), dp(4))
            val iv = ImageView(this)
            iv.setImageBitmap(thumb(s))
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
            iv.setPadding(dp(7), dp(7), dp(7), dp(7))
            iv.background = ring(i == sel)
            val name = TextView(this)
            name.text = s.name
            name.textSize = 11f
            name.setTextColor(ink)
            name.gravity = Gravity.CENTER
            name.maxLines = 1
            name.ellipsize = TextUtils.TruncateAt.END
            item.addView(iv, LinearLayout.LayoutParams(dp(64), dp(64)))
            val nlp = LinearLayout.LayoutParams(dp(72), WRAP)
            nlp.topMargin = dp(4)
            item.addView(name, nlp)
            item.setOnClickListener {
                prefs.edit().putInt("skin", i).apply()
                for (j in thumbs.indices) thumbs[j].background = ring(j == i)
                headerAvatar.setImageBitmap(thumb(s))
            }
            thumbs.add(iv)
            row.addView(item)
        }
        sv.addView(row)
        return sv
    }

    private fun slider(title: String, key: String, min: Int, max: Int, def: Int): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val cur = prefs.getInt(key, def).coerceIn(min, max)
        val t = small("$title: $cur ${tr("mm")}")
        t.setTextColor(ink)
        t.textSize = 13f
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = cur - min
        sb.progressTintList = ColorStateList.valueOf(purple)
        sb.thumbTintList = ColorStateList.valueOf(purple)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                val v = p + min
                t.text = "$title: $v ${tr("mm")}"
                prefs.edit().putInt(key, v).apply()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(t)
        box.addView(sb)
        return box
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("s", MODE_PRIVATE)
        initTheme()
        val skins = allSkins(this)
        val sel = prefs.getInt("skin", 0).coerceIn(0, skins.size - 1)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(28), dp(16), dp(32))

        // ----- шапка -----
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        headerAvatar = ImageView(this)
        headerAvatar.setImageBitmap(thumb(skins[sel]))
        headerAvatar.scaleType = ImageView.ScaleType.FIT_CENTER
        headerAvatar.setPadding(dp(8), dp(8), dp(8), dp(8))
        headerAvatar.background = ring(true)
        head.addView(headerAvatar, LinearLayout.LayoutParams(dp(76), dp(76)))
        val titles = LinearLayout(this)
        titles.orientation = LinearLayout.VERTICAL
        titles.setPadding(dp(14), 0, 0, 0)
        val t1 = TextView(this)
        t1.text = tr("title")
        t1.textSize = 24f
        t1.setTextColor(ink)
        t1.typeface = Typeface.DEFAULT_BOLD
        val t2 = TextView(this)
        t2.text = tr("subtitle")
        t2.textSize = 13f
        t2.setTextColor(muted)
        titles.addView(t1)
        titles.addView(t2)
        head.addView(titles, LinearLayout.LayoutParams(0, WRAP, 1f))
        root.addView(head, lp(MATCH, WRAP))

        // ----- инструкция -----
        val cGuide = card(root, tr("sec_guide"))
        cGuide.addView(primary(tr("guide_btn")) { showGuide() }, lp(MATCH, dp(48), 10))

        // ----- тема -----
        val cTheme = card(root, tr("theme"))
        val themeRow = LinearLayout(this)
        themeRow.orientation = LinearLayout.HORIZONTAL
        val chL = chip(tr("light"))
        val chD = chip(tr("dark"))
        styleChip(chL, !dark)
        styleChip(chD, dark)
        chL.setOnClickListener { setTheme("light") }
        chD.setOnClickListener { setTheme("dark") }
        val ll = LinearLayout.LayoutParams(0, WRAP, 1f)
        ll.rightMargin = dp(6)
        val dl = LinearLayout.LayoutParams(0, WRAP, 1f)
        dl.leftMargin = dp(6)
        themeRow.addView(chL, ll)
        themeRow.addView(chD, dl)
        cTheme.addView(themeRow, lp(MATCH, WRAP, 10))

        // ----- язык -----
        val cLang = card(root, tr("language"))
        val langScroll = HorizontalScrollView(this)
        langScroll.isHorizontalScrollBarEnabled = false
        val langRow = LinearLayout(this)
        langRow.orientation = LinearLayout.HORIZONTAL
        val curLang = Lang.code(this)
        for (i in Lang.codes.indices) {
            val lc = chip(Lang.names[i])
            lc.setPadding(dp(16), dp(10), dp(16), dp(10))
            styleChip(lc, Lang.codes[i] == curLang)
            val code = Lang.codes[i]
            lc.setOnClickListener { setLang(code) }
            val llp = LinearLayout.LayoutParams(WRAP, WRAP)
            llp.rightMargin = dp(8)
            langRow.addView(lc, llp)
        }
        langScroll.addView(langRow)
        cLang.addView(langScroll, lp(MATCH, WRAP, 10))

        // ----- персонаж -----
        val cPers = card(root, tr("character"))
        cPers.addView(skinRow(skins, sel), lp(MATCH, WRAP, 4))
        cPers.addView(secondary(tr("add_char")) { pickImage() }, lp(MATCH, dp(48), 10))
        cPers.addView(secondary(tr("pin_icon")) { pinIcon() }, lp(MATCH, dp(48), 8))

        // ----- какой ИИ -----
        val cAi = card(root, tr("which_ai"))
        val chips = LinearLayout(this)
        chips.orientation = LinearLayout.HORIZONTAL
        chipC = chip("Claude")
        chipG = chip("Gemini")
        chipC.setOnClickListener { prefs.edit().putString("prov", "claude").apply(); applyProvider() }
        chipG.setOnClickListener { prefs.edit().putString("prov", "gemini").apply(); applyProvider() }
        val cl = LinearLayout.LayoutParams(0, WRAP, 1f)
        cl.rightMargin = dp(6)
        val gl = LinearLayout.LayoutParams(0, WRAP, 1f)
        gl.leftMargin = dp(6)
        chips.addView(chipC, cl)
        chips.addView(chipG, gl)
        cAi.addView(chips, lp(MATCH, WRAP, 10))

        claudeBox = LinearLayout(this)
        claudeBox.orientation = LinearLayout.VERTICAL
        claudeBox.addView(small(tr("claude_key")))
        keyField = field("sk-ant-...", prefs.getString("key", "") ?: "")
        claudeBox.addView(keyField)
        cAi.addView(claudeBox)

        geminiBox = LinearLayout(this)
        geminiBox.orientation = LinearLayout.VERTICAL
        geminiBox.addView(small(tr("gem_key")))
        gKeyField = field("AQ... или AIza...", prefs.getString("gkey", "") ?: "")
        geminiBox.addView(gKeyField)
        geminiBox.addView(small(tr("gem_model")))
        modelField = field("gemini-flash-latest", prefs.getString("gmodel", "gemini-3.8-flash") ?: "")
        geminiBox.addView(modelField)
        cAi.addView(geminiBox)
        applyProvider()

        // ----- озвучка и размеры -----
        val cSet = card(root, tr("sec_set"))
        val sw = Switch(this)
        sw.text = tr("voice_all")
        sw.setTextColor(ink)
        sw.isChecked = prefs.getBoolean("voice", true)
        sw.setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("voice", c).apply() }
        cSet.addView(sw, lp(MATCH, WRAP, 8))
        cSet.addView(slider(tr("size_char"), "chsz", 15, 60, 25))
        cSet.addView(slider(tr("h_strip"), "sth", 6, 60, 10))
        cSet.addView(slider(tr("w_strip"), "stw", 3, 15, 5))
        cSet.addView(small(tr("apply_note")))

        // ----- запуск -----
        val cRun = card(root, tr("run"))
        cRun.addView(secondary(tr("b1")) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }, lp(MATCH, dp(48), 10))
        cRun.addView(secondary(tr("b2")) {
            requestPermissions(
                arrayOf("android.permission.RECORD_AUDIO", "android.permission.POST_NOTIFICATIONS"), 1
            )
        }, lp(MATCH, dp(48), 8))
        cRun.addView(secondary(tr("b_files")) { askFiles() }, lp(MATCH, dp(48), 8))
        cRun.addView(primary(tr("b3")) {
            saveKey()
            if (prefs.getInt("terms_v", 0) < 1) {
                showTerms(true)
            } else if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, tr("toast_b1"), Toast.LENGTH_LONG).show()
            } else {
                stopService(Intent(this, OverlayService::class.java))
                startForegroundService(Intent(this, OverlayService::class.java))
                Toast.makeText(this, tr("toast_ready"), Toast.LENGTH_LONG).show()
            }
        }, lp(MATCH, dp(52), 8))
        cRun.addView(secondary(tr("b_off")) {
            stopService(Intent(this, OverlayService::class.java))
        }, lp(MATCH, dp(48), 8))

        val cTerms = card(root, tr("sec_terms"))
        cTerms.addView(secondary(tr("terms_btn")) { showTerms(false) }, lp(MATCH, dp(48), 10))

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(pageBg)
        scroll.addView(root)
        setContentView(scroll)
        window.statusBarColor = pageBg
        window.navigationBarColor = pageBg
        window.decorView.setBackgroundColor(pageBg)
        window.decorView.systemUiVisibility =
            if (dark) 0 else (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)

        // инструкция показывается при первом запуске и всегда доступна кнопкой выше
        if (prefs.getInt("terms_v", 0) < 1) {
            scroll.post { showTerms(true) }
        } else if (!prefs.getBoolean("guide_seen", false)) {
            prefs.edit().putBoolean("guide_seen", true).apply()
            scroll.post { showGuide() }
        }
    }

    // ----- иконка на рабочий стол -----

    private fun iconBitmap(src: Bitmap): Bitmap {
        val size = 192
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#EFEAFF")
        c.drawRoundRect(0f, 0f, size.toFloat(), size.toFloat(), 44f, 44f, p)
        val sc = (size - 24f) / maxOf(src.width, src.height)
        val w = src.width * sc
        val h = src.height * sc
        val dst = RectF((size - w) / 2, (size - h) / 2, (size + w) / 2, (size + h) / 2)
        c.drawBitmap(src, null, dst, p)
        return out
    }

    private fun pinIcon() {
        val skins = allSkins(this)
        val s = skins[prefs.getInt("skin", 0).coerceIn(0, skins.size - 1)]
        val sm = getSystemService(ShortcutManager::class.java)
        if (sm != null && sm.isRequestPinShortcutSupported) {
            val intent = Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN)
            val info = ShortcutInfo.Builder(this, "icon_" + System.currentTimeMillis())
                .setShortLabel(tr("title"))
                .setIcon(Icon.createWithBitmap(iconBitmap(loadSkinBitmap(this, s))))
                .setIntent(intent)
                .build()
            sm.requestPinShortcut(info, null)
        } else {
            Toast.makeText(this, tr("no_shortcut"), Toast.LENGTH_LONG).show()
        }
    }

    // ----- добавление своего персонажа -----

    private fun pickImage() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "image/*"
        startActivityForResult(i, 7)
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data
        if (req == 7 && res == RESULT_OK && uri != null) askName(uri)
    }

    private fun askName(uri: Uri) {
        val et = EditText(this)
        et.hint = tr("char_name_hint")
        val g = RadioGroup(this)
        g.addView(RadioButton(this).apply { text = tr("voice_f"); id = 1 })
        g.addView(RadioButton(this).apply { text = tr("voice_m"); id = 2 })
        g.addView(RadioButton(this).apply { text = tr("voice_n"); id = 3 })
        g.check(1)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(8), dp(20), 0)
        box.addView(et)
        box.addView(g)
        AlertDialog.Builder(this)
            .setTitle(tr("dlg_title"))
            .setMessage(tr("dlg_msg"))
            .setView(box)
            .setPositiveButton(tr("add")) { _, _ ->
                val gen = when (g.checkedRadioButtonId) { 2 -> "m"; 3 -> "n"; else -> "f" }
                saveSkin(et.text.toString().trim().ifBlank { tr("my_skin") }, uri, gen)
            }
            .setNegativeButton(tr("cancel"), null)
            .show()
    }

    private fun saveSkin(name: String, uri: Uri, gender: String) {
        try {
            val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            val cut = cropToContent(removeBackground(decodeSampled(bytes)))
            val f = File(filesDir, "skin_${System.currentTimeMillis()}.png")
            f.outputStream().use { out -> cut.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val arr = JSONArray(prefs.getString("custom", "[]"))
            arr.put(JSONObject().put("name", name).put("file", f.absolutePath).put("gender", gender))
            prefs.edit().putString("custom", arr.toString()).apply()
            prefs.edit().putInt("skin", allSkins(this).size - 1).apply()
            recreate()
        } catch (e: Exception) {
            Toast.makeText(this, tr("add_fail"), Toast.LENGTH_LONG).show()
        }
    }

    override fun onPause() {
        saveKey()
        super.onPause()
    }
}
