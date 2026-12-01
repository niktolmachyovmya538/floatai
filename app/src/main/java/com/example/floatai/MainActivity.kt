package com.example.floatai

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var keyField: EditText
    private lateinit var gKeyField: EditText
    private lateinit var modelField: EditText

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun saveKey() {
        prefs.edit()
            .putString("key", keyField.text.toString().trim())
            .putString("gkey", gKeyField.text.toString().trim())
            .putString("gmodel", modelField.text.toString().trim().ifBlank { "gemini-3.8-flash" })
            .apply()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("s", MODE_PRIVATE)
        val p = dp(20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, p * 2, p, p)
        }

        fun label(t: String) = TextView(this).apply {
            text = t
            textSize = 16f
            setPadding(0, dp(16), 0, dp(6))
        }

        fun btn(t: String, f: () -> Unit) = Button(this).apply {
            text = t
            isAllCaps = false
            setOnClickListener { f() }
        }

        root.addView(TextView(this).apply { text = "ИИ-помощник"; textSize = 26f })

        root.addView(label("Ключ API Anthropic"))
        keyField = EditText(this).apply {
            setText(prefs.getString("key", ""))
            hint = "sk-ant-..."
            setSingleLine()
        }
        root.addView(keyField)

        root.addView(label("Какой ИИ отвечает"))
        val provGroup = RadioGroup(this)
        provGroup.addView(RadioButton(this).apply { text = "Claude (ключ Anthropic)"; id = 101 })
        provGroup.addView(RadioButton(this).apply { text = "Gemini (ключ Google AI Studio)"; id = 102 })
        provGroup.check(if (prefs.getString("prov", "claude") == "gemini") 102 else 101)
        provGroup.setOnCheckedChangeListener { _, c ->
            prefs.edit().putString("prov", if (c == 102) "gemini" else "claude").apply()
        }
        root.addView(provGroup)

        root.addView(label("Ключ Gemini (aistudio.google.com/apikey)"))
        gKeyField = EditText(this).apply {
            setText(prefs.getString("gkey", ""))
            hint = "AIza..."
            setSingleLine()
        }
        root.addView(gKeyField)
        root.addView(label("Модель Gemini (при ошибке смените название)"))
        modelField = EditText(this).apply {
            setText(prefs.getString("gmodel", "gemini-3.8-flash"))
            setSingleLine()
        }
        root.addView(modelField)

        root.addView(label("Персонаж (скин)"))
        val skins = allSkins(this)
        val group = RadioGroup(this)
        skins.forEachIndexed { i, s ->
            group.addView(RadioButton(this).apply { text = s.name; id = i + 1 })
        }
        group.check(prefs.getInt("skin", 0).coerceIn(0, skins.size - 1) + 1)
        group.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putInt("skin", checked - 1).apply()
        }
        root.addView(group)
        root.addView(btn("+ Добавить своего персонажа (картинка)") { pickImage() })

        root.addView(Switch(this).apply {
            text = "Озвучивать все ответы"
            isChecked = prefs.getBoolean("voice", true)
            setOnCheckedChangeListener { _, c -> prefs.edit().putBoolean("voice", c).apply() }
        })

        root.addView(label("Размеры"))
        root.addView(slider("Размер персонажа", "chsz", 15, 60, 25))
        root.addView(slider("Высота шторки", "sth", 6, 60, 10))
        root.addView(slider("Ширина шторки", "stw", 3, 15, 5))
        root.addView(TextView(this).apply { text = "Размеры применятся после кнопки «3. Включить помощника»"; textSize = 12f })

        root.addView(label("Запуск"))
        root.addView(btn("1. Разрешить поверх других приложений") {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        })
        root.addView(btn("2. Разрешить микрофон и уведомления") {
            requestPermissions(
                arrayOf("android.permission.RECORD_AUDIO", "android.permission.POST_NOTIFICATIONS"), 1
            )
        })
        root.addView(btn("3. Включить помощника") {
            saveKey()
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Сначала нажмите кнопку 1", Toast.LENGTH_LONG).show()
            } else {
                stopService(Intent(this, OverlayService::class.java))
                startForegroundService(Intent(this, OverlayService::class.java))
                Toast.makeText(this, "Готово! Тяните полосу у края экрана", Toast.LENGTH_LONG).show()
            }
        })
        root.addView(btn("Выключить помощника") {
            stopService(Intent(this, OverlayService::class.java))
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun slider(title: String, key: String, min: Int, max: Int, def: Int): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val cur = prefs.getInt(key, def).coerceIn(min, max)
        val t = TextView(this)
        t.text = "$title: $cur мм"
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = cur - min
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                val v = p + min
                t.text = "$title: $v мм"
                prefs.edit().putInt(key, v).apply()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(t)
        box.addView(sb)
        return box
    }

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
        et.hint = "Имя персонажа"
        val g = RadioGroup(this)
        g.addView(RadioButton(this).apply { text = "Голос: женский"; id = 1 })
        g.addView(RadioButton(this).apply { text = "Голос: мужской"; id = 2 })
        g.addView(RadioButton(this).apply { text = "Голос: обычный"; id = 3 })
        g.check(1)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(8), dp(20), 0)
        box.addView(et)
        box.addView(g)
        AlertDialog.Builder(this)
            .setTitle("Название скина")
            .setMessage("Фон уберётся сам, если он зелёный или серо-белая «клетка» (или у PNG уже есть прозрачность).")
            .setView(box)
            .setPositiveButton("Добавить") { _, _ ->
                val gen = when (g.checkedRadioButtonId) { 2 -> "m"; 3 -> "n"; else -> "f" }
                saveSkin(et.text.toString().trim().ifBlank { "Мой скин" }, uri, gen)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun saveSkin(name: String, uri: Uri, gender: String) {
        try {
            val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            val cut = removeBackground(decodeSampled(bytes))
            val f = File(filesDir, "skin_${System.currentTimeMillis()}.png")
            f.outputStream().use { out -> cut.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val arr = JSONArray(prefs.getString("custom", "[]"))
            arr.put(JSONObject().put("name", name).put("file", f.absolutePath).put("gender", gender))
            prefs.edit().putString("custom", arr.toString()).apply()
            prefs.edit().putInt("skin", allSkins(this).size - 1).apply()
            recreate()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось добавить картинку", Toast.LENGTH_LONG).show()
        }
    }

    override fun onPause() {
        saveKey()
        super.onPause()
    }
}
