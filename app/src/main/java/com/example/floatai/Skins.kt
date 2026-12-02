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
            "file" -> cropToContent(removeBackground(decodeSampled(File(s.ref).readBytes())))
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

// ---------- удаление фона: зелёный, серо-белая «клетка» или любой однотонный фон ----------

private fun binKey(p: Int) =
    ((Color.red(p) shr 4) shl 8) or ((Color.green(p) shr 4) shl 4) or (Color.blue(p) shr 4)

private fun isGreenKey(p: Int, k: Float): Boolean {
    val r = Color.red(p)
    val g = Color.green(p)
    val b = Color.blue(p)
    return g > 80 && g > r * k && g > b * k
}

private fun isLightGray(p: Int, spread: Int, minV: Int): Boolean {
    val r = Color.red(p)
    val g = Color.green(p)
    val b = Color.blue(p)
    return (maxOf(r, g, b) - minOf(r, g, b)) < spread && minOf(r, g, b) > minV
}

private fun colorDist(a: Int, b: Int): Int =
    Math.abs(Color.red(a) - Color.red(b)) +
        Math.abs(Color.green(a) - Color.green(b)) +
        Math.abs(Color.blue(a) - Color.blue(b))

fun removeBackground(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)

    // у картинки уже есть прозрачность (PNG без фона) — оставляем как есть
    var clear = 0
    for (p in px) if (Color.alpha(p) < 250) clear++
    if (clear > w * h / 50) return src

    // пиксели по краю картинки
    val total = 2 * (w + h)
    val border = IntArray(total)
    var n = 0
    for (x in 0 until w) { border[n++] = x; border[n++] = (h - 1) * w + x }
    for (y in 0 until h) { border[n++] = y * w; border[n++] = y * w + w - 1 }

    // фон = зелёный или серо-белая «клетка» (других фонов не трогаем)
    fun isBg(p: Int, loose: Boolean): Boolean {
        if (isGreenKey(p, if (loose) 1.15f else 1.4f)) return true
        return isLightGray(p, if (loose) 26 else 16, if (loose) 150 else 175)
    }

    // заливка фона от краёв
    val bg = BooleanArray(w * h)
    val stack = IntArray(w * h)
    var sp = 0
    fun push(i: Int) {
        if (!bg[i] && isBg(px[i], false)) {
            bg[i] = true
            stack[sp++] = i
        }
    }
    for (i in border) push(i)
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
    // фон не найден или почти вся картинка «фон» — не трогаем
    if (removed < w * h / 100 || removed > w * h * 995 / 1000) return src

    var greenCnt = 0
    for (i in px.indices) if (bg[i] && isGreenKey(px[i], 1.4f)) greenCnt++
    val greenBg = greenCnt > removed / 2

    // срезаем кайму фона у края персонажа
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

    // убираем зелёный отсвет у края (для зелёного фона)
    var nearBg = bg.copyOf()
    repeat(3) {
        val nx = nearBg.copyOf()
        for (i in px.indices) {
            if (nearBg[i]) continue
            val x = i % w
            val y = i / w
            if ((x > 0 && nearBg[i - 1]) || (x < w - 1 && nearBg[i + 1]) ||
                (y > 0 && nearBg[i - w]) || (y < h - 1 && nearBg[i + w])
            ) nx[i] = true
        }
        nearBg = nx
    }

    // мягкий край: размываем прозрачность на 1 пиксель и чуть сжимаем
    val al = IntArray(w * h) { if (bg[it]) 0 else 255 }
    val out = IntArray(w * h)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val i = y * w + x
            if (bg[i] && !nearBg[i]) { out[i] = 0; continue }
            var s = 0
            var c = 0
            for (dy in -1..1) {
                val yy = y + dy
                if (yy < 0 || yy >= h) continue
                for (dx in -1..1) {
                    val xx = x + dx
                    if (xx < 0 || xx >= w) continue
                    s += al[yy * w + xx]
                    c++
                }
            }
            val a = ((s / c - 80) * 255 / 175).coerceIn(0, 255)
            if (a == 0) { out[i] = 0; continue }
            val p = px[i]
            var r = Color.red(p)
            var g = Color.green(p)
            val b = Color.blue(p)
            if (greenBg && nearBg[i] && !bg[i]) g = minOf(g, maxOf(r, b))
            out[i] = Color.argb(a, r, g, b)
        }
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

// обрезает пустые прозрачные поля вокруг персонажа
fun cropToContent(b: Bitmap): Bitmap {
    val w = b.width
    val h = b.height
    val px = IntArray(w * h)
    b.getPixels(px, 0, w, 0, 0, w, h)
    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (Color.alpha(px[y * w + x]) > 8) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
    }
    if (maxX < 0) return b
    val x0 = maxOf(0, minX - 2)
    val y0 = maxOf(0, minY - 2)
    val x1 = minOf(w - 1, maxX + 2)
    val y1 = minOf(h - 1, maxY + 2)
    if (x1 - x0 + 1 >= w && y1 - y0 + 1 >= h) return b
    return Bitmap.createBitmap(b, x0, y0, x1 - x0 + 1, y1 - y0 + 1)
}
