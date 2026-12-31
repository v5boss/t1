package com.v5boss.hoangboss

import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.text.Collator
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

// TCX: sổ khách và luật tiền, viết theo TCX.app (GiaoDien/index.html, bản mới nhất) · phần này không dính gì tới giao diện nên thử được bằng máy

val DEM_GOC = 500

/** một kỳ góp của khách K2 */
class Gop(var ngay: String = "", var tien: Long = 0, var chu: String = "góp", var ghi: String = "") {
    fun trong() = ngay.isEmpty() && tien == 0L && ghi.isEmpty()
    fun ban() = Gop(ngay, tien, chu, ghi)
}

class Khach(val id: Int) {
    var ma = ""; var B = ""; var C = "K1"; var D = ""; var E = 0L; var F = ""; var H = ""; var I = ""; var J = 0L; var K = ""; var L = ""
    var vang = 0; var zl: String? = null; var fb = ""; var gop: MutableList<Gop> = mutableListOf()
    var duoi = 0                              // hàng chèn tay nằm ngay dưới hàng này
    var duaF = ""; var duaT = 0L              // khách đóng thiếu: [ngày đóng lúc đó, tiền đã đưa cho tuần kế]
    var tra = ""                              // ngày ghi tiền khách đưa
    fun ban(): Khach { val r = Khach(id); r.ma = ma; r.B = B; r.C = C; r.D = D; r.E = E; r.F = F; r.H = H; r.I = I; r.J = J; r.K = K; r.L = L; r.vang = vang; r.zl = zl; r.fb = fb; r.gop = gop.map { it.ban() }.toMutableList(); r.duoi = duoi; r.duaF = duaF; r.duaT = duaT; r.tra = tra; return r }
    fun gopJson(): JSONArray { val a = JSONArray(); gop.forEach { a.put(JSONArray().put(it.ngay).put(it.tien).put(it.chu).put(it.ghi)) }; return a }
    fun docGop(a: JSONArray?) { gop.clear(); if (a != null) for (i in 0 until a.length()) { val g = a.optJSONArray(i) ?: continue; gop.add(Gop(g.optString(0, ""), soNguyen(g.opt(1)), g.optString(2, "góp"), g.optString(3, ""))) } }
}

/** số từ web: "5.000.000", 5000000, "-150.000" */
fun soNguyen(v: Any?): Long = when (v) { null, JSONObject.NULL -> 0L; is Number -> v.toLong(); else -> { val s = v.toString().trim(); val n = s.filter { it in '0'..'9' }.take(18).toLongOrNull() ?: 0L; if (s.startsWith("-")) -n else n } }

object Lich {
    private val DANG = Regex("""^\s*(\d{1,2})/(\d{1,2})(?:/(\d{2}|\d{4}))?\s*$""")
    fun s(d: LocalDate) = "%02d/%02d/%d".format(Locale.US, d.dayOfMonth, d.monthValue, d.year)
    fun ng(t: String?) = (t ?: "").take(5)
    fun ng(d: LocalDate) = s(d).take(5)
    fun tao(y: Int, m: Int, d: Int): LocalDate? = try { LocalDate.of(y, m, d) } catch (e: Exception) { null }
    fun cach(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b).toInt()
    /** dd/mm hoặc dd/mm/yyyy · không ghi năm: lấy năm gần hôm nay nhất · chữ khác thì null */
    fun doc(t: String?, nay: LocalDate): LocalDate? {
        val m = DANG.find(t ?: "") ?: return null; val (a, b, c) = m.destructured
        val y = if (c.isNotEmpty()) (if (c.toInt() < 100) 2000 + c.toInt() else c.toInt()) else nay.year
        val d = tao(y, b.toInt(), a.toInt()) ?: return null
        if (c.isEmpty()) { if (cach(nay, d) > 183) return tao(y - 1, b.toInt(), a.toInt()); if (cach(d, nay) > 183) return tao(y + 1, b.toInt(), a.toInt()) }
        return d
    }
    /** ngày gõ tay dd/mm: 0503, 5/3, 5-3 · năm = năm gần ngày tự tính nhất */
    fun go(v: String, gan0: LocalDate?, nay: LocalDate): LocalDate? {
        val m = Regex("""^(\d{1,2})[/.\- ](\d{1,2})$""").find(v) ?: Regex("""^(\d{2})(\d{2})$""").find(v) ?: return null
        val gan = gan0 ?: nay; val (a, b) = m.destructured
        return (gan.year - 1..gan.year + 1).mapNotNull { tao(it, b.toInt(), a.toInt()) }.minByOrNull { abs(cach(gan, it)) }
    }
    fun thu(d: LocalDate) = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")[d.dayOfWeek.value % 7]
}

fun tien(n: Long): String { val a = abs(n).toString(); val b = StringBuilder(); a.forEachIndexed { i, c -> if (i > 0 && (a.length - i) % 3 == 0) b.append('.'); b.append(c) }; return (if (n < 0) "-" else "") + b }
fun tienK(n: Long) = if (n % 1000 != 0L) tien(n) else tien(n / 1000) + "k"
/** chữ gõ tay ra tiền: 300 hay 300k là 300.000 · 1.500.000 giữ nguyên */
fun soGo(t: String): Long { val r = t.trim().lowercase(); var v = r.filter { it in '0'..'9' }.take(12).toLongOrNull() ?: 0; if (r.endsWith("k") || (!r.contains('.') && !r.contains(',') && v in 1 until 100000)) v *= 1000; return v }
fun goTra(v: String): Long { val m = Regex("""^(\d+)(?:[.,](\d+))?\s*tr\s*(\d*)$""", RegexOption.IGNORE_CASE).find(v.trim()) ?: return soGo(v); val (a, b, c) = m.destructured; return ((a + "." + b.ifEmpty { c }.ifEmpty { "0" }).toDouble() * 1e6).roundToLong() }

data class Loai(val ma: String, val nen: String, val chu: String, val ten: String)
val LOAI = listOf(Loai("K1", "#2F8F42", "#FFFFFF", "Vay ổn"), Loai("K2", "#3559B5", "#FFFFFF", "Góp tự do"), Loai("K3", "#D93F3F", "#FFFFFF", "Ngắn hạn"), Loai("Knode", "#FAC775", "#633806", "Nối Zalo"), Loai("K4", "#808080", "#FFFFFF", "Tạm ngừng"), Loai("K5", "#1F2421", "#FF8A7D", "Mất uy tín"), Loai("K6", "#FFE14D", "#A81F1F", "Hùn vốn"))
fun loaiCua(k: String) = LOAI.firstOrNull { it.ma == k } ?: LOAI[0]

class NhomViec(val khoa: String, val ten: String, val mau: String, val canh: String? = null, val dau: String? = null)
val NHOM = listOf(NhomViec("g7", "1 tuần", "#2F7A37"), NhomViec("g14", "2 tuần", "#2F7A37"), NhomViec("nay", "Đến hẹn", "#2F7A37"), NhomViec("tre", "Trễ hẹn", "#C8322A"), NhomViec("g8", "2 tuần", "#96610A", "#F5B800", "#3A2A00"), NhomViec("g15", "3 tuần", "#C8322A", "#D5372F", "#FFFFFF"))
val MAU = linkedMapOf("tron" to "{dd/mm}, {tuan} tuần{xuong}{dây}, {lai}", "g1" to "{dd/mm},{le}, {lai}, {dây}", "g7" to "{dd/mm}, 1 tuần, {lai}, {dây}", "g14" to "{dd/mm}, 2 tuần, {lai}, {dây}", "g21" to "{dd/mm}, {tuan} tuần, {lai}, {dây}", "g8" to "{dd/mm}, 1 tuần{le}, {dây}", "g15" to "{dd/mm}, {tuan} tuần{le}, {dây}", "gon" to "{ngay} ngày, {lai}, {dây}", "toi" to "hẹn {ngay_hen}, là {ngay_toi} ngày{xuong}{dây=}{lai_toi}", "no" to "{dd/mm}, {tuan} tuần{le}{thieu}", "notoi" to "hẹn {ngay_hen}, là {tuan_toi}{xuong}{thieu_toi}", "notron" to "{ngay_hen}, {tuan_toi}{thieu_tron}", "nay" to "{dd/mm}, hẹn hôm nay, {dây}", "tre" to "{dd/mm} là trễ {tre_hen} ngày rồi, {dây}")
val TENMAU = mapOf("tron" to "Bảng nhện, tròn tuần", "g1" to "Dưới 1 tuần", "g7" to "Đủ 1 tuần", "g14" to "Đủ 2 tuần", "g21" to "Tròn 3 tuần trở lên", "g8" to "8 đến 13 ngày", "g15" to "Từ 15 ngày, có ngày lẻ", "toi" to "Hẹn chưa tới, câu 2", "notron" to "Đóng thiếu, hẹn tròn tuần", "no" to "Tuần trước đóng thiếu", "notoi" to "Đóng thiếu, hẹn chưa tới", "nay" to "Hẹn hôm nay", "tre" to "Trễ ngày hẹn", "gon" to "Có ngày lẻ, câu 2")

/** một hàng của khu 1, từ tuần 1 tới 12 */
class HangTuan(val ngay: String, val nhan: String, val tien: String, val cuoi: String, val lop: String, val ngayDu: LocalDate? = null, val henMui: Boolean = false, val chuMui: String = "")
class CauNhan(val khoa: String, val chu: String)

/** cả sổ khách và mọi phép tính trên đó */
class SoKhach(val lichNay: () -> LocalDate = { LocalDate.now() }, val gioNay: () -> LocalTime = { LocalTime.now() }) {
    var H: MutableList<Khach> = mutableListOf(); var dem = 0
    var NAY: LocalDate = lichNay()
    var chon = 0; var loc = ""; var tim = ""; var sap = "D"; var gom = ""; var gomS: List<Int>? = null; var het = 0
    var laiTay = HashMap<Int, Long>()                               // lãi gõ tay ở khu 2, đổi khách là hết
    var mau = HashMap<String, String>()                             // câu nhắn Boss sửa
    var mai = HashMap<String, String>(); var maiF = HashMap<String, String>(); var maiNgay = ""   // theo mã khách: "1" = mai, "hh:mm" = hẹn giờ
    var daGui = HashMap<String, String>(); var daNgay = ""
    private var thuTu: MutableList<Int>? = null; private var locGiu: HashSet<Int>? = null; private var locK = ""
    var nhomDung: LinkedHashMap<Int, String>? = null; private var nhomNgay: LocalDate? = null

    fun R(id: Int) = H.firstOrNull { it.id == id }
    fun doc(t: String?) = Lich.doc(t, NAY)
    fun s(d: LocalDate) = Lich.s(d)
    fun G(r: Khach): Int? = doc(r.F)?.let { Lich.cach(it, NAY) }
    fun kn(r: Khach) = r.C.getOrNull(1)?.digitToIntOrNull()?.takeIf { it > 0 } ?: 9
    fun laVang(r: Khach) = if (r.vang == 2) kn(r) < 4 else r.vang != 0 && r.C == "K3"
    fun loai(r: Khach) = if (laVang(r)) "Knode" else r.C
    fun kx(r: Khach) = if (laVang(r)) 3.5 else kn(r).toDouble()
    fun coZ(r: Khach) = Regex("""^0\d{9}$""").matches(r.I)
    fun moZ(r: Khach) = !r.zl.isNullOrEmpty() || coZ(r) || r.I.isBlank() && r.D.isNotBlank()
    fun fbCua(r: Khach): String = r.fb.ifEmpty { if (r.I.isEmpty()) "" else H.firstOrNull { it.I == r.I && it.fb.isNotEmpty() }?.fb ?: "" }
    fun tenGoc(x: String?) = Normalizer.normalize(x ?: "", Normalizer.Form.NFC).replace(Regex("\\s+"), " ").trim().replace(Regex("\\s*\\d+$"), "").lowercase()

    // ── xếp hàng: thứ tự đứng yên tới khi Boss bấm xếp
    fun xepLai() { thuTu = null; nhomDung = null; locGiu = null }
    fun boDuoi() { H.forEach { it.duoi = 0 } }
    fun hien(): List<Khach> {
        val t = tim.lowercase(); val l0 = xepSan(); var tt = thuTu
        if (tt.isNullOrEmpty()) { tt = l0.map { it.id }.toMutableList(); thuTu = tt }
        else { val co = tt.toHashSet(); l0.forEachIndexed { i, r -> if (r.id !in co) { val j = if (i > 0) tt.indexOf(l0[i - 1].id) + 1 else 0; tt.add(j, r.id); co.add(r.id) } } }
        if (loc.isEmpty()) locGiu = null else { if (locGiu == null || locK != loc) { locGiu = HashSet(); locK = loc }; l0.forEach { if (loai(it) == loc) locGiu!!.add(it.id) } }
        val vt = HashMap<Int, Int>(); tt.forEachIndexed { i, x -> vt[x] = i }
        var l = l0.filter { r -> (locGiu == null || r.id in locGiu!!) && (t.isEmpty() || "${r.D} ${r.I} ${r.K} ${r.L}".lowercase().contains(t)) }.sortedBy { vt[it.id] }.toMutableList()
        val cx = l.filter { r -> r.duoi != 0 && l.any { q -> q.id == r.duoi && !(gom.isNotEmpty() && r.I == gom && q.I != r.I) } }.sortedBy { it.id }
        if (cx.isNotEmpty()) { l = l.filter { it !in cx }.toMutableList(); cx.forEach { r -> val i = l.indexOfFirst { it.id == r.duoi }; if (i < 0) l.add(r) else l.add(i + 1, r) } }
        return l
    }
    private fun bo(vararg f: () -> Int): Int { for (x in f) { val k = x(); if (k != 0) return k }; return 0 }
    fun ss(a: Khach, b: Khach) = SO_TEN.compare(a.D, b.D)
    fun xepSan(): List<Khach> {
        val so = Comparator<Khach> { a, b ->
            if (a.D.isEmpty() != b.D.isEmpty()) return@Comparator if (a.D.isNotEmpty()) -1 else 1
            if (sap == "G") { fun k(r: Khach) = if (kx(r) > 1) kx(r) else 0.0
                return@Comparator bo({ k(a).compareTo(k(b)) }, { if (a.C == "K1") (G(b) ?: 0) - (G(a) ?: 0) else 0 }, { ss(a, b) }) }
            val ka = if (kx(a) <= 3) 0.0 else kx(a); val kb = if (kx(b) <= 3) 0.0 else kx(b); if (ka != kb) return@Comparator ka.compareTo(kb)
            if (sap == "H") { val x = doc(a.H); val y = doc(b.H); if ((x == null) != (y == null)) return@Comparator if (x != null) -1 else 1; if (x != null && x != y) return@Comparator x.compareTo(y) }
            ss(a, b)
        }
        var l = H.sortedWith(so)
        if (gom.isNotEmpty() && sap == "D") { val g = l.filter { it.I == gom && kn(it) < 4 }; if (g.size > 1) { val i = l.indexOf(g[0]); l = l.take(i) + g + l.drop(i).filter { it !in g } } }
        return l
    }

    // ── một khách nhiều dây
    fun cung(r: Khach) = if (r.I.isEmpty()) listOf(r) else H.filter { it.I == r.I && it.D.isNotEmpty() }.sortedWith(::ss)
    fun bonDay(r: Khach): List<Khach> { val l = cung(r); val i = l.indexOf(r); return if (i < 0) listOf(r) else l.drop(i) }
    fun dayKhu2(r: Khach): List<Khach> { val a = cung(r); return if (het == r.id && r in a) a else bonDay(r) }
    fun nhomCam(r: Khach) = if (r.I.isNotEmpty() && kn(r) < 4) cung(r).filter { kn(it) < 4 } else listOf(r)
    /** bấm ID dây nào cũng tới dây đầu của khách đó */
    fun dayDau(r: Khach): Khach { fun k(q: Khach): Double { return if (kx(q) <= 3) 0.0 else kx(q) }
        return if (tenGoc(r.D).isEmpty()) r else H.filter { q -> q === r || tenGoc(q.D) == tenGoc(r.D) && k(q) == k(r) && (q.I == r.I || q.I.isEmpty() || r.I.isEmpty()) }.sortedWith(::ss).first() }

    // ── lãi
    fun toi(r: Khach): LocalDate? { val f = doc(r.F); val h = doc(r.H); if (f == null || f > NAY) return null; return if (h != null && h >= f) h else NAY }
    fun moc(q: Khach): LocalDate? { val c = R(chon) ?: q; val t = toi(c); val f = doc(q.F); val m = t ?: NAY; if (q === c) return t; return if (f == null) null else if (f <= m) m else null }
    fun lai(q: Khach): Long { laiTay[q.id]?.let { return it }; if (q.C == "K2") return 0; val t = moc(q) ?: return 0; return max(0L, (q.J / 7.0 * Lich.cach(doc(q.F)!!, t)).roundToLong() - daDua(q)) }
    fun daDua(r: Khach) = if (r.C != "K2" && r.duaT != 0L && r.duaF == r.F) r.duaT else 0L
    /** hàng tuần đầu tiên sau ngày đóng và tiền lãi tính tới ngày đó */
    fun tuanKe(r: Khach): Pair<LocalDate, Long> { val b = doc(r.B)!!; val f = doc(r.F)!!; val n = max(1, Math.floorDiv(Lich.cach(b, f), 7) + 1); val k = b.plusDays(7L * n); return k to (r.J / 7.0 * Lich.cach(f, k)).roundToLong() }
    /** tiền trả vào tuần cũ trước, đủ tuần nào thì ngày đóng nhảy tới tuần đó, còn lẻ thì giữ cho tuần kế */
    fun traLai(r: Khach, n: Long) {
        if (n > 0) { r.tra = s(NAY); moMai().remove(khoaMai(r)) }
        var t = daDua(r) + n; while (true) { val k = tuanKe(r); if (k.second <= 0 || t < k.second) break; t -= k.second; r.F = s(k.first) }
        if (t != 0L) { r.duaF = r.F; r.duaT = t } else { r.duaF = ""; r.duaT = 0 }
        if (tuanKe(r).first > NAY) r.H = ""
    }
    fun doiVay(r: Khach, v: String) { r.B = v; r.F = v; r.H = ""; laiTay.remove(r.id) }

    // ── kỳ góp K2
    fun ngayGop(r: Khach): List<LocalDate?> { var d = doc(r.B); return (0 until 12).map { i -> val g = r.gop.getOrNull(i); d = g?.let { doc(it.ngay) } ?: d?.plusDays(1); d } }
    fun ghiGop(r: Khach, i: Int, f: (Gop) -> Unit) { while (r.gop.size <= i) r.gop.add(Gop()); f(r.gop[i]); while (r.gop.isNotEmpty() && r.gop.last().trong()) r.gop.removeAt(r.gop.size - 1) }
    fun luuGop(r: Khach, i: Int, n: Long) {
        val d = ngayGop(r)[i]; ghiGop(r, i) { it.tien = min(n, 999999999L) }
        if (n != 0L && d != null) ghiGop(r, i) { it.ngay = s(d) }
        else if (n == 0L && r.gop.getOrNull(i)?.ngay?.isNotEmpty() == true) { val tay = r.gop[i].ngay; r.gop[i].ngay = ""; val tu = ngayGop(r)[i]; ghiGop(r, i) { it.ngay = if (tu != null && s(tu) == tay) "" else tay } }
    }
    fun tienKy(r: Khach, i: Int): Long { for (j in i - 1 downTo 0) r.gop.getOrNull(j)?.tien?.let { if (it != 0L) return it }; return (r.E / 10.0).roundToLong() }
    /** bấm số kỳ: kỳ trống thì điền, kỳ cuối đang có tiền thì tắt · dưới nó còn kỳ có tiền thì xoá hết các kỳ dưới · false = không đổi gì */
    fun bamKy(r: Khach, i: Int, nho: () -> Unit): Boolean {
        val co = r.gop.getOrNull(i)?.tien ?: 0; val n = if (co != 0L) co else tienKy(r, i); if (n == 0L) return false; nho(); var duoi = false
        for (j in r.gop.size - 1 downTo i + 1) if ((r.gop.getOrNull(j)?.tien ?: 0) != 0L) { duoi = true; luuGop(r, j, 0) }
        if (co == 0L) luuGop(r, i, n) else if (!duoi) luuGop(r, i, 0); return true
    }

    // ── khu 1
    /** hẹn nằm ở hàng tuần nào (1–12), 0 = ghi ở hàng 2 */
    fun hangHen(r: Khach): Int {
        val b = doc(r.B); val f = doc(r.F); val hN = doc(r.H); if (hN == null || b == null || f == null || r.C == "K2" || hN < NAY) return 0
        val hO = max(1, ceil(Lich.cach(b, hN) / 7.0).toInt()); val d = b.plusDays(7L * hO); val ke = if (daDua(r) != 0L) tuanKe(r) else null
        return if (hO > 12 || d <= f || (d <= NAY && d != hN) || ke != null && d == ke.first) 0 else hO
    }
    fun hangTuan(r: Khach): List<HangTuan> {
        val b = doc(r.B); val f = doc(r.F)
        if (r.C == "K2") { val ngs = ngayGop(r); return (0 until 12).map { i -> val g = r.gop.getOrNull(i); HangTuan(ngs[i]?.let { Lich.ng(it) } ?: "", g?.chu?.ifEmpty { "góp" } ?: "góp", if (g != null && g.tien != 0L) tien(g.tien) else "", g?.ghi ?: "", "gop", ngs[i]) } }
        if (b == null || f == null) return (0 until 12).map { HangTuan("", "", "", "", "") }
        val hO = hangHen(r); val dua = daDua(r); val ke = if (dua != 0L) tuanKe(r) else null; val hN = doc(r.H)
        return (0 until 12).map { i ->
            val d = b.plusDays(7L * (i + 1)); var c: String; var x: String; var mui = false; var chuM = ""
            if (d <= f) { c = "xong"; x = "đóng rồi" }
            else if (d <= NAY) { c = "no"; x = leTuan(Lich.cach(if (ke != null && d > ke.first) ke.first else f, d) / 7.0) + " tuần" }
            else { c = "sau"; x = "" }
            if (c == "no" && d == NAY && hN == NAY) { c = "no denH"; x = "đến hẹn" }
            if (hO == i + 1 && c == "sau") { val dung = d == hN; c = "henH"; x = if (dung) "hẹn" else "hẹn: " + Lich.ng(r.H); if (dung) { mui = true; val k = lai(r); chuM = if (k > 0) tien(k) else "" } }
            if (ke != null && d == ke.first) { if (c.startsWith("no")) { c = "thieu"; x = "thiếu " + tienK(max(0L, ke.second - dua)) } else x = "dư " + tienK(dua) }
            if (mui) HangTuan(Lich.ng(d), "", "", x, c, d, true, chuM) else HangTuan(Lich.ng(d), "lãi", tien(r.J), x, c, d)
        }
    }
    private fun leTuan(v: Double): String { val n = (v * 100).roundToLong(); return if (n % 100 == 0L) "${n / 100}" else ("%.2f".format(Locale.US, n / 100.0)).trimEnd('0').trimEnd('.').replace('.', ',') }
    /** 📷 1 chụp vừa đủ: tới hàng cuối có dữ liệu cộng 1 hàng, nhiều nhất 14 · tính cả hàng 1, 2 */
    fun hangVua(r: Khach): Int { val h = hangTuan(r); var c = 2; h.forEachIndexed { i, x -> if (x.cuoi.isNotBlank() || x.lop == "gop" && x.tien.isNotBlank()) c = i + 3 }; return min(c + 1, 14) }

    // ── việc hôm nay
    fun khoaMai(r: Khach) = r.ma.ifEmpty { "#${r.id}" }
    fun moMai(): HashMap<String, String> { val d = s(NAY); if (maiNgay != d) { maiNgay = d; mai = HashMap(); maiF = HashMap() }; return mai }
    fun datMai(r: Khach, b: String?) { val o = moMai(); val k = khoaMai(r); if (b == null) { r.tra = ""; o.remove(k); maiF.remove(k) } else { o[k] = b; if (b == "1") maiF.remove(k) else maiF[k] = r.F } }
    fun gioHen(r: Khach): String { val g = moMai()[khoaMai(r)] ?: ""; return if (g == "1") "" else g }
    fun phutNay(): Int { val t = gioNay(); return t.hour * 60 + t.minute }
    fun phutCua(g: String) = g.take(2).toInt() * 60 + g.drop(3).toInt()
    fun dangCho(r: Khach): Boolean { val g = moMai()[khoaMai(r)]; return if (g != null) g == "1" || phutCua(g) > phutNay() else r.tra == s(NAY) }
    fun treHen(r: Khach): Int? = doc(r.H)?.let { Lich.cach(it, NAY) }
    fun nhomThat(r: Khach): String { if (kn(r) > 3 || r.D.isEmpty()) return ""; val q = treHen(r); if (q != null && q <= 3) return if (q > 0) "tre" else if (q == 0) "nay" else ""; val g = G(r) ?: return ""; return when { g == 7 -> "g7"; g == 14 -> "g14"; g >= 22 -> "g15"; g >= 8 -> "g8"; else -> "" } }
    fun nhomCua(r: Khach) = if (dangCho(r)) "" else nhomThat(r)
    private fun nhomNay(k: String) = H.filter { nhomCua(it) == k }.sortedWith { a, b -> if (k == "tre") (treHen(b) ?: 0) - (treHen(a) ?: 0) else { val x = (G(b) ?: 0) - (G(a) ?: 0); if (x != 0) x else ss(a, b) } }
    /** bảng nhện đứng yên: khách vừa xử lý xong vẫn nằm chỗ cũ, chữ xám */
    fun nhom(k: String): List<Khach> {
        if (nhomDung == null || nhomNgay != NAY) { nhomDung = LinkedHashMap(); nhomNgay = NAY }; val o = nhomDung!!
        NHOM.forEach { n -> nhomNay(n.khoa).forEach { if (it.id !in o) o[it.id] = n.khoa } }
        return o.entries.filter { it.value == k }.mapNotNull { R(it.key) }.filter { it.D.isNotEmpty() }
    }
    fun conLam(r: Khach) = nhomCua(r) == (nhomDung?.get(r.id) ?: "")
    fun viec() = H.filter { nhomCua(it).isNotEmpty() }
    fun moDaGui(): HashMap<String, String> { val d = s(NAY); if (daNgay != d) { daNgay = d; daGui = HashMap() }; return daGui }
    fun luc(r: Khach) = moDaGui().entries.lastOrNull { it.key.startsWith(khoaMai(r) + "|") }?.value ?: ""
    fun con() = viec().filter { luc(it).isEmpty() }
    fun laiJ(r: Khach) = if (r.C == "K2") 0L else r.J
    fun laiTuanTron(l: List<Khach>) = l.sumOf { r -> max(0L, laiJ(r) * max(0, Math.floorDiv(G(r) ?: 0, 7)) - daDua(r)) }
    /** nhện thở đỏ khi còn khách đúng 1, 2, 3 tuần, đến hẹn hay trễ hẹn chưa nhắn */
    fun nhenTho() = con().any { r -> val k = nhomCua(r); k == "nay" || k == "tre" || G(r) in listOf(7, 14, 21) }
    fun khongLai(): List<Khach> { val v = hien().withIndex().associate { it.value.id to it.index }; return H.filter { it.C == "K1" && it.E > 0 && it.J <= 0 }.sortedBy { v[it.id] ?: -1 } }

    // ── câu nhắn
    private fun lay(k: String) = mau[k] ?: MAU[k]!!
    /** khoá mẫu câu dùng cho loại câu k của khách r · null = không có câu này */
    fun mauCau(r: Khach, k: String): String? {
        val g = G(r) ?: 0; val t = treHen(r); val h = if (t == null) "" else if (t > 0) "tre" else if (t == 0) "nay" else ""
        val l = if (g == 7) "g7" else if (g == 14) "g14" else if (g >= 15) (if (g % 7 != 0) "g15" else "g21") else if (g >= 8) "g8" else ""
        return when (k) {
            "tron" -> if (g > 0 && g % 7 == 0) "tron" else null
            "no" -> if (conThieu(r) > 0 && g >= 7) "no" else null
            "notoi" -> if (conThieu(r) > 0 && t != null && t < 0 && g - t >= 7) (if ((g - t) % 7 == 0) "notron" else "notoi") else null
            "toi" -> if (t != null && t < 0 && g > 0) "toi" else null
            "lai" -> l.ifEmpty { null }
            "ngay" -> if (g in 1..6) "g1" else null
            "gon" -> if (l.isNotEmpty() && g % 7 != 0) "gon" else null
            else -> h.ifEmpty { null }
        }
    }
    fun soCuoi(r: Khach) = Regex("""\D([2-9])\s*$""").find(r.D)?.groupValues?.get(1) ?: ""
    fun conThieu(r: Khach): Long { val d = daDua(r); return if (d > 0) max(0L, laiJ(r) - d) else 0 }
    private fun them(r: Khach, n: Int) = (laiJ(r) / 7.0 * n).roundToLong() - laiJ(r)
    private fun keThieu(r: Khach, n: Int): String { val t = conThieu(r); val m = them(r, n); val c = soCuoi(r); return (if (m > 0) ", ${tien(m)}\n+${tienK(t)} nợ = ${tien(t + m)}" else "\nnợ ${tien(t)}") + if (c.isNotEmpty()) ", dây$c" else "" }
    private fun keHen(r: Khach, n: Int): String { val t = conThieu(r); val m = them(r, n); val c = soCuoi(r); return (if (c.isNotEmpty()) "dây $c: " else "") + if (m > 0) "${tien(m)}\n+${tienK(t)} nợ = ${tien(t + m)}" else "nợ ${tien(t)}" }
    private fun tuanLe(n: Int): String { val t = Math.floorDiv(n, 7); val l = n - 7 * t; return "$t tuần" + if (l != 0) " $l ngày" else "" }
    private fun gheDay(r: Khach, m0: String): String {
        val n = soCuoi(r); var m = Normalizer.normalize(m0, Normalizer.Form.NFC); val D = "\\{d[âa]y\\}"; val CUOI = "(?=\\{xuong\\}|$)"
        m = m.replace(Regex("\\{d[âa]y=\\}"), if (n.isEmpty()) "" else if (r.C.startsWith("K2")) "dây $n" else "dây $n = ")
        return if (n.isNotEmpty()) m.replace(Regex("$D[ ,]*$CUOI"), "dây$n").replace(Regex("$D[ ,]*"), "dây$n, ") else m.replace(Regex("[ ,]*$D[ ,]*$CUOI"), "").replace(Regex("$D[ ,]*"), "")
    }
    private fun dienLai(m: String, ten: String, n: Long) = if (n > 0) m.replace("{$ten}", tien(n)) else m.replace(Regex("[ ,]*\\{$ten\\}"), "")
    fun xemMau(r: Khach, mau: String): String {
        val g = G(r) ?: 0; val t = Math.floorDiv(g, 7); val q = treHen(r); val hq = g - (if (q != null && q < 0) q else 0)
        var m = gheDay(r, mau); m = dienLai(m, "lai_toi", (laiJ(r) / 7.0 * hq).roundToLong() - daDua(r)); m = dienLai(m, "lai", (laiJ(r) / 7.0 * g).roundToLong() - daDua(r)); m = dienLai(m, "laituan", laiJ(r) * t - daDua(r))
        val o = listOf("{dd/mm}" to Lich.ng(NAY), "{thieu}" to { keThieu(r, g) }, "{thieu_tron}" to { keThieu(r, hq) }, "{thieu_toi}" to { keHen(r, hq) }, "{tuan_toi}" to tuanLe(hq), "{ngay}" to "$g", "{ngay_toi}" to "$hq", "{ngay_hen}" to if (q == null) "" else Lich.ng(r.H), "{tuan}" to "$t", "{le}" to if (g != 7 * t) " ${g - 7 * t} ngày" else "", "{tre_hen}" to if (q == null) "" else "${max(0, q)}", "{ten}" to r.D)
        o.forEach { (k, v) -> if (m.contains(k)) m = m.replace(k, if (v is Function0<*>) v.invoke().toString() else v.toString()) }
        return m.replace(Regex("[^\\S\\n]*\\{xuong\\}[^\\S\\n]*"), "\n").trim()
    }
    fun cau(r: Khach, k: String): String { val m = mauCau(r, k) ?: return ""; return xemMau(r, lay(m)) }
    /** các câu của bảng nhỏ cạnh cột số ngày */
    fun tinNho(r: Khach): List<CauNhan> {
        val ks = if (mauCau(r, "notoi") != null) listOf("notoi") else if (mauCau(r, "no") != null) listOf("hen", "no") else if (mauCau(r, "toi") != null) listOf("lai", "ngay", "toi") else if (mauCau(r, "hen") != null && mauCau(r, "gon") != null) listOf("hen", "gon") else listOf("hen", "lai", "ngay", "gon")
        val da = HashSet<String>(); return ks.mapNotNull { k -> val x = cau(r, k); if (x.isEmpty() || !da.add(x.replace(Regex("\\s+"), ""))) null else CauNhan(k, x) }
    }
    /** một tin gộp của bảng nhện: tròn tuần thì 2 dòng · dây chỉ ghi ở dòng cuối, ngày hôm nay chỉ ghi ở dòng đầu */
    fun tinNhen(r: Khach): List<CauNhan> {
        val c = tinNho(r); val n = soCuoi(r); val hn = Lich.ng(NAY)
        val l = c.map { if (it.khoa == "lai" && c[0].khoa == "lai" && mauCau(r, "tron") != null) CauNhan("tron", cau(r, "tron")) else it }
        val dau = l.firstOrNull()?.chu ?: ""; var dauMoi = dau
        return l.mapIndexed { i, x -> var t = x.chu; if (i < l.size - 1 && n.isNotEmpty()) t = t.replace(Regex("[ ,]*dây ?$n$"), ""); if (i == 0) dauMoi = t else if (dauMoi.startsWith(hn) && t.startsWith("$hn, ")) t = t.drop(hn.length + 2); CauNhan(x.khoa, t) }
    }

    // ── thêm, xoá
    private val NGAU = SecureRandom()
    fun maMoi(): String { val k = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"; while (true) { val m = String(CharArray(8) { k[NGAU.nextInt(31)] }); if (H.none { it.ma == m }) return m } }
    fun hangMoi(): Khach { val r = Khach(++dem); r.B = s(NAY); r.F = r.B; r.ma = maMoi(); return r }
    fun themDay(c: Khach): Khach {
        val g = c.D.trim().replace(Regex("\\d+$"), ""); var n = 1; H.forEach { x -> val q = x.D.trim(); if (q.startsWith(g)) q.drop(g.length).toIntOrNull()?.let { if (q.drop(g.length).all { d -> d.isDigit() }) n = max(n, it) } }
        val m = Khach(++dem); val b = c.ban(); m.C = b.C; m.D = g + (n + 1); m.E = b.E; m.I = b.I; m.J = b.J; m.K = b.K; m.L = b.L; m.vang = b.vang; m.zl = b.zl; m.fb = b.fb; m.B = s(NAY); m.F = m.B; m.duoi = c.id; m.ma = maMoi(); H.add(m); return m
    }
    fun doiTen(r: Khach, ten: String) { if (r.zl != null && tenGoc(r.zl) != tenGoc(ten) && tenGoc(r.D) != tenGoc(ten) && H.any { it !== r && it.zl == r.zl }) r.zl = null; r.D = ten }
    fun doiLoai(r: Khach, v: String) { if (v == "Knode") { if (kn(r) < 4) r.vang = 2 else { r.C = "K3"; r.vang = 1 } } else { r.C = v; r.vang = 0 }; laiTay.clear() }
}
