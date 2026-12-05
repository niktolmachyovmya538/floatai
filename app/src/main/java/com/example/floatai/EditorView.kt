package com.example.floatai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

enum class Tool { HAND, ERASE, RESTORE, KEEP, REMOVE, BRUSH, ERASER, FILL, PICK }

class Snap(val a: ByteArray?, val s: ByteArray?, val m: ByteArray?, val p: IntArray?)

// Холст редактора: приближение до 80x, кисть от 1 пикселя картинки.
// Режим «вырезка»: оригинал + прозрачность + метки для ИИ. Режим «рисунок»: обычный холст.
class EditorView(ctx: Context) : View(ctx) {
    var tool = Tool.HAND
    var brush = 6
    var color = Color.BLACK
    var onPick: ((Int) -> Unit)? = null
    var onChanged: (() -> Unit)? = null

    var drawMode = false
        private set
    private var w = 0
    private var h = 0
    private var orig = IntArray(0)
    private var alpha = ByteArray(0)
    private var seeds = ByteArray(0)
    private var manual = ByteArray(0)
    private var res: Bitmap? = null
    private var seedBmp: Bitmap? = null

    private var scale = 1f
    private var tx = 0f
    private var ty = 0f
    private var fitScale = 1f

    private val undoStack = ArrayList<Snap>()
    private val redoStack = ArrayList<Snap>()

    private var stroking = false
    private var panning = false
    private var multi = false
    private var lx = 0f
    private var ly = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var lastFx = 0f
    private var lastFy = 0f
    private var curX = 0f
    private var curY = 0f
    private var showCursor = false

    private val pImg = Paint()
    private val pA = Paint()
    private val pB = Paint()
    private val pGrid = Paint()
    private val pCur = Paint(Paint.ANTI_ALIAS_FLAG)

    private val scaler = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            zoomAt(d.scaleFactor, d.focusX, d.focusY)
            return true
        }
    })

    init {
        pImg.isFilterBitmap = false
        pA.color = Color.parseColor("#CCCCCC")
        pB.color = Color.parseColor("#9A9A9A")
        pGrid.color = Color.argb(60, 255, 255, 255)
        pGrid.strokeWidth = 1f
        pCur.style = Paint.Style.STROKE
        pCur.strokeWidth = 3f
        pCur.color = Color.parseColor("#FFEB3B")
        setBackgroundColor(Color.parseColor("#2A2640"))
    }

    // ---------- запуск ----------

    fun initCrop(src: Bitmap) {
        drawMode = false
        w = src.width
        h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        orig = IntArray(w * h) { px[it] or (0xFF shl 24) }
        alpha = ByteArray(w * h) { (px[it] ushr 24).toByte() }
        seeds = ByteArray(w * h)
        manual = ByteArray(w * h)
        res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        seedBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        refreshAll()
        if (width > 0) fit()
    }

    fun initDraw(side: Int) {
        drawMode = true
        w = side
        h = side
        orig = IntArray(w * h)
        alpha = ByteArray(0)
        seeds = ByteArray(w * h)
        manual = ByteArray(w * h)
        res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        seedBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        refreshAll()
        if (width > 0) fit()
    }

    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        super.onSizeChanged(nw, nh, ow, oh)
        if (w > 0) fit()
    }

    fun fit() {
        if (w == 0 || width == 0) return
        fitScale = minOf(width.toFloat() / w, height.toFloat() / h) * 0.95f
        scale = fitScale
        tx = (width - w * scale) / 2f
        ty = (height - h * scale) / 2f
        invalidate()
    }

    fun zoomBy(f: Float) = zoomAt(f, width / 2f, height / 2f)

    private fun zoomAt(f: Float, fx: Float, fy: Float) {
        val ns = (scale * f).coerceIn(fitScale * 0.5f, 80f)
        val k = ns / scale
        tx = fx - (fx - tx) * k
        ty = fy - (fy - ty) * k
        scale = ns
        invalidate()
    }

    // ---------- данные ----------

    private fun shown(i: Int): Int =
        if (drawMode) orig[i] else ((alpha[i].toInt() and 255) shl 24) or (orig[i] and 0xFFFFFF)

    private fun seedColor(v: Int): Int = when (v) {
        1 -> Color.argb(150, 0, 255, 60)
        2 -> Color.argb(150, 255, 30, 30)
        else -> 0
    }

    private fun refreshAll() {
        val r = res ?: return
        val px = IntArray(w * h) { shown(it) }
        r.setPixels(px, 0, w, 0, 0, w, h)
        val sb = seedBmp ?: return
        val sp = IntArray(w * h) { seedColor(seeds[it].toInt()) }
        sb.setPixels(sp, 0, w, 0, 0, w, h)
        invalidate()
    }

    private fun snap(): Snap =
        if (drawMode) Snap(null, null, null, orig.copyOf()) else Snap(alpha.copyOf(), seeds.copyOf(), manual.copyOf(), null)

    private fun restore(s: Snap) {
        if (drawMode) {
            orig = s.p!!.copyOf()
        } else {
            alpha = s.a!!.copyOf()
            seeds = s.s!!.copyOf()
            manual = s.m!!.copyOf()
        }
        refreshAll()
    }

    private fun pushUndo() {
        undoStack.add(snap())
        if (undoStack.size > 12) undoStack.removeAt(0)
        redoStack.clear()
        onChanged?.invoke()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(snap())
        restore(undoStack.removeAt(undoStack.size - 1))
        onChanged?.invoke()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(snap())
        restore(redoStack.removeAt(redoStack.size - 1))
        onChanged?.invoke()
    }

    fun hasChanges() = undoStack.isNotEmpty()

    fun hasContent(): Boolean {
        if (drawMode) {
            for (v in orig) if ((v ushr 24) > 0) return true
            return false
        }
        for (v in alpha) if (v.toInt() != 0) return true
        return false
    }

    fun result(): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val px = IntArray(w * h) { shown(it) }
        b.setPixels(px, 0, w, 0, 0, w, h)
        return b
    }

    // ---------- кисть ----------

    private fun paintPixel(x: Int, y: Int) {
        val i = y * w + x
        val r = res ?: return
        when (tool) {
            Tool.ERASE -> {
                alpha[i] = 0
                manual[i] = 2
                r.setPixel(x, y, shown(i))
            }
            Tool.RESTORE -> {
                alpha[i] = 255.toByte()
                manual[i] = 1
                r.setPixel(x, y, shown(i))
            }
            Tool.KEEP -> {
                seeds[i] = 1
                seedBmp?.setPixel(x, y, seedColor(1))
            }
            Tool.REMOVE -> {
                seeds[i] = 2
                seedBmp?.setPixel(x, y, seedColor(2))
            }
            Tool.BRUSH -> {
                orig[i] = color or (0xFF shl 24)
                r.setPixel(x, y, orig[i])
            }
            Tool.ERASER -> {
                orig[i] = 0
                r.setPixel(x, y, 0)
            }
            else -> {}
        }
    }

    private fun dab(fx: Float, fy: Float) {
        val cx = Math.floor(fx.toDouble()).toInt()
        val cy = Math.floor(fy.toDouble()).toInt()
        val rr = brush / 2f
        val rad = Math.ceil(rr.toDouble()).toInt()
        for (dy in -rad..rad) {
            for (dx in -rad..rad) {
                if ((dx * dx + dy * dy).toFloat() > rr * rr) continue
                val x = cx + dx
                val y = cy + dy
                if (x < 0 || y < 0 || x >= w || y >= h) continue
                paintPixel(x, y)
            }
        }
    }

    private fun fill(x0: Int, y0: Int) {
        if (x0 < 0 || y0 < 0 || x0 >= w || y0 >= h) return
        val target = orig[y0 * w + x0]
        val nc = color or (0xFF shl 24)
        if (target == nc) return
        pushUndo()
        val stack = IntArray(w * h)
        var sp = 0
        stack[sp++] = y0 * w + x0
        orig[y0 * w + x0] = nc
        while (sp > 0) {
            val i = stack[--sp]
            val x = i % w
            val y = i / w
            if (x > 0 && orig[i - 1] == target) { orig[i - 1] = nc; stack[sp++] = i - 1 }
            if (x < w - 1 && orig[i + 1] == target) { orig[i + 1] = nc; stack[sp++] = i + 1 }
            if (y > 0 && orig[i - w] == target) { orig[i - w] = nc; stack[sp++] = i - w }
            if (y < h - 1 && orig[i + w] == target) { orig[i + w] = nc; stack[sp++] = i + w }
        }
        refreshAll()
    }

    private fun imgX(sx: Float) = (sx - tx) / scale
    private fun imgY(sy: Float) = (sy - ty) / scale

    private fun strokeStart(sx: Float, sy: Float) {
        val ix = imgX(sx)
        val iy = imgY(sy)
        when (tool) {
            Tool.PICK -> {
                val x = Math.floor(ix.toDouble()).toInt()
                val y = Math.floor(iy.toDouble()).toInt()
                if (x in 0 until w && y in 0 until h && (orig[y * w + x] ushr 24) > 0) {
                    color = orig[y * w + x] and 0xFFFFFF
                    onPick?.invoke(color)
                }
            }
            Tool.FILL -> fill(Math.floor(ix.toDouble()).toInt(), Math.floor(iy.toDouble()).toInt())
            Tool.HAND -> {}
            else -> {
                pushUndo()
                stroking = true
                lx = ix
                ly = iy
                dab(ix, iy)
                invalidate()
            }
        }
    }

    private fun strokeMove(sx: Float, sy: Float) {
        val ix = imgX(sx)
        val iy = imgY(sy)
        val dx = ix - lx
        val dy = iy - ly
        val len = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
        val steps = maxOf(1, (len / 0.5f).toInt())
        for (s in 1..steps) {
            dab(lx + dx * s / steps, ly + dy * s / steps)
        }
        lx = ix
        ly = iy
        invalidate()
    }

    private fun cancelStroke() {
        if (stroking) {
            stroking = false
            if (undoStack.isNotEmpty()) restore(undoStack.removeAt(undoStack.size - 1))
        }
    }

    // ---------- жесты ----------

    private fun focusX(e: MotionEvent): Float {
        var s = 0f
        for (i in 0 until e.pointerCount) s += e.getX(i)
        return s / e.pointerCount
    }

    private fun focusY(e: MotionEvent): Float {
        var s = 0f
        for (i in 0 until e.pointerCount) s += e.getY(i)
        return s / e.pointerCount
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaler.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                multi = false
                lastX = e.x
                lastY = e.y
                curX = e.x
                curY = e.y
                showCursor = tool != Tool.HAND
                if (tool == Tool.HAND) panning = true else strokeStart(e.x, e.y)
                invalidate()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                cancelStroke()
                multi = true
                panning = false
                showCursor = false
                lastFx = focusX(e)
                lastFy = focusY(e)
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount >= 2) {
                    val fx = focusX(e)
                    val fy = focusY(e)
                    tx += fx - lastFx
                    ty += fy - lastFy
                    lastFx = fx
                    lastFy = fy
                    invalidate()
                } else if (!multi) {
                    curX = e.x
                    curY = e.y
                    if (panning) {
                        tx += e.x - lastX
                        ty += e.y - lastY
                    } else if (stroking) {
                        strokeMove(e.x, e.y)
                    }
                    lastX = e.x
                    lastY = e.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                lastFx = focusX(e)
                lastFy = focusY(e)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                stroking = false
                panning = false
                multi = false
                showCursor = false
                invalidate()
            }
        }
        return true
    }

    // ---------- рисование на экране ----------

    override fun onDraw(c: Canvas) {
        val r = res ?: return
        val dst = RectF(tx, ty, tx + w * scale, ty + h * scale)
        c.save()
        c.clipRect(dst)
        val cell = 16f
        val c0 = Math.floor(((maxOf(dst.left, 0f) - dst.left) / cell).toDouble()).toInt()
        val c1 = Math.ceil(((minOf(dst.right, width.toFloat()) - dst.left) / cell).toDouble()).toInt()
        val r0 = Math.floor(((maxOf(dst.top, 0f) - dst.top) / cell).toDouble()).toInt()
        val r1 = Math.ceil(((minOf(dst.bottom, height.toFloat()) - dst.top) / cell).toDouble()).toInt()
        for (row in r0 until r1) {
            for (col in c0 until c1) {
                val p = if ((col + row) % 2 == 0) pA else pB
                val x = dst.left + col * cell
                val y = dst.top + row * cell
                c.drawRect(x, y, x + cell, y + cell, p)
            }
        }
        c.drawBitmap(r, null, dst, pImg)
        val sb = seedBmp
        if (!drawMode && sb != null) c.drawBitmap(sb, null, dst, pImg)
        if (scale >= 8f) {
            val x0 = maxOf(0, Math.floor(((0 - tx) / scale).toDouble()).toInt())
            val x1 = minOf(w, Math.ceil(((width - tx) / scale).toDouble()).toInt())
            val y0 = maxOf(0, Math.floor(((0 - ty) / scale).toDouble()).toInt())
            val y1 = minOf(h, Math.ceil(((height - ty) / scale).toDouble()).toInt())
            for (x in x0..x1) c.drawLine(tx + x * scale, dst.top, tx + x * scale, dst.bottom, pGrid)
            for (y in y0..y1) c.drawLine(dst.left, ty + y * scale, dst.right, ty + y * scale, pGrid)
        }
        c.restore()
        if (showCursor) {
            val ix = Math.floor(imgX(curX).toDouble()).toInt()
            val iy = Math.floor(imgY(curY).toDouble()).toInt()
            if (brush <= 1) {
                val sx = tx + ix * scale
                val sy = ty + iy * scale
                c.drawRect(sx, sy, sx + scale, sy + scale, pCur)
            } else {
                c.drawCircle(tx + (Math.floor(imgX(curX).toDouble()).toFloat() + 0.5f) * scale,
                    ty + (Math.floor(imgY(curY).toDouble()).toFloat() + 0.5f) * scale,
                    brush / 2f * scale, pCur)
            }
        }
    }

    // ---------- действия ИИ ----------

    fun clearMarks() {
        if (drawMode) return
        pushUndo()
        seeds = ByteArray(w * h)
        manual = ByteArray(w * h)
        refreshAll()
    }

    // ИИ растекается от меток «оставить» и «убрать» и решает, что в каждой части картинки
    fun applyAi(done: (String?) -> Unit) {
        if (drawMode) return
        val merged = ByteArray(w * h) { if (seeds[it].toInt() != 0) seeds[it] else manual[it] }
        var hasKeep = false
        var hasRemove = false
        for (v in merged) {
            if (v.toInt() == 1) hasKeep = true
            if (v.toInt() == 2) hasRemove = true
        }
        if (!hasKeep) {
            done("msg_need_keep")
            return
        }
        if (!hasRemove) {
            // нет меток «убрать»: считаем краями картинки фон
            for (x in 0 until w) {
                if (merged[x].toInt() == 0) merged[x] = 2
                if (merged[(h - 1) * w + x].toInt() == 0) merged[(h - 1) * w + x] = 2
            }
            for (y in 0 until h) {
                if (merged[y * w].toInt() == 0) merged[y * w] = 2
                if (merged[y * w + w - 1].toInt() == 0) merged[y * w + w - 1] = 2
            }
        }
        pushUndo()
        val src = orig
        Thread {
            val lab = Segment.run(src, w, h, merged)
            post {
                for (i in 0 until w * h) alpha[i] = if (lab[i].toInt() == 1) 255.toByte() else 0
                refreshAll()
                done(null)
            }
        }.start()
    }

    // автоматически убирает зелёный фон или серо-белую клетку
    fun autoRemove(done: (String?) -> Unit) {
        if (drawMode) return
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(orig, 0, w, 0, 0, w, h)
        Thread {
            val out = removeBackground(bmp)
            post {
                if (out === bmp) {
                    done("msg_auto_none")
                } else {
                    pushUndo()
                    val px = IntArray(w * h)
                    out.getPixels(px, 0, w, 0, 0, w, h)
                    for (i in 0 until w * h) {
                        val a = px[i] ushr 24
                        alpha[i] = a.toByte()
                        if (a > 0) orig[i] = px[i] or (0xFF shl 24)
                    }
                    refreshAll()
                    done(null)
                }
            }
        }.start()
    }

    fun smooth() {
        if (drawMode) return
        pushUndo()
        val tmp = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var s = 0
                var c = 0
                for (dy in -1..1) {
                    val yy = y + dy
                    if (yy < 0 || yy >= h) continue
                    for (dx in -1..1) {
                        val xx = x + dx
                        if (xx < 0 || xx >= w) continue
                        s += alpha[yy * w + xx].toInt() and 255
                        c++
                    }
                }
                tmp[y * w + x] = ((s / c - 64) * 255 / 191).coerceIn(0, 255)
            }
        }
        for (i in 0 until w * h) alpha[i] = tmp[i].toByte()
        refreshAll()
    }
}
