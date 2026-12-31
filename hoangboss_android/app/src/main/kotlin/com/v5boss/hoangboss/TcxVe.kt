package com.v5boss.hoangboss

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextUtils
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.core.content.res.ResourcesCompat
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

val V5chu = FontFamily(Font(R.font.v5chu_400, FontWeight.W400), Font(R.font.v5chu_600, FontWeight.W600))
/** một chỗ bấm được trên khu 1, khu 2 */
class Cho(val z: String, val o: Rect, val i: Int = -1)

/** bút vẽ bảng TCX, dùng chung cho màn hình và ảnh chụp gửi khách nên hai bên luôn giống nhau · mọi số đo là điểm của trang web */
class But(ctx: Context) {
    private val thuong: Typeface = ResourcesCompat.getFont(ctx, R.font.v5chu_400)!!; private val dam: Typeface = ResourcesCompat.getFont(ctx, R.font.v5chu_600)!!
    private val chuP = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { fontFeatureSettings = "tnum" }
    private val to = Paint(Paint.ANTI_ALIAS_FLAG); private val net = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    companion object { private val nhoMau = HashMap<String, Int>(); fun m(s: String): Int = nhoMau.getOrPut(s) { val h = s.removePrefix("#"); val n = h.toLong(16); if (h.length == 8) ((n and 0xff) shl 24 or (n shr 8)).toInt() else (0xff000000 or n).toInt() } }

    fun rong(t: String, co: Float = 14f, d: Boolean = false): Float { chuP.typeface = if (d) dam else thuong; chuP.textSize = co * 1.01f; return chuP.measureText(t) }
    fun nen(c: Canvas, x: Float, y: Float, w: Float, h: Float, mau: String, bo: Float = 0f) { to.shader = null; to.color = m(mau); if (bo > 0) c.drawRoundRect(x, y, x + w, y + h, bo, bo, to) else c.drawRect(x, y, x + w, y + h, to) }
    fun doc(c: Canvas, x: Float, y: Float, w: Float, h: Float, a: String, b: String) { to.shader = LinearGradient(0f, y, 0f, y + h, m(a), m(b), Shader.TileMode.CLAMP); to.color = -1; c.drawRect(x, y, x + w, y + h, to); to.shader = null }
    fun cham(c: Canvas, x: Float, y: Float, r: Float, mau: String) { to.shader = null; to.color = m(mau); c.drawCircle(x, y, r, to) }
    fun vien(c: Canvas, x: Float, y: Float, w: Float, h: Float, mau: String, day: Float = 1f, bo: Float = 0f) { net.pathEffect = null; net.color = m(mau); net.strokeWidth = day; if (bo > 0) c.drawRoundRect(x, y, x + w, y + h, bo, bo, net) else c.drawRect(x, y, x + w, y + h, net) }
    fun duong(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, mau: String, day: Float, dut: Boolean) { net.pathEffect = if (dut) DashPathEffect(floatArrayOf(max(2f, day * 3), max(2f, day * 3)), 0f) else null; net.color = m(mau); net.strokeWidth = day; c.drawLine(x0, y0, x1, y1, net); net.pathEffect = null }
    fun duongPath(c: Canvas, p: Path, mau: String, day: Float) { net.pathEffect = null; net.strokeCap = Paint.Cap.ROUND; net.strokeJoin = Paint.Join.ROUND; net.color = m(mau); net.strokeWidth = day; c.drawPath(p, net); net.strokeCap = Paint.Cap.BUTT }
    /** can: 0 giữa · -1 trái · 1 phải · dài quá thì … ở cuối */
    fun chu(c: Canvas, t0: String, x: Float, y: Float, w: Float, h: Float, mau: String, can: Int = 0, co: Float = 14f, d: Boolean = false, le: Float = 2f, cat: Boolean = true) {
        if (t0.isEmpty() || w <= 2 * le) return; chuP.typeface = if (d) dam else thuong; chuP.textSize = co * 1.01f; chuP.color = m(mau); var t = t0; var r = chuP.measureText(t)
        if (cat && r > w - 2 * le + 1f) { t = TextUtils.ellipsize(t0, chuP, w - 2 * le, TextUtils.TruncateAt.END).toString(); r = chuP.measureText(t) }
        val f = chuP.fontMetrics; val by = y + (h - (f.descent - f.ascent)) / 2 - f.ascent; c.drawText(t, when (can) { -1 -> x + le; 1 -> x + w - le - r; else -> x + (w - r) / 2 }, by, chuP)
    }
}

/** bề ngang trang và các cột, tính như bản web trên điện thoại: cột bó sát chữ dài nhất, thiếu chỗ thì cả trang nhỏ lại cho đủ */
class Kho16(val W: Float, val k: FloatArray, val c: Map<String, Float>) {      // k: b c d e a f g h
    val x0 = 6f; val rong1 = k[0] + k[1] + k[2] + k[3] + k[4]; val rong2 = k[5] + k[6] + k[7]; val f = W / 466f
    val phaiG: Float get() { var x = x0; for ((q, w) in c) { x += w; if (q == "G") return x }; return x0 + rong1 - k[4] }
    fun cotTai(x: Float): Int { var a = x0; var i = 0; for ((_, w) in c) { a += w; if (x < a) return i; i++ }; return i - 1 }
    fun oCot(q: String): Pair<Float, Float> { var a = x0; for ((n, w) in c) { if (n == q) return a to w; a += w }; return a to 0f }
    companion object {
        val GOC_K = floatArrayOf(56f, 39f, 83f, 90f, 24f, 48f, 43f, 84f)
        fun chuHen(so: SoKhach, r: Khach): String { val d = so.doc(r.H) ?: return r.H; return if (d == so.NAY) "đến hẹn" else Lich.ng(d) }
        fun tinh(b: But, t: Tcx, w: Float, h: Float): Kho16 { val so = t.so
            val k = GOC_K.copyOf(); fun nong(i: Int, s: String, them: Float = 0f) { if (s.isNotEmpty()) k[i] = max(k[i], ceil(b.rong(s) + 6 + them)) }
            so.R(so.chon)?.let { r -> nong(2, tien(r.E)); so.hangTuan(r).forEach { q -> nong(1, q.nhan); nong(2, q.tien); nong(2, q.chuMui, 18f); if (q.lop != "gop") nong(3, q.cuoi, if (q.lop == "no denH" || q.lop == "thieu") 10f else 0f) }; so.dayKhu2(r).forEach { nong(7, tien(it.E)); nong(7, tien(so.lai(it))) } }
            val cot = LinkedHashMap<String, Float>(); t.cot().forEach { cot[it] = when (it) { "D" -> 30f; "E" -> 40f; "F" -> 44f; "G" -> 28f; "H" -> 56f; "B" -> 44f; else -> 88f } }
            so.H.forEach { r -> for (q in cot.keys) { val s = when (q) { "D" -> r.D.ifEmpty { "Tên khách" }; "E" -> tien(r.E); "F" -> Lich.ng(r.F); "G" -> "${so.G(r) ?: ""}"; "H" -> chuHen(so, r); "B" -> Lich.ng(r.B); else -> "" }; if (s.isEmpty()) continue; cot[q] = max(cot[q]!!, min(if (q == "H") 112f else 170f, ceil(b.rong(s, if (q == "H" && s == "đến hẹn") 13f else 14f)) + 4 + if (q == "H") 11 else 3)) } }
            val ti = w / h; val dich = ceil(max(466f, (if (ti > 1) 560f else 760f) * ti)); val W = max(dich, max(k.sum(), cot.values.sum()) + 12)
            return Kho16(W, chia(k, W - 12), chiaDeu(cot, W - 12)) }
        private fun chia(o: FloatArray, tong: Float): FloatArray { val s = o.sum(); var x = 0f; var y = 0; return FloatArray(o.size) { x += o[it]; val z = Math.round(x * tong / s); (z - y).toFloat().also { _ -> y = z } } }
        private fun chiaDeu(o: LinkedHashMap<String, Float>, tong: Float): Map<String, Float> { val l = o.keys.filter { it != "D" }.ifEmpty { o.keys.toList() }; val s = o.values.sum(); val du = tong - s; val n = l.size; val r = LinkedHashMap(o); l.forEachIndexed { i, q -> r[q] = r[q]!! + floor((i + 1) * du / n) - floor(i * du / n) }; return r }
    }
}

/** vẽ các khu · cho != null thì ghi lại chỗ bấm */
class VeTcx(val b: But, val so: SoKhach) {
    private val KE = "#A6D5AE"
    private fun o(c: Canvas, x: Float, y: Float, w: Float, t: String, mau: String, ke: String = KE, phai: Boolean = true, h: Float = 22f) { b.nen(c, x, y, w, 1f, ke); if (phai) b.nen(c, x + w - 1, y, 1f, h, ke); b.chu(c, t, x, y + 1, w - if (phai) 1 else 0, h - 1, mau) }
    /** hang = số hàng giữ lại (tính cả hàng 1, 2) · chụp thì bỏ hàng 15, chỉ chừa mép xanh */
    fun khu1(c: Canvas, x: Float, y0: Float, r: Khach?, k: FloatArray, cho: MutableList<Cho>? = null, hang: Int = 14, chup: Boolean = false, phu: String = ""): Float {
        val w = k[0] + k[1] + k[2] + k[3] + k[4]; val X = FloatArray(6); X[0] = x; for (i in 0 until 5) X[i + 1] = X[i] + k[i]; var y = y0
        fun ghi(z: String, a: Int, e: Int = a + 1, i: Int = -1) { cho?.add(Cho(z, Rect(X[a], y, X[e], y + 22), i)) }
        b.nen(c, x, y, w, if (chup) hang * 22f + 6 else 330f, "#FFFFFF"); b.doc(c, x, y, w, 22f, "#2F9443", "#1D7430")
        val ten = r?.D?.let { val q = java.text.Normalizer.normalize(it, java.text.Normalizer.Form.NFC); if (q.codePointCount(0, q.length) > 15) q.substring(0, q.offsetByCodePoints(0, 15)).trim() else q }.orEmpty().ifEmpty { "Tên khách" }
        b.chu(c, ten, x + 6, y, 105f, 22f, "#FFFFFF", -1, 14f, true, 0f); b.nen(c, x + 112, y + 4, 1f, 14f, "#FFFFFFBF"); if (phu != "K") b.chu(c, r?.K ?: "", x + 119, y, w - 121, 22f, "#FFE680", -1, 14f, false, 0f)
        if (cho != null) { cho.add(Cho("ten1", Rect(x, y, x + 112, y + 22))); cho.add(Cho("K", Rect(x + 119, y, x + w, y + 22))) }; y += 22
        if (r == null) return y
        b.nen(c, x, y, w, 22f, "#C9EDCF"); b.nen(c, X[4], y, k[4], 22f, "#A9DDB4"); val hO = so.hangHen(r); val HX = "#0F2A16"
        o(c, X[0], y, k[0], Lich.ng(r.B).ifEmpty { "…" }, HX); o(c, X[1], y, k[1], "vay", HX); o(c, X[2], y, k[2], tien(r.E), HX); o(c, X[3], y, k[3], if (r.H.isNotEmpty() && hO == 0) (if (so.doc(r.H) != null) "hẹn: " + Lich.ng(r.H) else r.H) else "", "#0B3FD0"); b.nen(c, X[4], y, k[4], 1f, KE)
        if (!chup) { val cx = X[4] + k[4] / 2; val cy = y + 11.5f; b.cham(c, cx, cy, 9.6f, "#1F7431"); b.cham(c, cx, cy, 9f, "#2B8A3E"); b.nen(c, cx - 1.1f, cy - 1.6f, 2.2f, 6.4f, "#FFFFFF", 1.1f); b.cham(c, cx, cy - 4.4f, 1.4f, "#FFFFFF") }
        ghi("vay", 0); ghi("tien", 2); ghi("hen", 3); ghi("i", 4); y += 22
        so.hangTuan(r).forEachIndexed { i, q ->
            if (i + 3 > hang) return@forEachIndexed
            val nenH = when (q.lop) { "xong" -> "#EFF9F0"; "no", "no denH" -> "#FFE3E3"; "thieu" -> "#FFF0B8"; else -> "#FFFFFF" }; val mau = when (q.lop) { "xong" -> "#2C3B30"; else -> "#1F2923" }
            b.nen(c, x, y, w, 22f, nenH); b.nen(c, X[4], y, k[4], 22f, "#E3F4E5")
            if (q.lop == "henH") { b.nen(c, X[0], y, w - k[4], 22f, "#E3F0FD") }; if (q.lop == "no denH") b.nen(c, X[3], y, k[3], 22f, "#E3F0FD")
            val m = if (q.lop == "henH") "#0B3FD0" else mau; if (phu != "g$i") o(c, X[0], y, k[0], q.ngay, m) else o(c, X[0], y, k[0], "", m); o(c, X[1], y, k[1], q.nhan, m); o(c, X[2], y, k[2], if (phu == "s$i") "" else q.tien, m); val cx = X[3] + k[3] / 2
            when (q.lop) {
                "no denH", "thieu" -> { o(c, X[3], y, k[3], "", mau); val t = q.cuoi; val rg = b.rong(t); val tr = max(X[3] + 2, X[3] + (k[3] - 1 - rg - 9) / 2); if (phu != "e$i") { b.cham(c, tr + 2.5f, y + 11.5f, 2.5f, if (q.lop == "thieu") "#E59A00" else "#3784F7"); b.chu(c, t, tr + 9, y + 1, X[4] - tr - 9, 21f, if (q.lop == "thieu") "#8A5A00" else "#2461D7", -1, le = 0f) } }
                "xong" -> o(c, X[3], y, k[3], q.cuoi, "#15792B"); "no" -> o(c, X[3], y, k[3], if (phu == "e$i") "" else q.cuoi, "#C4161C"); "henH" -> { o(c, X[3], y, k[3], q.cuoi, "#0B3FD0")
                    if (q.henMui) { val yy = y + 11.5f; val L = "#2F6FE0"; b.nen(c, X[1] + 4, yy - .75f, cx - 19 - X[1] - 4, 1.5f, L); val p = Path().apply { moveTo(X[1] + 8.5f, yy - 4); lineTo(X[1] + 4.2f, yy); lineTo(X[1] + 8.5f, yy + 4) }; b.duongPath(c, p, L, 1.5f)
                        if (q.chuMui.isNotEmpty()) { val rw = b.rong(q.chuMui) + 18; val a = X[2] + (k[2] - rw) / 2; b.nen(c, a, y + 2, rw, 19f, L, 9f); b.chu(c, q.chuMui, a, y + 1, rw, 21f, "#FFFFFF", le = 0f, cat = false) } } }
                "gop" -> o(c, X[3], y, k[3], q.cuoi, "#D9474B"); else -> o(c, X[3], y, k[3], if (phu == "e$i") "" else q.cuoi, "#2C6B3C") }
            b.nen(c, X[4], y, k[4], 1f, KE); b.chu(c, "${i + 1}", X[4], y + 1, k[4], 21f, if (q.lop == "gop") "#3559B5" else "#2C6B3C", le = 0f, d = q.lop == "gop")
            if (q.lop == "gop") { ghi("g", 0, 1, i); ghi("s", 2, 3, i); ghi("k", 4, 5, i) } else if (q.ngayDu != null) { ghi("v", 0, 1, i); ghi("d", 2, 3, i); ghi("e", 3, 4, i) }; y += 22 }
        if (chup) { b.doc(c, x, y, w, 6f, "#2F9443", "#25843A"); return y + 6 }
        b.doc(c, x, y, w, 22f, "#2F9443", "#1D7430"); val rs = b.rong(r.I) + 4; val xs = x + w - max(rs, 60f); if (phu != "L") b.chu(c, r.L, x, y, xs - x - 4, 22f, "#FFFFFF", -1); if (phu != "I") b.chu(c, r.I, xs, y, x + w - xs, 22f, "#FFFFFF", 1)
        cho?.add(Cho("L", Rect(x, y, xs - 4, y + 22))); cho?.add(Cho("I", Rect(xs, y, x + w, y + 22))); return y + 22 }

    fun khu2(c: Canvas, x: Float, y0: Float, r: Khach?, k: FloatArray, cho: MutableList<Cho>? = null, chup: Boolean = false, anTran: Boolean = false, phu: String = ""): Float {
        val a = k[5]; val g = k[6]; val h = k[7]; val w = a + g + h; var y = y0; val l = if (r == null) emptyList() else so.dayKhu2(r); val cung = if (r == null) 0 else so.cung(r).size
        val n = if (chup) l.size else if (anTran) 6 else max(6, l.size); b.doc(c, x, y, w, 22f, "#2A8A3D", "#1B6A2C"); val day = "$cung: Dây"; val rd = b.rong(day) + 10
        b.chu(c, (if (so.het == r?.id && l.isNotEmpty()) l[0] else r)?.D.orEmpty().ifEmpty { "Tên khách" }, x + 6, y, w - rd - 6, 22f, "#FFFFFF", -1, 14f, true, 0f); if (r != null) b.chu(c, day, x + w - rd, y, rd, 22f, "#FFE680", 1, le = 4f)
        cho?.add(Cho("ten2", Rect(x, y, x + w - rd, y + 22))); cho?.add(Cho("het", Rect(x + w - rd, y, x + w, y + 22))); y += 22; if (r == null) return y
        val tg = l.sumOf { it.E }; val tl = l.sumOf { so.lai(it) }; val nua = a + g - 3
        b.nen(c, x, y, nua, 22f, "#D9F2DE"); b.nen(c, x + nua, y, w - nua, 44f, "#FFE3E3"); b.nen(c, x, y + 22, nua, 22f, "#FFE3E3"); b.nen(c, x + nua - 1, y, 1f, 44f, KE)
        b.chu(c, tien(tg), x, y, nua, 22f, "#1B6A2C", -1, 14f, true, 5.1f); b.chu(c, "Thanh Toán", x + nua, y, w - nua, 22f, "#C4161C", -1, 13f, false, 5.1f); y += 22
        b.chu(c, tien(tl), x, y - 1, nua, 22f, "#C4161C", -1, 14f, true, 5.1f); b.chu(c, tien(tg + tl), x + nua, y - 1, w - nua, 22f, "#C4161C", -1, 14f, true, 5.1f); y += 22
        val K2 = "#8CCB98"
        for (i in 0 until n) { val q = l.getOrNull(i); b.nen(c, x, y, w, 22f, "#B4E6BD"); val V = "#0E4F1D"; o(c, x, y, a, q?.let { Lich.ng(it.F) } ?: "", V, K2); o(c, x + a, y, g, if (q != null) "vay" else "", V, K2); o(c, x + a + g, y, h, q?.let { tien(it.E) } ?: "", V, K2, false); if (q != null) cho?.add(Cho("t", Rect(x + a + g, y, x + w, y + 22), q.id)); y += 22
            val m = q?.let { so.moc(it) }; val D = "#C4161C"; b.nen(c, x, y, w, 22f, "#FFFFFF"); o(c, x, y, a, if (q == null) "" else if (m != null) Lich.ng(m) else if ((so.doc(q.F) ?: so.NAY) > so.NAY) "ck sớm" else "", D); o(c, x + a, y, g, if (m != null) "${Lich.cach(so.doc(q.F)!!, m)}N" else "", D); o(c, x + a + g, y, h, if (q != null && phu != "l${q.id}") tien(so.lai(q)) else "", D, phai = false); if (q != null) cho?.add(Cho("l", Rect(x + a + g, y, x + w, y + 22), q.id)); y += 22 }
        return y }

    fun loaiCua(r: Khach) = loaiCua(so.loai(r))
    /** một hàng danh sách, gốc toạ độ ở góc trái trên của hàng · v = cột đầu, cột cuối đang nằm trong vùng chọn, tren, duoi = hàng này là mép vùng */
    fun hang(c: Canvas, r: Khach, cot: Map<String, Float>, chonO: String?, vien: VienO?, gom: Boolean, h: Float = 30f, vung: IntArray? = null, an: String = "", soi: Boolean = false) {
        val k = loaiCua(r); var x = 0f; val mo = so.kn(r) > 3; var j = 0
        for ((q, w) in cot) { val m = q in "DEB"
            var nen = if (m) k.nen else if (q == "F") "#A84D51" else "#FFFFFF"; var chu = if (m) k.chu else if (q == "F") "#FFFFFF" else if (mo) "#78857C" else "#1F2923"
            val g = so.G(r); val dh = if (q == "H") so.doc(r.H) else null
            if (q == "G" && so.kn(r) < 3 && g != null && g in 7..99) { nen = "#FAD5D8"; chu = "#A92730" }
            if (q == "H" && dh != null) { val t = Lich.cach(dh, so.NAY); if (t > 0) { nen = "#F9E8E9"; chu = "#B82B35" } else if (t == 0) { nen = "#E3F0FD"; chu = "#2461D7" } else { nen = "#EEF0F3"; chu = "#4B5261" } }
            if (q == "u" && so.laVang(r)) nen = "#FFF0D2"
            b.nen(c, x, 0f, w, h, nen); if (soi) b.nen(c, x, 0f, w, h, "#FFFFFF26"); b.nen(c, x, h - 1, w, 1f, if (m || q == "F") "#FFFFFF45" else "#EAF1EB"); b.nen(c, x + w - 1, 0f, 1f, h, if (q in "DEF") "#FFFFFF30" else "#7CC48A")
            if (q != an) when (q) {
                "D" -> b.chu(c, r.D.ifEmpty { "Tên khách" }, x, 0f, w - 1, h - 1, if (r.D.isEmpty()) chu else chu, -1); "E" -> b.chu(c, tien(r.E), x, 0f, w - 1, h - 1, chu); "F" -> b.chu(c, Lich.ng(r.F), x, 0f, w - 1, h - 1, chu); "G" -> b.chu(c, "${g ?: ""}", x, 0f, w - 1, h - 1, chu); "B" -> b.chu(c, Lich.ng(r.B), x, 0f, w - 1, h - 1, chu)
                "H" -> if (dh == null) b.chu(c, r.H, x, 0f, w - 1, h - 1, chu) else { val nay = dh == so.NAY; val t = if (nay) "đến hẹn" else Lich.ng(dh); val co = if (nay) 13f else 14f; val rg = b.rong(t, co); val le = if (nay) 3f else 4f; val a = x + (w - 1 - rg - 5 - le) / 2; b.cham(c, a + 2.5f, (h - 1) / 2 - 1, 2.5f, if (chu == "#B82B35") "#D45453" else if (nay) "#3784F7" else "#8A93A3"); b.chu(c, t, a + 5 + le, 0f, rg + 4, h - 1, chu, -1, co, le = 0f, cat = false) }
                "u" -> if (r.ma.isNotEmpty()) { val cw = w - 7; b.nen(c, x + 3, (h - 21) / 2, cw, 18f, if (gom) "#EF9F27" else "#FAC775"); val s = (cw - 4) / r.ma.length; r.ma.forEachIndexed { i, e -> b.chu(c, "$e", x + 5 + i * s, (h - 21) / 2, s, 18f, if (gom) "#2E1800" else "#633806", le = 0f, cat = false) } } }
            if (vung != null && j in vung[0]..vung[1]) { b.nen(c, x, 0f, w, h, "#FFFFFF26"); val v = vien ?: VienO(); fun cn(e: Char, co: Boolean, x0: Float, y0: Float, x1: Float, y1: Float) { if (co && e in v.canh) b.duong(c, x0, y0, x1, y1, v.mau, v.w, v.dut) }
                val d = v.w / 2; cn('T', vung[2] == 1, x, d, x + w, d); cn('B', vung[3] == 1, x, h - d, x + w, h - d); cn('L', j == vung[0], x + d, 0f, x + d, h); cn('R', j == vung[1], x + w - d, 0f, x + w - d, h) }
            else if (vung == null && chonO == q) { val v = vien ?: VienO(); val d = v.w / 2; if ('T' in v.canh) b.duong(c, x, d, x + w, d, v.mau, v.w, v.dut); if ('B' in v.canh) b.duong(c, x, h - d, x + w, h - d, v.mau, v.w, v.dut); if ('L' in v.canh) b.duong(c, x + d, 0f, x + d, h, v.mau, v.w, v.dut); if ('R' in v.canh) b.duong(c, x + w - d, 0f, x + w - d, h, v.mau, v.w, v.dut) }
            x += w; j++ }
    }

    // ── ảnh gửi khách
    private fun anh(w: Float, h: Float, f: (Canvas) -> Unit): Bitmap { val z = min(3f, max(1f, 4000f / max(w, h))); val m = Bitmap.createBitmap(ceil(w * z).toInt(), ceil(h * z).toInt(), Bitmap.Config.ARGB_8888); val c = Canvas(m); c.drawColor(-1); c.scale(z, z); f(c); return m }
    private fun khungAnh(c: Canvas, w: Float, h: Float) = b.vien(c, .5f, .5f, w - 1, h - 1, "#3F9A50")
    fun anh1(r: Khach, k: FloatArray, vua: Boolean): Bitmap { val n = if (vua) so.hangVua(r) else 14; val w = k[0] + k[1] + k[2] + k[3] + k[4]; return anh(w + 2, n * 22f + 8) { khu1(it, 1f, 1f, r, k, hang = n, chup = true); khungAnh(it, w + 2, n * 22f + 8) } }
    fun anh2(r: Khach, k: FloatArray): Bitmap { val w = k[5] + k[6] + k[7]; val h = 66f + 44 * so.dayKhu2(r).size; return anh(w + 2, h + 2) { khu2(it, 1f, 1f, r, k, chup = true); khungAnh(it, w + 2, h + 2) } }
    fun anh3(r: Khach, cot: Map<String, Float>, ngay: String): Bitmap { val q = LinkedHashMap<String, Float>(); listOf("D" to 74f, "E" to 90f, "F" to 51f, "G" to 38f, "H" to 67f).forEach { (n, w) -> q[n] = cot[n] ?: w }; q["D"] = max(q["D"]!!, 88f); val w = q.values.sum(); val l = so.cung(r).filter { so.kn(it) < 4 || it === r }
        return anh(w + 2, 24 + l.size * 30f + 2) { c -> c.translate(1f, 1f); b.nen(c, 0f, 0f, w, 24f, "#B4E6BD"); var x = 0f; val dau = listOf(ngay, "Số tiền", "Đóng", "Ngày", "Hẹn"); q.values.forEachIndexed { i, e -> b.chu(c, dau[i], x, 0f, e, 24f, "#0E4F1D", if (i == 0) -1 else 0, 12.5f); x += e }
            c.save(); c.translate(0f, 24f); l.forEach { hang(c, it, q, null, null, false); c.translate(0f, 30f) }; c.restore(); c.translate(-1f, -1f); khungAnh(c, w + 2, 24 + l.size * 30f + 2) } }
    fun anhVung(l: List<Khach>, cot: Map<String, Float>): Bitmap { val w = cot.values.sum(); return anh(w + 2, l.size * 30f + 2) { c -> c.translate(1f, 1f); l.forEach { hang(c, it, cot, null, null, false); c.translate(0f, 30f) } } }
    /** hình "Đã xoá": hàng của khách bị gạch ngang và dòng Đã xoá: dây2. 31/12 */
    fun rongXoa(r: Khach): FloatArray { val n = so.soCuoi(r); val t = "Đã xoá: " + (if (n.isNotEmpty()) "dây$n. " else "") + Lich.ng(so.NAY); val a = floatArrayOf(b.rong(r.D) + 19, b.rong(tien(r.E)) + 20, 64f); val can = b.rong(t, 14f, true) + 16; val s = a.sum(); if (s < can) a[0] += can - s; return a }
    fun veXoa(c: Canvas, r: Khach, a: FloatArray) { val k = loaiCua(r); val w = a.sum() + 2; b.nen(c, 0f, 0f, w, 51f, "#FFFFFF"); b.nen(c, 1f, 1f, a[0], 24f, k.nen); b.nen(c, 1 + a[0], 1f, a[1], 24f, k.nen); b.nen(c, 2 + a[0] + a[1], 1f, a[2] - 1, 24f, "#A84D51"); b.chu(c, r.D, 1f, 1f, a[0], 24f, k.chu, -1, le = 5f); b.chu(c, tien(r.E), 1 + a[0], 1f, a[1], 24f, k.chu, -1, le = 6f); b.chu(c, Lich.ng(r.F), 2 + a[0] + a[1], 1f, a[2] - 1, 24f, "#FFFFFF"); b.nen(c, 6f, 13f, w - 12, 2f, "#111111")
        b.nen(c, 1f, 26f, w - 2, 24f, "#111111"); val n = so.soCuoi(r); b.chu(c, "Đã xoá: " + (if (n.isNotEmpty()) "dây$n. " else "") + Lich.ng(so.NAY), 1f, 26f, w - 2, 24f, "#FF4A3D", 0, 14f, true); b.vien(c, .5f, .5f, w - 1, 50f, "#3F9A50") }
    fun anhXoa(r: Khach): Bitmap { val a = rongXoa(r); return anh(a.sum() + 2, 51f) { veXoa(it, r, a) } }
}
