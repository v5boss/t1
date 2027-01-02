package com.v5boss.hoangboss

import android.graphics.*
import kotlin.math.*

/* Hiệu ứng "Mơ" của toMp4, chép đúng công thức moSoft, moSplit, moIntro, moAir trong remix.html.
   Chỉ phụ thuộc giây t nên khung xem trước và video ra giống nhau. */
class Mo {
    private var A: Bitmap? = null; private var B: Bitmap? = null
    private val p = Paint(Paint.FILTER_BITMAP_FLAG); private val q = Paint(Paint.ANTI_ALIAS_FLAG)

    /** 1,8 giây đầu: ảnh nghiêng, gợn như mặt nước, viền tách đỏ và lam, rồi đứng thẳng và nét lại */
    fun mo(g: Canvas, W: Float, H: Float, src: Bitmap, t: Float) {
        val w = src.width; val h = src.height; val fw = w.toFloat(); val fh = h.toFloat(); val e = (1 - t / VAO).pow(3); val u = w / 1080f * (if (W > H) .5625f else 1f)
        if (A?.width != w || A?.height != h) { A = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); B = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
        val ba = A!!; val bb = B!!; val a = Canvas(ba); val b = Canvas(bb)
        a.save(); a.translate(fw / 2, fh / 2); a.rotate(Math.toDegrees(-.42 * e).toFloat()); a.scale(1 - .16f * e, 1 - .16f * e); a.translate(-fw / 2 - fw * .06f * e, -fh / 2)
        for (y in -1..1) for (x in -1..1) {                                  // lật gương ra quanh ảnh nên nghiêng vẫn kín khung
            a.save(); a.translate(if (x > 0) 2 * fw else 0f, if (y > 0) 2 * fh else 0f); a.scale(if (x != 0) -1f else 1f, if (y != 0) -1f else 1f); a.drawBitmap(src, 0f, 0f, p); a.restore() }
        a.restore()
        fun gon(x: Float, ph: Float) = (sin(x * .011f + ph + t * 2.2f) + .7f * sin(x * .027f - ph * 1.7f - t * 3) + .2f * sin(x * .061f + ph * 2.3f + t * 4)) * 28 * e * u
        val st = max(1, (3 * u).roundToInt()); val s = Rect(); val d = RectF()
        b.drawBitmap(ba, 0f, 0f, null); var y = 0; while (y < h) { val z = min(h, y + st); s.set(0, y, w, z); val x = gon(y / u, .6f); d.set(x, y.toFloat(), x + w, z.toFloat()); b.drawBitmap(ba, s, d, p); y = z }
        a.drawBitmap(bb, 0f, 0f, null); var x = 0; while (x < w) { val z = min(w, x + st); s.set(x, 0, z, h); val v = gon(x / u, 2.1f); d.set(x.toFloat(), v, z.toFloat(), v + h); a.drawBitmap(bb, s, d, p); x = z }
        tach(g, ba, 16 * e * u, W, H)
    }

    /** Suốt clip: góc tối sáng như thở (chu kỳ 10 giây), khói sáng lúc 0,8 – 2,9 giây của mỗi ảnh, bụi sáng trôi */
    fun khong(g: Canvas, W: Float, H: Float, t: Float, lo: Float) {
        val u = min(W, H); val R = hypot(W, H) / 2; val th = .5f + .5f * sin(t * PI.toFloat() * 2 / 10)
        q.xfermode = null; q.color = -1; q.shader = RadialGradient(W / 2, H / 2, R, intArrayOf(0, 0, den(.42f + .14f * th)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP); g.drawRect(0f, 0f, W, H, q)
        q.xfermode = MAN; val k = (lo - .8f) / 2.1f
        if (k > 0 && k < 1) for (i in 0 until 6) {
            val a = sin(PI.toFloat() * k) * (.2f - i * .015f); val x = W * (.12f + .13f * i + .16f * k + .05f * sin(i * 2.4f + t * 1.3f)); val y = H * (.9f - .75f * k - .05f * i + .06f * sin(i * 1.9f + t)); val r = u * (.34f + .1f * sin(i * 3.1f) + .22f * k)
            q.shader = RadialGradient(x, y, r, intArrayOf(khoi(a), khoi(a * .45f), khoi(0f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP); g.drawRect(x - r, y - r, x + r, y + r, q) }
        q.shader = null; fun le(x: Float) = x - floor(x)
        for (i in 0 until 34) { val a = le(i * .618f); val b = le(i * .377f + .2f); val c = le(i * .829f + .5f)
            val x = le(a + t * (.008f + .014f * b) * (if (i % 3 != 0) 1 else -1) + .012f * sin(t * .8f + i)) * W; val y = le(b - t * (.012f + .022f * c)) * H
            q.color = Color.argb(so(.12f + .5f * (.5f + .5f * sin(t * (.9f + c) + i * 2.1f)).pow(2)), 255, 250, 240); g.drawCircle(x, y, u * (.0011f + .0024f * c * c), q) }
        q.xfermode = null
    }

    companion object {
        const val VAO = 1.8f
        private val CONG = PorterDuffXfermode(PorterDuff.Mode.ADD); private val MAN = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        private fun so(a: Float) = (a.coerceIn(0f, 1f) * 255).roundToInt()
        private fun den(a: Float) = Color.argb(so(a), 0, 0, 0)
        private fun khoi(a: Float) = Color.argb(so(a), 226, 222, 232)

        /** cộng ba kênh đỏ, lục, lam của ảnh lên khung: đỏ lệch trái, lam lệch phải d điểm · mép hở lấy lại kênh đó của ảnh chưa lệch */
        private fun tach(g: Canvas, src: Bitmap, d: Float, W: Float, H: Float) {
            val w = src.width.toFloat(); val h = src.height.toFloat(); val p = Paint(Paint.FILTER_BITMAP_FLAG); p.xfermode = CONG
            g.save(); g.clipRect(0f, 0f, W, H); g.scale(W / w, H / h); g.drawColor(Color.BLACK)
            fun kenh(m: Int, x: Float) { p.colorFilter = LightingColorFilter(m, 0)
                if (x != 0f) { g.save(); if (x < 0) g.clipRect(w + x, 0f, w, h) else g.clipRect(0f, 0f, x, h); g.drawBitmap(src, 0f, 0f, p); g.restore(); g.save(); if (x < 0) g.clipRect(0f, 0f, w + x, h) else g.clipRect(x, 0f, w, h) }
                g.drawBitmap(src, x, 0f, p); if (x != 0f) g.restore() }
            kenh(0xff0000, -d); kenh(0x00ff00, 0f); kenh(0x0000ff, d); g.restore()
        }

        /** ảnh mềm, làm sẵn một lần cho mỗi ảnh: viền tách màu rất nhẹ và quầng sáng mờ */
        fun mem(c: Bitmap) {
            val w = c.width; val h = c.height; val goc = c.copy(Bitmap.Config.ARGB_8888, false); var n = goc; var a = w; var b = h
            repeat(4) { a = max(8, a / 2); b = max(8, b / 2); val m = Bitmap.createScaledBitmap(n, a, b, true); if (n !== goc && n !== m) n.recycle(); n = m }
            val g = Canvas(c); tach(g, goc, max(1, (w / 500f).roundToInt()).toFloat(), w.toFloat(), h.toFloat())
            g.drawBitmap(n, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = MAN; alpha = (.16f * 255).roundToInt() })
            if (n !== goc) n.recycle(); goc.recycle()
        }
    }
}
