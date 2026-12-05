package com.example.floatai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.json.JSONObject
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
            "file" -> cropToContent(fixGreen(removeBackground(decodeSampled(File(s.ref).readBytes()))))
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

// ---------- удаление фона: зелёный экран или серо-белая «клетка» ----------
// Принцип: зелёный убирается по всей картинке (в том числе «карманы» внутри персонажа),
// клетка распознаётся по узору (светлый/серый квадрат, рядом квадрат другого тона),
// поэтому светлые волосы и одежда не стираются.

private fun gdiffOf(p: Int): Int = Color.green(p) - maxOf(Color.red(p), Color.blue(p))

// убирает остатки ярко-зелёного (чистый «хромакей») на уже вырезанной картинке
fun fixGreen(b: Bitmap): Bitmap {
    val w = b.width
    val h = b.height
    val px = IntArray(w * h)
    b.getPixels(px, 0, w, 0, 0, w, h)
    var changed = false
    for (i in px.indices) {
        val p = px[i]
        if (Color.alpha(p) > 0 && Color.green(p) >= 140 && gdiffOf(p) >= 90) {
            px[i] = 0
            changed = true
        }
    }
    if (!changed) return b
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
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

    val total = 2 * (w + h)
    val border = IntArray(total)
    var n = 0
    for (x in 0 until w) { border[n++] = x; border[n++] = (h - 1) * w + x }
    for (y in 0 until h) { border[n++] = y * w; border[n++] = y * w + w - 1 }

    // 1. зелёный экран: зелёного много по краю картинки
    var gb = 0
    for (i in border) {
        val p = px[i]
        if (Color.green(p) > 100 && gdiffOf(p) > 60) gb++
    }
    if (gb * 4 >= total) return greenKey(px, w, h)

    // 2. серо-белая клетка
    return checkerKey(px, w, h, border) ?: src
}

private fun greenKey(px: IntArray, w: Int, h: Int): Bitmap {
    val out = IntArray(w * h)
    for (i in px.indices) {
        val p = px[i]
        val r = Color.red(p)
        var g = Color.green(p)
        val b = Color.blue(p)
        val gd = g - maxOf(r, b)
        val a = 1f - ((gd - 25) / 55f).coerceIn(0f, 1f)
        if (a <= 0f) {
            out[i] = 0
            continue
        }
        if (gd > 0) g = minOf(g, maxOf(r, b))
        out[i] = Color.argb((a * 255).toInt(), r, g, b)
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

private fun checkerKey(px: IntArray, w: Int, h: Int, border: IntArray): Bitmap? {
    val n = w * h
    val m = IntArray(n)
    val flat = BooleanArray(n)
    for (i in 0 until n) {
        val p = px[i]
        val r = Color.red(p)
        val g = Color.green(p)
        val b = Color.blue(p)
        m[i] = (r + g + b) / 3
        flat[i] = (maxOf(r, g, b) - minOf(r, g, b)) < 14
    }

    // два тона клетки: светлый и серый (по светлым серым пикселям на краю)
    val vals = ArrayList<Int>()
    for (i in border) {
        val p = px[i]
        if (flat[i] && minOf(Color.red(p), Color.green(p), Color.blue(p)) > 150) vals.add(m[i])
    }
    if (vals.size * 5 < border.size) return null
    vals.sort()
    var lo = vals[vals.size / 10].toFloat()
    var hi = vals[vals.size * 9 / 10].toFloat()
    var nLo = 0
    var nHi = 0
    repeat(8) {
        val mid = (lo + hi) / 2f
        var sl = 0f
        var sh = 0f
        var cl = 0
        var ch = 0
        for (v in vals) {
            if (v < mid) { sl += v; cl++ } else { sh += v; ch++ }
        }
        if (cl == 0 || ch == 0) return null
        lo = sl / cl
        hi = sh / ch
        nLo = cl
        nHi = ch
    }
    if (hi - lo < 12f || minOf(nLo, nHi) * 100 < vals.size * 15) return null
    val tol = maxOf(7f, (hi - lo) / 3f)

    // 1 = светлый тон, 2 = серый тон, 3 = переход между ними
    val cls = IntArray(n)
    for (i in 0 until n) {
        if (!flat[i]) continue
        val v = m[i].toFloat()
        cls[i] = when {
            Math.abs(v - hi) < tol -> 1
            Math.abs(v - lo) < tol -> 2
            v > lo + tol && v < hi - tol -> 3
            else -> 0
        }
    }

    // размер клетки = типичная длина квадрата на краях картинки
    val runs = ArrayList<Int>()
    fun scan(len: Int, at: (Int) -> Int) {
        var prev = 0
        var start = 0
        var zc = 0
        for (i in 0 until len) {
            var c = at(i)
            if (c == 3) c = 0
            if (c == 0) {
                zc++
                if (zc > 3) prev = 0
                continue
            }
            zc = 0
            if (prev == 0) {
                prev = c
                start = i
            } else if (c != prev) {
                runs.add(i - start)
                start = i
                prev = c
            }
        }
    }
    for (y in intArrayOf(0, 3, h - 1, h - 4)) {
        if (y in 0 until h) scan(w) { x -> cls[y * w + x] }
    }
    for (x in intArrayOf(0, 3, w - 1, w - 4)) {
        if (x in 0 until w) scan(h) { y -> cls[y * w + x] }
    }
    val good = runs.filter { it >= 3 }.sorted()
    if (good.size < 3) return null
    val c = good[good.size / 2]
    if (c < 4) return null

    // «ровные» середины квадратов (все 8 соседей того же тона)
    val ecls = IntArray(n)
    for (y in 1 until h - 1) {
        for (x in 1 until w - 1) {
            val i = y * w + x
            val k = cls[i]
            if (k != 1 && k != 2) continue
            var ok = true
            for (dy in -1..1) {
                for (dx in -1..1) {
                    if (cls[i + dy * w + dx] != k) ok = false
                }
            }
            if (ok) ecls[i] = k
        }
    }

    // пиксель — клетка, если на расстоянии квадрата и по горизонтали, и по вертикали лежит квадрат другого тона
    val mask = BooleanArray(n)
    val shifts = intArrayOf(c, -c)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val i = y * w + x
            val k = ecls[i]
            if (k == 0) continue
            val opp = 3 - k
            var hO = false
            var vO = false
            for (s in shifts) {
                for (d in -2..2) {
                    val xx = x + s + d
                    if (xx in 0 until w && ecls[y * w + xx] == opp) hO = true
                    val yy = y + s + d
                    if (yy in 0 until h && ecls[yy * w + x] == opp) vO = true
                }
            }
            if (hO && vO) mask[i] = true
        }
    }

    // добираем края квадратов и переходы между ними
    repeat(3) {
        val add = ArrayList<Int>()
        for (i in 0 until n) {
            if (mask[i] || cls[i] == 0) continue
            val x = i % w
            val y = i / w
            if ((x > 0 && mask[i - 1]) || (x < w - 1 && mask[i + 1]) ||
                (y > 0 && mask[i - w]) || (y < h - 1 && mask[i + w])
            ) add.add(i)
        }
        for (i in add) mask[i] = true
    }

    var removed = 0
    for (v in mask) if (v) removed++
    if (removed < n / 100 || removed > n * 995 / 1000) return null

    // мягкий край
    val al = IntArray(n) { if (mask[it]) 0 else 255 }
    val out = IntArray(n)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val i = y * w + x
            var s = 0
            var cnt = 0
            for (dy in -1..1) {
                val yy = y + dy
                if (yy < 0 || yy >= h) continue
                for (dx in -1..1) {
                    val xx = x + dx
                    if (xx < 0 || xx >= w) continue
                    s += al[yy * w + xx]
                    cnt++
                }
            }
            val a = ((s / cnt - 80) * 255 / 175).coerceIn(0, 255)
            out[i] = if (a == 0) 0 else Color.argb(a, Color.red(px[i]), Color.green(px[i]), Color.blue(px[i]))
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

// сохраняет нарисованного/вырезанного персонажа как новый скин и выбирает его
fun addCustomSkin(ctx: Context, name: String, bmp: Bitmap, gender: String): Boolean {
    return try {
        val f = File(ctx.filesDir, "skin_${System.currentTimeMillis()}.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val prefs = ctx.getSharedPreferences("s", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("custom", "[]"))
        arr.put(JSONObject().put("name", name).put("file", f.absolutePath).put("gender", gender))
        prefs.edit().putString("custom", arr.toString()).apply()
        prefs.edit().putInt("skin", allSkins(ctx).size - 1).apply()
        true
    } catch (e: Exception) {
        false
    }
}
