package com.example.floatai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.json.JSONArray
import java.io.File

// kind: "asset" (картинка внутри приложения), "piano" (рисуется кодом), "file" (добавлена пользователем)
// gender: "f" женский голос, "m" мужской, "n" обычный
class Skin(val name: String, val kind: String, val ref: String, val gender: String = "n")

fun allSkins(ctx: Context): List<Skin> {
    val list = mutableListOf(
        Skin("Качок", "asset", "skins/bodybuilder.png", "m"),
        Skin("Пауэр", "asset", "skins/power.png", "f"),
        Skin("Макима", "asset", "skins/makima.png", "f"),
        Skin("Маомао", "asset", "skins/maomao.png", "f"),
        Skin("Аля", "asset", "skins/alya.png", "f"),
        Skin("Пианино", "piano", "", "n")
    )
    val raw = ctx.getSharedPreferences("s", Context.MODE_PRIVATE).getString("custom", "[]") ?: "[]"
    val arr = JSONArray(raw)
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(Skin(o.getString("name"), "file", o.getString("file"), o.optString("gender", "n")))
    }
    return list
}

fun loadSkinBitmap(ctx: Context, s: Skin): Bitmap {
    return try {
        when (s.kind) {
            "asset" -> decodeSampled(ctx.assets.open(s.ref).use { it.readBytes() })
            "file" -> decodeSampled(File(s.ref).readBytes())
            else -> pianoBitmap()
        }
    } catch (e: Exception) {
        pianoBitmap()
    }
}

fun decodeSampled(bytes: ByteArray): Bitmap {
    val o = BitmapFactory.Options()
    o.inJustDecodeBounds = true
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
    var s = 1
    while (o.outWidth / s > 900) s *= 2
    val o2 = BitmapFactory.Options()
    o2.inSampleSize = s
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o2)
}

fun pianoBitmap(): Bitmap {
    val w = 520
    val h = 300
    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = Color.parseColor("#2B2B33")
    c.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 24f, 24f, p)
    p.color = Color.WHITE
    p.textSize = 54f
    c.drawText("♪ ♫ ♪", 30f, 70f, p)
    val keys = 10
    val kw = (w - 40f) / keys
    for (i in 0 until keys) {
        c.drawRoundRect(20f + i * kw + 2f, 90f, 20f + (i + 1) * kw - 2f, h - 20f, 8f, 8f, p)
    }
    p.color = Color.BLACK
    for (i in 0 until keys - 1) {
        if (i % 7 != 2 && i % 7 != 6) {
            val x = 20f + (i + 1) * kw
            c.drawRoundRect(x - kw * 0.3f, 90f, x + kw * 0.3f, 190f, 6f, 6f, p)
        }
    }
    return b
}

// цвет скина = средний цвет непрозрачных пикселей картинки
fun skinColor(b: Bitmap): Int {
    val s = Bitmap.createScaledBitmap(b, 24, 24, true)
    var r = 0L
    var g = 0L
    var bl = 0L
    var n = 0
    for (y in 0 until 24) {
        for (x in 0 until 24) {
            val p = s.getPixel(x, y)
            if (Color.alpha(p) > 128) {
                r += Color.red(p)
                g += Color.green(p)
                bl += Color.blue(p)
                n++
            }
        }
    }
    if (n == 0) return Color.parseColor("#7B3FE4")
    val px = Color.rgb((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
    val hsv = FloatArray(3)
    Color.colorToHSV(px, hsv)
    if (hsv[1] > 0.1f) hsv[1] = maxOf(hsv[1], 0.35f)
    hsv[2] = minOf(hsv[2], 0.7f)
    return Color.HSVToColor(hsv)
}

// ---------- удаление фона: зелёный или серо-белая «клетка» ----------

private fun isBg(p: Int, loose: Boolean): Boolean {
    val r = Color.red(p)
    val g = Color.green(p)
    val b = Color.blue(p)
    val mx = maxOf(r, g, b)
    val mn = minOf(r, g, b)
    val k = if (loose) 1.15f else 1.4f
    val green = g > 90 && g > r * k && g > b * k
    val gray = (mx - mn) < (if (loose) 26 else 16) && mn > (if (loose) 150 else 175)
    return green || gray
}

fun removeBackground(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)

    // у картинки уже есть прозрачность (PNG без фона) — оставляем как есть
    var clear = 0
    for (p in px) if (Color.alpha(p) < 250) clear++
    if (clear > w * h / 50) return src

    val bg = BooleanArray(w * h)
    val stack = IntArray(w * h)
    var sp = 0
    fun push(i: Int) {
        if (!bg[i] && isBg(px[i], false)) {
            bg[i] = true
            stack[sp++] = i
        }
    }
    for (x in 0 until w) { push(x); push((h - 1) * w + x) }
    for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
    while (sp > 0) {
        val i = stack[--sp]
        val x = i % w
        val y = i / w
        if (x > 0) push(i - 1)
        if (x < w - 1) push(i + 1)
        if (y > 0) push(i - w)
        if (y < h - 1) push(i + w)
    }

    var removed = 0
    for (v in bg) if (v) removed++
    // фон не найден или картинка почти вся «фон» — не трогаем
    if (removed < w * h / 100 || removed > w * h * 9 / 10) return src

    // срезаем 2 пикселя зелёной/серой каймы по краю персонажа
    repeat(2) {
        val edge = ArrayList<Int>()
        for (i in px.indices) {
            if (bg[i]) continue
            val x = i % w
            val y = i / w
            val near = (x > 0 && bg[i - 1]) || (x < w - 1 && bg[i + 1]) ||
                (y > 0 && bg[i - w]) || (y < h - 1 && bg[i + w])
            if (near && isBg(px[i], true)) edge.add(i)
        }
        for (i in edge) bg[i] = true
    }

    for (i in px.indices) if (bg[i]) px[i] = 0
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}
