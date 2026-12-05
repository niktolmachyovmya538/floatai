package com.example.floatai

// Умное выделение: метки пользователя «растекаются» по картинке и останавливаются на границах цвета.
// seeds: 0 нет метки, 1 оставить, 2 убрать. Результат: 1 оставить, 2 убрать.
object Segment {
    fun run(px: IntArray, w: Int, h: Int, seeds: ByteArray): ByteArray {
        val n = w * h
        val dist = IntArray(n) { Int.MAX_VALUE }
        val label = ByteArray(n)
        var cap = n * 2 + 1024
        var hk = IntArray(cap)
        var hv = IntArray(cap)
        var size = 0

        fun push(k: Int, v: Int) {
            if (size == cap) {
                cap *= 2
                hk = hk.copyOf(cap)
                hv = hv.copyOf(cap)
            }
            var i = size++
            while (i > 0) {
                val p = (i - 1) shr 1
                if (hk[p] <= k) break
                hk[i] = hk[p]
                hv[i] = hv[p]
                i = p
            }
            hk[i] = k
            hv[i] = v
        }

        for (i in 0 until n) {
            val s = seeds[i].toInt()
            if (s == 1 || s == 2) {
                dist[i] = 0
                label[i] = s.toByte()
                push(0, i)
            }
        }

        val r = IntArray(n)
        val g = IntArray(n)
        val b = IntArray(n)
        for (i in 0 until n) {
            val p = px[i]
            r[i] = (p shr 16) and 255
            g[i] = (p shr 8) and 255
            b[i] = p and 255
        }

        while (size > 0) {
            val d = hk[0]
            val i = hv[0]
            size--
            if (size > 0) {
                val k = hk[size]
                val v = hv[size]
                var pos = 0
                while (true) {
                    var c = pos * 2 + 1
                    if (c >= size) break
                    if (c + 1 < size && hk[c + 1] < hk[c]) c++
                    if (hk[c] >= k) break
                    hk[pos] = hk[c]
                    hv[pos] = hv[c]
                    pos = c
                }
                hk[pos] = k
                hv[pos] = v
            }
            if (d > dist[i]) continue
            val x = i % w
            val y = i / w
            val lb = label[i]
            for (dir in 0 until 4) {
                val j = when (dir) {
                    0 -> if (x > 0) i - 1 else -1
                    1 -> if (x < w - 1) i + 1 else -1
                    2 -> if (y > 0) i - w else -1
                    else -> if (y < h - 1) i + w else -1
                }
                if (j < 0) continue
                val diff = Math.abs(r[i] - r[j]) + Math.abs(g[i] - g[j]) + Math.abs(b[i] - b[j])
                val nd = d + 1 + diff * diff / 32
                if (nd < dist[j]) {
                    dist[j] = nd
                    label[j] = lb
                    push(nd, j)
                }
            }
        }
        return label
    }
}
