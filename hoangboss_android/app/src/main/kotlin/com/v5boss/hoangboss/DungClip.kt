package com.v5boss.hoangboss

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.media.*
import android.net.Uri
import android.opengl.*
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer
import java.nio.channels.FileChannel
import kotlin.math.*

/* toMp4 của remiX: dựng video từ bài nhạc (vạch giờ, sóng, ảnh, chữ), y như bản web nhưng dùng bộ mã hoá của Android */

data class CaiClip(val doc: Boolean = true, val ov: Int = 1, val dap: Boolean = false, val song: Boolean = false, val mau: String = "#30d158", val lat: String = "slide", val dai: Int = 30, val giay: Float = 5f, val mo: Boolean = false, val lat1: String = "slide") {
    /** kiểu chuyển đang dùng: từ 2 ảnh theo lat · 1 ảnh theo lat1 (có thêm Đứng yên), ảnh tự nối tiếp chính nó */
    fun kieu(soAnh: Int): String { val k = if (soAnh == 1) lat1 else lat; return if (k == "none" && soAnh != 1 || k !in TEN_LAT) "slide" else k }
    fun coChuyen(soAnh: Int) = soAnh >= 2 || soAnh == 1 && kieu(1) != "none"
    /** cần vẽ nhiều khung mỗi giây */
    fun dong(soAnh: Int) = ov >= 2 || dap || song || mo || coChuyen(soAnh)
    val khung get() = if (doc) 1080 to 1920 else 1920 to 1080
    val moiAnh get() = if (giay > 0) giay.coerceIn(.5f, 600f) else 5f
    fun ghi() = JSONObject().put("doc", doc).put("ov", ov).put("dap", dap).put("song", song).put("mo", mo).put("lat1", lat1).put("mau", mau).put("lat", lat).put("dai", dai).put("giay", giay.toDouble()).toString()
    companion object { fun doc(s: String?): CaiClip = runCatching { val j = JSONObject(s!!); CaiClip(j.optBoolean("doc", true), j.optInt("ov", 1), j.optBoolean("dap"), j.optBoolean("song"), j.optString("mau", "#30d158"), j.optString("lat", "slide"), j.optInt("dai", 30), j.optDouble("giay", 5.0).toFloat(), j.optBoolean("mo"), j.optString("lat1", "slide")) }.getOrDefault(CaiClip()) }
}
val MAU_CLIP = listOf("Trắng" to "#ffffff", "Đỏ" to "#ff3b30", "Cam" to "#ff9f0a", "Vàng" to "#ffd60a", "Xanh lá" to "#30d158", "Xanh ngọc" to "#40c8e0", "Xanh dương" to "#0a84ff", "Tím" to "#bf5af2")
val TEN_OV = listOf("", "Clock", "Beat1", "Beat2", "Line")
val TEN_LAT = mapOf("slide" to "Trượt", "fade" to "Mờ dần", "zoom" to "Phóng", "none" to "Đứng yên"); val LAT_SAU = mapOf("slide" to "fade", "fade" to "zoom", "zoom" to "slide"); val LAT1_SAU = mapOf("slide" to "fade", "fade" to "zoom", "zoom" to "none", "none" to "slide")

/** Vị trí ảnh trong khung video: s = phóng, cx cy = tâm (điểm ảnh của khung) */
data class DatAnh(val doc: Boolean, val s: Float, val cx: Float, val cy: Float)
class AnhNen(val b: Bitmap) { var dat: DatAnh? = null
    val nho: Bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { r -> val q = 96f / min(b.width, b.height); Canvas(r).drawBitmap(b, null, RectF((96 - b.width * q) / 2, (96 - b.height * q) / 2, (96 + b.width * q) / 2, (96 + b.height * q) / 2), Paint(Paint.FILTER_BITMAP_FLAG)) }
    fun vua(cai: CaiClip, day: Boolean): DatAnh { val (W, H) = cai.khung; val a = W.toFloat() / b.width; val c = H.toFloat() / b.height; return DatAnh(cai.doc, if (day) max(a, c) else min(a, c), W / 2f, H / 2f) }
    fun datCho(cai: CaiClip): DatAnh { val d = dat; return if (d != null && d.doc == cai.doc) d else vua(cai, true).also { dat = it } } }

/** Ảnh nền đã đặt vào khung, chỉ giữ vài tấm trong bộ nhớ */
class NenClip(val anh: List<AnhNen>, val cai: CaiClip, val w: Int, val h: Int) {
    val n get() = anh.size; private val giu = LinkedHashMap<Int, Bitmap>(8, .75f, true); private val max = max(3, (30_000_000f / (w * h * 4)).toInt())
    fun lay(i: Int): Bitmap = giu.getOrPut(i) { if (giu.size >= max) giu.remove(giu.keys.first())
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { r -> val c = Canvas(r); c.drawColor(Color.BLACK); val a = anh[i]; val d = a.datCho(cai); val k = w.toFloat() / cai.khung.first; val dw = a.b.width * d.s * k; val dh = a.b.height * d.s * k
            c.drawBitmap(a.b, null, RectF(d.cx * k - dw / 2, d.cy * k - dh / 2, d.cx * k + dw / 2, d.cy * k + dh / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)); if (cai.mo) Mo.mem(r) } }
}

const val NB = 32; private const val VONG_SONG = 1.4f; const val FPS_CLIP = 25
class Nhip(var dai: FloatArray, var dap: Float, var t: Float, var vong: List<Float>)
class DemVong { private var truoc = 0f; private var cuoi = -9f; private var tt = -1f; private val sinh = ArrayList<Float>()
    fun toi(t: Float, d: Float): List<Float> { if (t < tt) { sinh.clear(); cuoi = -9f }; tt = t; if (d - truoc > .3f && t - cuoi > .25f) { sinh.add(t); cuoi = t }; truoc = d; while (sinh.isNotEmpty() && t - sinh[0] > VONG_SONG) sinh.removeAt(0); return sinh.map { t - it } } }
/** Nhịp giả cho khung xem trước */
class NhipGia { private val lv = FloatArray(NB); private val v = DemVong()
    fun toi(t: Float): Nhip { val b = max(0f, 1 - ((t * 2) % 1) * 3).pow(2); for (i in 0 until NB) { val g = (.25f + .6f * b * (1 - i / NB.toFloat())) * (.6f + .4f * abs(sin(t * 3 + i * 1.7f))); lv[i] += (g - lv[i]) * .35f }; return Nhip(lv, b, t, v.toi(t, b)) } }

fun gioNhac(s: Double): String { if (s.isNaN() || s.isInfinite() || s < 0) return "0:00"; val n = s.toLong(); val m = n / 60; val h = m / 60; val g = (n % 60).toString().padStart(2, '0'); return if (h > 0) "$h:${(m % 60).toString().padStart(2, '0')}:$g" else "$m:$g" }

class VeClip(val cai: CaiClip, val chu: String) {
    private val W = cai.khung.first.toFloat(); private val H = cai.khung.second.toFloat(); private val u = min(W, H); private val mau = Color.parseColor(cai.mau)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private fun dam(n: Int): Typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, n, false) else Typeface.create(if (n > 700) "sans-serif-black" else "sans-serif-medium", Typeface.NORMAL)
    private val dam9 = dam(900); private val dam8 = dam(800); private val dam6 = dam(600)
    private fun a(c: Int, a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).roundToInt(), Color.red(c), Color.green(c), Color.blue(c))
    private fun bong(mo: Float, c: Int) = if (mo > 0) p.setShadowLayer(max(.1f, (mo / 2 - .5f) / .577f), 0f, 0f, c) else p.clearShadowLayer()
    private fun giua(y: Float) = y - (p.fontMetrics.ascent + p.fontMetrics.descent) / 2

    private class Dong(val co: Float, val L: List<String>)
    private val dong: Dong? = if (chu.isBlank()) null else run {
        val rong = W * .86f; val cao = H * (if (H > W) .3f else .2f); var co = if (H > W) (W * .12f).roundToInt() else (H * .14f).roundToInt(); var L = listOf<String>(); p.typeface = dam9
        fun ngat(sz: Int): List<String> { p.textSize = sz.toFloat(); val ra = ArrayList<String>(); var d = ""
            for (tu in chu.trim().split(Regex("\\s+"))) { var w = tu; while (p.measureText(w) > rong) { var i = w.length; while (i > 1 && p.measureText(w, 0, i) > rong) i--; if (d.isNotEmpty()) { ra.add(d); d = "" }; ra.add(w.substring(0, i)); w = w.substring(i); if (w.isEmpty()) break }
                val t = if (d.isEmpty()) w else "$d $w"; if (p.measureText(t) <= rong) d = t else { if (d.isNotEmpty()) ra.add(d); d = w } }
            if (d.isNotEmpty()) ra.add(d); return ra }
        while (co > 18) { L = ngat(co); if (L.size <= 4 && L.size * co * 1.18f <= cao) break; co = (co * .9f).roundToInt() }
        if (L.size > 4) L = L.take(3) + (L[3].dropLast(1) + "…"); Dong(co.toFloat(), L) }
    private val dayChu = H * (if (H > W) .9f else .94f)
    private val gioiHan = if (dong == null) H * .96f else dayChu - dong.L.size * dong.co * 1.18f - H * .02f
    private fun tamY(cao: Float) = max(cao / 2 + H * .04f, min(H / 2, gioiHan - cao / 2))

    private fun veChu(c: Canvas) { val d = dong ?: return; val lh = d.co * 1.18f; p.typeface = dam9; p.textSize = d.co; p.textAlign = Paint.Align.CENTER; p.strokeJoin = Paint.Join.ROUND
        d.L.forEachIndexed { i, t -> val y = giua(dayChu - (d.L.size - i - .5f) * lh); bong(d.co * .25f, 0xe6000000.toInt()); p.style = Paint.Style.STROKE; p.strokeWidth = max(3f, d.co * .1f); p.color = 0xd9000000.toInt(); c.drawText(t, W / 2, y, p); p.style = Paint.Style.FILL; p.color = mau; c.drawText(t, W / 2, y, p) }; bong(0f, 0) }

    private fun veGio(c: Canvas, sec: Int, tong: Double, coAnh: Boolean) {
        val nh = u * .24f; val tk = u * .05f; val bh = (u * .045f).roundToInt().toFloat(); val lb = u * .045f; val cao = nh + u * .03f + tk + u * .02f + bh + u * .02f + lb; val top = tamY(cao) - cao / 2; val le = (W * .05f).roundToInt().toFloat(); val bw = W - le * 2
        if (coAnh) bong(u * .012f, 0xd9000000.toInt()); p.style = Paint.Style.FILL; p.color = mau; p.textAlign = Paint.Align.CENTER; p.typeface = dam8; p.textSize = nh.roundToInt().toFloat(); c.drawText(gioNhac(sec.toDouble()), W / 2, giua(top + nh / 2), p)
        val day = top + nh + u * .03f + tk; var s = 0; while (s <= tong) { val x = (le + bw * (s / max(tong, 1.0)).toFloat()).roundToInt().toFloat(); val b60 = s % 60 == 0; val h = if (b60) tk else tk * .6f; p.color = a(mau, if (b60) .9f else .45f); c.drawRect(x, day - h, x + (if (b60) 4 else 2), day, p); s += 10 }
        val y = day + u * .02f; p.color = 0xff2c2c2e.toInt(); c.drawRect(le, y, le + bw, y + bh, p); s = 0
        while (s < min(sec.toDouble(), tong)) { val e = min(min(s + 30.0, sec.toDouble()), tong); p.color = if (s / 30 % 2 == 1) a(mau, .7f) else mau; val x = le + (bw * s / tong).toFloat(); c.drawRect(x, y, x + max(1f, (bw * (e - s) / tong).toFloat()), y + bh, p); s += 30 }
        p.color = a(mau, .8f); p.typeface = dam6; p.textSize = lb.roundToInt().toFloat(); val yt = y + bh + u * .02f - p.fontMetrics.ascent * .92f; p.textAlign = Paint.Align.LEFT; c.drawText("0:00", le, yt, p); p.textAlign = Paint.Align.RIGHT; c.drawText(gioNhac(tong), W - le, yt, p); bong(0f, 0)
    }
    private fun veSong(c: Canvas, f: Nhip, k: Float, coAnh: Boolean) {
        val b = f.dai; val n = NB * 2; p.color = mau; p.strokeCap = Paint.Cap.ROUND; if (coAnh) bong(u * .01f, 0xb3000000.toInt())
        when (cai.ov) {
            2 -> { val m = u * .28f; val cy = tamY(m); val le = W * .05f; val bw = (W - le * 2) / n; p.style = Paint.Style.FILL; for (i in 0 until n) { val h = max(u * .006f, b[abs(i - n / 2 + .5f).toInt()] * m); val x = le + i * bw + bw * .15f; c.drawRect(x, cy - h / 2, x + bw * .7f, cy + h / 2, p) } }
            3 -> { val q = min(1f, (gioiHan - H * .04f) / (u * .88f)); val r = u * .3f * k * q; val dai = u * .12f * q; val cy = tamY(2 * (r + dai)); p.style = Paint.Style.STROKE; p.strokeWidth = max(2f, u * .008f)
                for (i in 0 until n) { val g = (i.toFloat() / n * PI * 2 - PI / 2).toFloat(); val l = u * .008f + b[if (i < NB) i else n - 1 - i] * dai; c.drawLine(W / 2 + cos(g) * r, cy + sin(g) * r, W / 2 + cos(g) * (r + l), cy + sin(g) * (r + l), p) } }
            4 -> { val A = u * .13f; val cy = tamY(A * 2.2f); val le = W * .04f; val w = W - le * 2; p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND
                fun day(ph: Float, m: Int, lw: Float) { p.color = m; p.strokeWidth = lw; val q = Path(); for (s in 0..120) { val x = s / 120f; var y = 0f; for (j in 0 until 6) y += b[j * 5] * sin((PI * 2 * x * (j + 1) * 1.5).toFloat() + f.t * (2 + j * 1.3f) + ph); y = y / 3 * sin((PI * x).toFloat()) * A; if (s > 0) q.lineTo(le + x * w, cy + y) else q.moveTo(le, cy + y) }; c.drawPath(q, p) }
                day(2.1f, 0x8cffffff.toInt(), max(2f, u * .006f)); day(0f, mau, max(2f, u * .008f)) }
        }; p.style = Paint.Style.FILL; bong(0f, 0)
    }
    private val lopMo = if (cai.mo) Mo() else null
    private fun dat(c: Canvas, b: Bitmap, x: Float, s: Float, a: Float) { p.alpha = 255; val q = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (a * 255).roundToInt() }; c.drawBitmap(b, null, RectF(W / 2 + x - W * s / 2, H / 2 - H * s / 2, W / 2 + x + W * s / 2, H / 2 + H * s / 2), q) }
    /** Vẽ một khung hình vào vùng rộng 1080 × 1920 (hoặc ngang) */
    fun ve(c: Canvas, sec: Int, tong: Double, nen: NenClip?, f: Nhip?) {
        val d = if (cai.dap && f != null) f.dap else 0f; val k = 1 + .05f * d; val n = nen?.n ?: 0; val t = f?.t ?: sec.toFloat(); c.drawColor(Color.BLACK)
        if (n == 1 && !cai.coChuyen(1)) dat(c, nen!!.lay(0), 0f, k, 1f) else if (n > 0) { val g = cai.moiAnh; val tr = min(.5f, g / 2); val i = max(0, (t / g).toInt()); val moi = nen!!.lay(i % n); val lo = t - i * g
            if (i == 0 || lo >= tr) dat(c, moi, 0f, k, 1f) else { val cu = nen.lay((i - 1) % n); val q = lo / tr; val e = q * q * (3 - 2 * q)
                val kt = cai.kieu(n); if (kt == "fade" && n == 1) dat(c, moi, 0f, k, abs(2 * e - 1)) else if (kt == "zoom" && n == 1) dat(c, moi, 0f, (1 + .2f * sin(PI.toFloat() * q)) * k, 1f) else when (kt) { "fade" -> { dat(c, cu, 0f, k, 1f); dat(c, moi, 0f, k, e) }; "zoom" -> { dat(c, cu, 0f, k, 1f); dat(c, moi, 0f, (.6f + .4f * e) * k, e) }; else -> { dat(c, cu, -W * e, k, 1f); dat(c, moi, W * (1 - e), k, 1f) } } } }
        if (lopMo != null) { if (n > 0 && t < Mo.VAO) lopMo.mo(c, W, H, nen!!.lay(0), t); lopMo.khong(c, W, H, t, if (cai.coChuyen(n) && cai.moiAnh >= 3) t % cai.moiAnh else t) }
        p.style = Paint.Style.FILL
        if (d > .04f) { p.color = -1; p.shader = RadialGradient(W / 2, H / 2, max(W, H) * .7f, a(mau, .28f * d), a(mau, .1f * d), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, p); p.shader = null }
        if (cai.song && f != null) { p.style = Paint.Style.STROKE; p.strokeWidth = max(2f, u * .005f); for (x in f.vong) { val q = x / VONG_SONG; p.color = a(mau, .6f * (1 - q) * (1 - q)); c.drawCircle(W / 2, H / 2, u * .1f + q * hypot(W, H) * .5f, p) }; p.style = Paint.Style.FILL }
        if (dong != null) { c.save(); c.scale(k, k, W / 2, H / 2); veChu(c); c.restore() }
        if (cai.ov == 1) veGio(c, sec, tong, n > 0) else if (cai.ov >= 2 && f != null) veSong(c, f, k, n > 0)
    }
}

/** Tiếng đã giải mã, nằm trong tệp tạm nên bài dài mấy cũng không tràn bộ nhớ */
class Pcm(val tep: File, val hz: Int, val kenh: Int) {
    private val f = RandomAccessFile(tep, "r"); val khung = f.length() / 2 / kenh; val giay get() = khung.toDouble() / hz
    private val MB = 1L shl 28; private val m: List<ShortBuffer> = (0 until (f.length() + MB - 1) / MB).map { f.channel.map(FileChannel.MapMode.READ_ONLY, it * MB, min(MB, f.length() - it * MB)).order(ByteOrder.nativeOrder()).asShortBuffer() }
    fun mau(i: Long, k: Int): Short { val p = i * kenh + min(k, kenh - 1); return m[(p / (MB / 2)).toInt()].get((p % (MB / 2)).toInt()) }
    fun dong() { runCatching { f.close() }; tep.delete() }
}
class Huy : Exception("huỷ")

object DungClip {
    /** Giải mã tiếng của một tệp nhạc hay video */
    fun giaiMa(c: Context, u: Uri, dung: () -> Boolean = { false }, prog: (Float) -> Unit = {}): Pcm {
        val ex = MediaExtractor(); val tep = File.createTempFile("pcm", ".raw", c.cacheDir); var mc: MediaCodec? = null
        try {
            ex.setDataSource(c, u, null); val i = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/") } ?: error("Tệp không có tiếng")
            ex.selectTrack(i); val fm = ex.getTrackFormat(i); val dai = if (fm.containsKey(MediaFormat.KEY_DURATION)) fm.getLong(MediaFormat.KEY_DURATION) else 0L
            var hz = fm.getInteger(MediaFormat.KEY_SAMPLE_RATE); var kenh = fm.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var thuc = false
            mc = MediaCodec.createDecoderByType(fm.getString(MediaFormat.KEY_MIME)!!); mc.configure(fm, null, null, 0); mc.start()
            val inf = MediaCodec.BufferInfo(); var het = false; var xong = false
            tep.outputStream().buffered(1 shl 18).use { o -> while (!xong) {
                if (dung()) throw Huy()
                if (!het) { val b = mc.dequeueInputBuffer(5000); if (b >= 0) { val n = ex.readSampleData(mc.getInputBuffer(b)!!, 0); if (n < 0) { mc.queueInputBuffer(b, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); het = true } else { mc.queueInputBuffer(b, 0, n, ex.sampleTime, 0); ex.advance() } } }
                val r = mc.dequeueOutputBuffer(inf, 5000)
                if (r == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val f = mc.outputFormat; hz = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); kenh = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT); thuc = f.containsKey(MediaFormat.KEY_PCM_ENCODING) && f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT }
                else if (r >= 0) { if (inf.size > 0) { val b = mc.getOutputBuffer(r)!!; b.position(inf.offset); b.limit(inf.offset + inf.size); b.order(ByteOrder.nativeOrder())
                    val a = if (thuc) { val q = b.asFloatBuffer(); val s = ByteBuffer.allocate(q.remaining() * 2).order(ByteOrder.nativeOrder()); while (q.hasRemaining()) s.putShort((q.get().coerceIn(-1f, 1f) * 32767).toInt().toShort()); s.array() } else ByteArray(inf.size).also { b.get(it) }
                    o.write(a); if (dai > 0) prog((inf.presentationTimeUs.toFloat() / dai).coerceIn(0f, 1f)) }
                    mc.releaseOutputBuffer(r, false); if (inf.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) xong = true }
            } }
            if (tep.length() < 4) error("Không đọc được tiếng"); return Pcm(tep, hz, kenh)
        } catch (e: Throwable) { tep.delete(); throw e } finally { runCatching { mc?.stop() }; runCatching { mc?.release() }; ex.release() }
    }
    fun dinhSong(p: Pcm, n: Int = 120): FloatArray { val b = max(1L, p.khung / n); val r = FloatArray(n); var mx = 1e-6f; for (i in 0 until n) { var m = 0; var j = i * b; val e = min(p.khung, j + b); val buoc = max(16L, b / 4000); while (j < e) { m = max(m, abs(p.mau(j, 0).toInt())); j += buoc }; r[i] = m.toFloat(); mx = max(mx, r[i]) }; for (i in 0 until n) r[i] = sqrt(r[i] / mx); return r }

    class Fft(val n: Int) { private val lv = Integer.numberOfTrailingZeros(n); private val rev = IntArray(n) { Integer.reverse(it) ushr (32 - lv) }; private val cs = FloatArray(n / 2) { cos(2 * PI * it / n).toFloat() }; private val sn = FloatArray(n / 2) { -sin(2 * PI * it / n).toFloat() }; val re = FloatArray(n); val im = FloatArray(n)
        fun chay(x: FloatArray) { for (i in 0 until n) { re[rev[i]] = x[i]; im[rev[i]] = 0f }; var s = 2; while (s <= n) { val h = s shr 1; val st = n / s; var i = 0; while (i < n) { for (j in 0 until h) { val c = cs[j * st]; val d = sn[j * st]; val a = i + j; val b = a + h; val tr = re[b] * c - im[b] * d; val ti = re[b] * d + im[b] * c; re[b] = re[a] - tr; im[b] = im[a] - ti; re[a] += tr; im[a] += ti }; i += s }; s = s shl 1 } } }
    class PhanTich(val dai: FloatArray, val dap: FloatArray)
    /** Nghe trước cả đoạn: 32 dải tần và nhịp trầm của từng khung hình */
    fun ngheNhip(p: Pcm, dau: Long, so: Long, fps: Int, dung: () -> Boolean, prog: (Float) -> Unit): PhanTich {
        val N = 2048; val K = max(1, ceil(so.toDouble() / p.hz * fps).toInt()); val fft = Fft(N); val win = FloatArray(N); val hann = FloatArray(N) { (.5 - .5 * cos(2 * PI * it / (N - 1))).toFloat() }; val ch = min(2, p.kenh)
        val tran = min(14000.0, p.hz / 2 * .95); val ed = DoubleArray(NB + 1) { 50 * (tran / 50).pow(it.toDouble() / NB) * N / p.hz }; val raw = FloatArray(K * NB); val bass = FloatArray(K)
        for (i in 0 until K) { val st = (i.toDouble() / fps * p.hz).roundToLong() - N / 2; for (j in 0 until N) { val q = st + j; var v = 0f; if (q in 0 until so) { for (k in 0 until ch) v += p.mau(dau + q, k); v /= ch * 32768f }; win[j] = v * hann[j] }; fft.chay(win); var bs = 0f
            for (k in 0 until NB) { val a = ed[k].toInt(); val z = max(a + 1, ed[k + 1].toInt()); var m = 0f; var q = a; while (q < z && q < N / 2) { m = max(m, fft.re[q] * fft.re[q] + fft.im[q] * fft.im[q]); q++ }; raw[i * NB + k] = 10 * log10(m + 1e-12f); if (k < 6) bs += sqrt(m) }; bass[i] = bs
            if (i % 100 == 0) { if (dung()) throw Huy(); prog(i.toFloat() / K) } }
        val het = raw.copyOf().also { it.sort() }; val to = het[min(het.size - 1, (het.size * .995).toInt())]; val ra = FloatArray(K * NB); val cot = FloatArray(K)
        for (k in 0 until NB) { for (i in 0 until K) cot[i] = raw[i * NB + k]; val s = cot.copyOf().also { it.sort() }; val lo = max(s[min(K - 1, (K * .99).toInt())], to - 30) - 42; var t = 0f; for (i in 0 until K) { t = max(((cot[i] - lo) / 42).coerceIn(0f, 1f), t * .86f); ra[i * NB + k] = t } }
        val d = FloatArray(K); var ema = bass[0]; for (i in 0 until K) { d[i] = max(0f, bass[i] - ema * 1.2f); ema += (bass[i] - ema) * .08f }; val nz = d.filter { it > 0 }.sorted(); val ref = if (nz.isNotEmpty()) nz[(nz.size * .95).toInt()] else 1f; var env = 0f
        return PhanTich(ra, FloatArray(K) { env = max(env * .8f, min(1f, d[it] / ref)); env })
    }
    fun doan(cai: CaiClip, giay: Double, dau: Double): Pair<Double, Double>? = if (cai.dai > 0 && giay > cai.dai) min(max(0.0, dau), giay - cai.dai) to cai.dai.toDouble() else null

    class KetQua(val tep: File, val giay: Double)
    fun lam(c: Context, u: Uri, sanCo: Pcm?, cai: CaiClip, anh: List<AnhNen>, chu: String, batDau: Double, dung: () -> Boolean, prog: (Float, String) -> Unit): KetQua {
        fun qua() { if (dung()) throw Huy() }
        val pcm = sanCo ?: giaiMa(c, u, dung) { prog(.02f * it, "đọc tệp") }; val tam = File.createTempFile("tieng", ".m4a", c.cacheDir); val ra = File.createTempFile("clip", ".mp4", c.cacheDir); var ok = false
        try {
            val cat = doan(cai, pcm.giay, batDau); val dau = if (cat != null) (cat.first * pcm.hz).toLong() else 0L; val so = if (cat != null) min(pcm.khung - dau, (cat.second * pcm.hz).roundToLong()) else pcm.khung; val giay = so.toDouble() / pcm.hz
            val dong = cai.dong(anh.size); val fps = if (dong) FPS_CLIP else 1; val a1 = if (dong) .15f else .65f; val v0 = if (dong) .3f else .65f
            tieng(pcm, dau, so, cat != null, tam) { qua(); prog(.02f + (a1 - .02f) * it, "tiếng") }
            val pt = if (dong) ngheNhip(pcm, dau, so, fps, dung) { prog(a1 + (v0 - a1) * it, "nghe nhịp") } else null
            val (W, H) = cai.khung
            val thu = listOf(W to H, W * 2 / 3 to H * 2 / 3); var loi: Exception? = null
            for ((w, h) in thu) { try { hinh(w, h, cai, anh, chu, giay, fps, pt, tam, ra, dung) { prog(v0 + (.99f - v0) * it, "hình") }; loi = null; break } catch (e: Huy) { throw e } catch (e: Exception) { loi = e } }
            loi?.let { throw it }; ok = true; return KetQua(ra, giay)
        } finally { tam.delete(); if (!ok) ra.delete(); if (sanCo == null) pcm.dong() }
    }

    private fun tieng(p: Pcm, dau: Long, so: Long, mo: Boolean, ra: File, prog: (Float) -> Unit) {
        val giam = p.hz > 48000; val hz = if (giam) 44100 else p.hz; val ch = min(2, p.kenh); val n = if (giam) so * hz / p.hz else so; val vao = .5f * hz; val het = 2f * hz
        val mc = MediaCodec.createEncoderByType("audio/mp4a-latm"); mc.configure(MediaFormat.createAudioFormat("audio/mp4a-latm", hz, ch).apply { setInteger(MediaFormat.KEY_BIT_RATE, if (ch == 1) 128000 else 192000); setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 shl 16) }, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); mc.start()
        val mx = MediaMuxer(ra.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); var duong = -1; val inf = MediaCodec.BufferInfo(); var i = 0L; var gui = false; var lan = 0
        try { while (true) {
            if (!gui) { val b = mc.dequeueInputBuffer(5000); if (b >= 0) { val o = mc.getInputBuffer(b)!!.order(ByteOrder.nativeOrder()); o.clear(); val k = min(min(4096L, (o.capacity() / 2 / ch).toLong()), n - i).toInt()
                for (j in 0 until k) { val q = i + j; val s = dau + (if (giam) q * p.hz / hz else q); val g = if (!mo) 1f else min(1f, q / vao) * min(1f, (n - 1 - q) / het); for (x in 0 until ch) o.putShort((p.mau(s, x) * g).toInt().toShort()) }
                mc.queueInputBuffer(b, 0, k * 2 * ch, i * 1_000_000 / hz, if (i + k >= n) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0); i += k; if (i >= n) gui = true; if (lan++ % 20 == 0) prog(i.toFloat() / n) } }
            val r = mc.dequeueOutputBuffer(inf, 5000)
            if (r == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { duong = mx.addTrack(mc.outputFormat); mx.start() }
            else if (r >= 0) { if (inf.size > 0 && inf.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) mx.writeSampleData(duong, mc.getOutputBuffer(r)!!, inf); mc.releaseOutputBuffer(r, false); if (inf.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break }
        }; mx.stop() } finally { runCatching { mc.stop() }; mc.release(); runCatching { mx.release() } }
    }

    private fun hinh(w: Int, h: Int, cai: CaiClip, anh: List<AnhNen>, chu: String, giay: Double, fps: Int, pt: PhanTich?, tieng: File, ra: File, dung: () -> Boolean, prog: (Float) -> Unit) {
        val K = max(1, ceil(giay * fps).toInt()); val bit = if (fps > 1) (if (anh.isNotEmpty()) 8_000_000 else 3_000_000) else if (anh.isNotEmpty()) 6_000_000 else 400_000
        val mc = MediaCodec.createEncoderByType("video/avc"); var mat: MatGL? = null; var mx: MediaMuxer? = null; val ex = MediaExtractor(); val bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            mc.configure(MediaFormat.createVideoFormat("video/avc", w, h).apply { setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface); setInteger(MediaFormat.KEY_BIT_RATE, bit); setInteger(MediaFormat.KEY_FRAME_RATE, fps); setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, if (fps > 1) 2 else 10) }, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            mat = MatGL(mc.createInputSurface(), w, h); mc.start(); mx = MediaMuxer(ra.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            ex.setDataSource(tieng.path); ex.selectTrack(0); val fa = ex.getTrackFormat(0); var dv = -1; var da = -1; val inf = MediaCodec.BufferInfo(); val ia = MediaCodec.BufferInfo(); val ba = ByteBuffer.allocate(1 shl 16)
            fun ghiTieng(toi: Long) { while (ex.sampleTime in 0..toi) { val n = ex.readSampleData(ba, 0); if (n < 0) break; ia.set(0, n, ex.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME); mx.writeSampleData(da, ba, ia); ex.advance() } }
            fun rut(cho: Boolean): Boolean { while (true) { val r = mc.dequeueOutputBuffer(inf, if (cho) 10000 else 0)
                if (r == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!cho) return false; if (dung()) throw Huy() }
                else if (r == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { dv = mx.addTrack(mc.outputFormat); da = mx.addTrack(fa); mx.start() }
                else if (r >= 0) { if (inf.size > 0 && inf.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { ghiTieng(inf.presentationTimeUs); mx.writeSampleData(dv, mc.getOutputBuffer(r)!!, inf) }; mc.releaseOutputBuffer(r, false); if (inf.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true } } }
            val v = VeClip(cai, chu); val nen = if (anh.isEmpty()) null else NenClip(anh, cai, w, h); val cv = Canvas(bm); val k = w.toFloat() / cai.khung.first; cv.scale(k, k); val vong = DemVong(); val f = Nhip(FloatArray(NB), 0f, 0f, emptyList())
            for (i in 0 until K) { if (dung()) throw Huy(); if (pt != null) { System.arraycopy(pt.dai, i * NB, f.dai, 0, NB); f.dap = pt.dap[i]; f.t = i.toFloat() / fps; f.vong = vong.toi(f.t, f.dap) }
                v.ve(cv, i / fps, giay, nen, if (pt != null) f else null); mat.ve(bm, i * 1_000_000_000L / fps); rut(false); if (i % 5 == 0) prog(i.toFloat() / K) }
            mc.signalEndOfInputStream(); rut(true); ghiTieng(Long.MAX_VALUE); mx.stop()
        } finally { runCatching { mc.stop() }; mc.release(); mat?.dong(); runCatching { mx?.release() }; ex.release(); bm.recycle() }
    }

    /** Đưa từng khung Bitmap vào bộ mã hoá kèm đúng giờ của khung */
    private class MatGL(private val s: android.view.Surface, w: Int, h: Int) {
        private val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); private val c: EGLContext; private val m: EGLSurface; private val tex = IntArray(1); private var co = false
        init {
            val v = IntArray(2); check(EGL14.eglInitialize(d, v, 0, v, 1)); val cf = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            check(EGL14.eglChooseConfig(d, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, 0x3142, 1, EGL14.EGL_NONE), 0, cf, 0, 1, n, 0) && n[0] > 0)
            c = EGL14.eglCreateContext(d, cf[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0); m = EGL14.eglCreateWindowSurface(d, cf[0], s, intArrayOf(EGL14.EGL_NONE), 0); check(EGL14.eglMakeCurrent(d, m, m, c))
            fun sh(t: Int, q: String) = GLES20.glCreateShader(t).also { GLES20.glShaderSource(it, q); GLES20.glCompileShader(it) }
            val pr = GLES20.glCreateProgram(); GLES20.glAttachShader(pr, sh(GLES20.GL_VERTEX_SHADER, "attribute vec4 a;varying vec2 t;void main(){gl_Position=vec4(a.xy,0.,1.);t=a.zw;}")); GLES20.glAttachShader(pr, sh(GLES20.GL_FRAGMENT_SHADER, "precision mediump float;varying vec2 t;uniform sampler2D s;void main(){gl_FragColor=vec4(texture2D(s,t).rgb,1.);}")); GLES20.glLinkProgram(pr); GLES20.glUseProgram(pr)
            val b = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f)); position(0) }; val a = GLES20.glGetAttribLocation(pr, "a"); GLES20.glEnableVertexAttribArray(a); GLES20.glVertexAttribPointer(a, 4, GLES20.GL_FLOAT, false, 16, b)
            GLES20.glGenTextures(1, tex, 0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]); for ((k, x) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE)) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, x); GLES20.glViewport(0, 0, w, h)
        }
        fun ve(b: Bitmap, ns: Long) { if (co) GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, b) else { GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0); co = true }; GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4); EGLExt.eglPresentationTimeANDROID(d, m, ns); check(EGL14.eglSwapBuffers(d, m)) { "không đưa được hình" } }
        fun dong() { EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(d, m); EGL14.eglDestroyContext(d, c); EGL14.eglReleaseThread(); s.release() }
    }

    fun luuVideo(c: Context, tep: File, ten: String): Uri {
        val v = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, ten); put(MediaStore.Video.Media.MIME_TYPE, "video/mp4"); if (Build.VERSION.SDK_INT >= 29) { put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/remiX"); put(MediaStore.Video.Media.IS_PENDING, 1) } else @Suppress("DEPRECATION") put(MediaStore.Video.Media.DATA, File(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "remiX").apply { mkdirs() }, ten).path) }
        val u = c.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: error("không tạo được tệp")
        try { c.contentResolver.openOutputStream(u)!!.use { o -> tep.inputStream().use { it.copyTo(o, 1 shl 18) } } } catch (e: Exception) { c.contentResolver.delete(u, null, null); throw e }
        if (Build.VERSION.SDK_INT >= 29) c.contentResolver.update(u, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null); return u
    }
}
