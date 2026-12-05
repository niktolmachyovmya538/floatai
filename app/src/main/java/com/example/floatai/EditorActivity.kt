package com.example.floatai

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

// Редактор персонажа: вырезка из картинки (с «умным» ИИ) или рисование на холсте
class EditorActivity : Activity() {
    private lateinit var ev: EditorView
    private lateinit var sizeLabel: TextView
    private lateinit var curSwatch: View
    private var drawMode = false
    private val toolChips = HashMap<Tool, TextView>()
    private val purple = Color.parseColor("#8266FF")
    private val pageBg = Color.parseColor("#14121C")
    private val panelBg = Color.parseColor("#1F1B2E")
    private val soft = Color.parseColor("#2B2644")
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tr(key: String) = Lang.t(this, key)

    private fun rounded(color: Int, r: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(r).toFloat()
        return g
    }

    private fun chip(text: String, onClick: () -> Unit): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = 13f
        t.setTextColor(Color.WHITE)
        t.gravity = Gravity.CENTER
        t.setPadding(dp(12), dp(9), dp(12), dp(9))
        t.background = rounded(soft, 12)
        t.setOnClickListener { onClick() }
        return t
    }

    private fun addTo(row: LinearLayout, v: View) {
        val lp = LinearLayout.LayoutParams(WRAP, WRAP)
        lp.rightMargin = dp(6)
        row.addView(v, lp)
    }

    private fun scrollRow(): Pair<HorizontalScrollView, LinearLayout> {
        val sv = HorizontalScrollView(this)
        sv.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(dp(8), dp(4), dp(8), dp(4))
        sv.addView(row)
        return Pair(sv, row)
    }

    private fun selectTool(t: Tool) {
        ev.tool = t
        for ((k, v) in toolChips) v.background = rounded(if (k == t) purple else soft, 12)
    }

    private fun toolChip(row: LinearLayout, t: Tool, label: String) {
        val c = chip(label) { selectTool(t) }
        toolChips[t] = c
        addTo(row, c)
    }

    private fun msg(key: String?) {
        if (key != null) Toast.makeText(this, tr(key), Toast.LENGTH_LONG).show()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = pageBg
        window.navigationBarColor = pageBg
        drawMode = intent.getBooleanExtra("draw", false)

        ev = EditorView(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(pageBg)

        // ----- верхняя строка -----
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.setPadding(dp(12), dp(10), dp(8), dp(6))
        val title = TextView(this)
        title.text = tr(if (drawMode) "ed_draw_title" else "ed_crop_title")
        title.textSize = 17f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        top.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
        addTo(top, chip("↶") { ev.undo() })
        addTo(top, chip("↷") { ev.redo() })
        val done = chip(tr("ed_done")) { save() }
        done.background = rounded(purple, 12)
        addTo(top, done)
        root.addView(top, LinearLayout.LayoutParams(MATCH, WRAP))

        val hint = TextView(this)
        hint.text = tr(if (drawMode) "ed_hint_draw" else "ed_hint_crop")
        hint.textSize = 11f
        hint.setTextColor(Color.parseColor("#A39FB8"))
        hint.setPadding(dp(14), 0, dp(14), dp(6))
        root.addView(hint, LinearLayout.LayoutParams(MATCH, WRAP))

        root.addView(ev, LinearLayout.LayoutParams(MATCH, 0, 1f))

        // ----- инструменты -----
        val tools = scrollRow()
        toolChips.clear()
        toolChips[Tool.HAND] = chip(tr("t_hand")) { selectTool(Tool.HAND) }
        if (drawMode) {
            toolChip(tools.second, Tool.BRUSH, tr("t_brush"))
            toolChip(tools.second, Tool.ERASER, tr("t_erase"))
            toolChip(tools.second, Tool.FILL, tr("t_fill"))
            toolChip(tools.second, Tool.PICK, tr("t_pick"))
            addTo(tools.second, toolChips[Tool.HAND]!!)
        } else {
            toolChip(tools.second, Tool.KEEP, tr("t_keep"))
            toolChip(tools.second, Tool.REMOVE, tr("t_remove"))
            toolChip(tools.second, Tool.ERASE, tr("t_erase"))
            toolChip(tools.second, Tool.RESTORE, tr("t_restore"))
            addTo(tools.second, toolChips[Tool.HAND]!!)
        }
        root.addView(tools.first, LinearLayout.LayoutParams(MATCH, WRAP))

        if (!drawMode) {
            val acts = scrollRow()
            val apply = chip(tr("t_apply")) {
                Toast.makeText(this, tr("msg_thinking"), Toast.LENGTH_SHORT).show()
                ev.applyAi { msg(it) }
            }
            apply.background = rounded(purple, 12)
            addTo(acts.second, apply)
            addTo(acts.second, chip(tr("t_auto")) { ev.autoRemove { msg(it) } })
            addTo(acts.second, chip(tr("t_smooth")) { ev.smooth() })
            addTo(acts.second, chip(tr("t_clear")) { ev.clearMarks() })
            root.addView(acts.first, LinearLayout.LayoutParams(MATCH, WRAP))
        } else {
            val pal = scrollRow()
            curSwatch = View(this)
            curSwatch.background = swatchBg(ev.color)
            pal.second.addView(curSwatch, LinearLayout.LayoutParams(dp(34), dp(34)))
            val colors = intArrayOf(
                0x000000, 0xFFFFFF, 0x7F7F7F, 0xC3C3C3, 0xE53935, 0xFB8C00, 0xFDD835, 0x43A047,
                0x00ACC1, 0x1E88E5, 0x3949AB, 0x8E24AA, 0xEC407A, 0x6D4C41, 0xF5CBA7, 0xD4A373,
                0x1B5E20, 0x0D1B5E, 0xFF8A80, 0xFFE0B2
            )
            for (c in colors) {
                val s = View(this)
                s.background = swatchBg(c)
                s.setOnClickListener { setColor(c) }
                val lp = LinearLayout.LayoutParams(dp(30), dp(30))
                lp.leftMargin = dp(8)
                pal.second.addView(s, lp)
            }
            val custom = chip(tr("t_color")) { pickColor() }
            val clp = LinearLayout.LayoutParams(WRAP, WRAP)
            clp.leftMargin = dp(10)
            pal.second.addView(custom, clp)
            root.addView(pal.first, LinearLayout.LayoutParams(MATCH, WRAP))
        }

        // ----- толщина и масштаб -----
        val sizeRow = LinearLayout(this)
        sizeRow.orientation = LinearLayout.HORIZONTAL
        sizeRow.gravity = Gravity.CENTER_VERTICAL
        sizeRow.setPadding(dp(12), dp(4), dp(8), dp(10))
        sizeLabel = TextView(this)
        sizeLabel.setTextColor(Color.WHITE)
        sizeLabel.textSize = 12f
        sizeRow.addView(sizeLabel, LinearLayout.LayoutParams(dp(92), WRAP))
        val sb = SeekBar(this)
        sb.max = 99
        sb.progress = ev.brush - 1
        sb.progressTintList = android.content.res.ColorStateList.valueOf(purple)
        sb.thumbTintList = android.content.res.ColorStateList.valueOf(purple)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                ev.brush = p + 1
                updateSizeLabel()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        sizeRow.addView(sb, LinearLayout.LayoutParams(0, WRAP, 1f))
        addTo(sizeRow, chip("−") { ev.zoomBy(0.7f) })
        addTo(sizeRow, chip("⤢") { ev.fit() })
        addTo(sizeRow, chip("+") { ev.zoomBy(1.4f) })
        root.addView(sizeRow, LinearLayout.LayoutParams(MATCH, WRAP))
        updateSizeLabel()

        setContentView(root)

        // ----- загрузка -----
        if (drawMode) {
            ev.initDraw(intent.getIntExtra("size", 128))
            selectTool(Tool.BRUSH)
        } else {
            try {
                val uri = intent.data!!
                val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                var bmp = decodeSampled(bytes)
                val m = maxOf(bmp.width, bmp.height)
                if (m > 1000) {
                    val sc = 1000f / m
                    bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * sc).toInt(), (bmp.height * sc).toInt(), true)
                }
                ev.initCrop(bmp)
                selectTool(Tool.KEEP)
            } catch (e: Exception) {
                Toast.makeText(this, tr("add_fail"), Toast.LENGTH_LONG).show()
                finish()
            }
        }
        ev.onPick = { c -> runOnUiThread { setColor(c) } }
    }

    private fun swatchBg(c: Int): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(c or (0xFF shl 24))
        g.setStroke(dp(2), Color.WHITE)
        return g
    }

    private fun setColor(c: Int) {
        ev.color = c
        curSwatch.background = swatchBg(c)
        if (ev.tool != Tool.BRUSH && ev.tool != Tool.FILL) selectTool(Tool.BRUSH)
    }

    private fun updateSizeLabel() {
        sizeLabel.text = tr("t_size") + ": " + ev.brush + " px"
    }

    private fun pickColor() {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(10), dp(20), 0)
        val prev = View(this)
        val vals = intArrayOf(Color.red(ev.color), Color.green(ev.color), Color.blue(ev.color))
        fun upd() { prev.setBackgroundColor(Color.rgb(vals[0], vals[1], vals[2])) }
        upd()
        box.addView(prev, LinearLayout.LayoutParams(MATCH, dp(40)))
        for (k in 0 until 3) {
            val s = SeekBar(this)
            s.max = 255
            s.progress = vals[k]
            s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) {
                    vals[k] = p
                    upd()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
            box.addView(s, LinearLayout.LayoutParams(MATCH, WRAP))
        }
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tr("t_color"))
            .setView(box)
            .setPositiveButton(tr("ok")) { _, _ -> setColor(Color.rgb(vals[0], vals[1], vals[2])) }
            .setNegativeButton(tr("cancel"), null)
            .show()
    }

    // ----- сохранение -----

    private fun save() {
        if (!ev.hasContent()) {
            msg("msg_empty")
            return
        }
        var bmp = cropToContent(ev.result())
        val m = maxOf(bmp.width, bmp.height)
        if (m > 900) {
            val sc = 900f / m
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * sc).toInt().coerceAtLeast(1), (bmp.height * sc).toInt().coerceAtLeast(1), true)
        }
        val finalBmp = bmp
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
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tr("dlg_title"))
            .setView(box)
            .setPositiveButton(tr("add")) { _, _ ->
                val gen = when (g.checkedRadioButtonId) { 2 -> "m"; 3 -> "n"; else -> "f" }
                val name = et.text.toString().trim().ifBlank { tr("my_skin") }
                if (addCustomSkin(this, name, finalBmp, gen)) {
                    setResult(RESULT_OK)
                    finish()
                } else {
                    msg("add_fail")
                }
            }
            .setNegativeButton(tr("cancel"), null)
            .show()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (!ev.hasChanges()) {
            super.onBackPressed()
            return
        }
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tr("ed_exit"))
            .setPositiveButton(tr("yes")) { _, _ -> finish() }
            .setNegativeButton(tr("no"), null)
            .show()
    }
}
