package com.v5boss.hoangboss

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min

/** hộp nhỏ ngay dưới chỗ bấm · neo = khung chỗ bấm, tính theo điểm của trang TCX */
class Hop(val loai: String, val neo: Rect, val r: Khach? = null, val a: Any? = null, val f: (Any?) -> Unit = {})
/** ô đang sửa tại chỗ */
class SuaO(val o: Rect, val dau: String, val mau: String, val nen: String, val co: Float = 14f, val can: Int = 0, val dam: Boolean = false, val so: Boolean = false, val max: Int = 200, val loc: (String, String) -> String = { _, m -> m }, val xong: (String) -> Unit)
class Nut16(val ten: String, var x: Float, var y: Float, var w: Float, var h: Float, var c: Float, var m: String)
class VienO(var w: Float = 1f, var dut: Boolean = true, var canh: String = "BR", var mau: String = "#000000")

/** trạng thái và việc của TCX: bảng, sửa, hoàn tác, lưu máy, đồng bộ · giao diện chỉ đọc từ đây và gọi vào đây */
class Tcx(val ctx: Context, mang: Mang = MangThat, val nen: CoroutineDispatcher = Dispatchers.IO, lichNay: () -> LocalDate = { LocalDate.now() }, gioNay: () -> java.time.LocalTime = { java.time.LocalTime.now() }) {
    val cai = ctx.getSharedPreferences("tcx", 0)
    val so = SoKhach(lichNay, gioNay)
    val kho = KhoWeb(mang) { m -> if (m != null) cai.edit().putString("cfg", m).apply(); m ?: cai.getString("cfg", null) }
    val db = DongBo(so, kho, nen)
    val sao = SaoLuu(File(ctx.filesDir, "sao_luu")); private val tepSo = File(ctx.filesDir, "tcx_so.bin")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var lan by mutableIntStateOf(0); private set                    // số lần bảng đổi, giao diện vẽ lại theo số này
    var man by mutableStateOf("cho")                                 // cho = đang mở · dn = đăng nhập · xong
    var dnLoi by mutableStateOf(""); var dnCho by mutableStateOf(false)
    var tt by mutableStateOf("dang"); var ttChu by mutableStateOf(""); var ttLuc by mutableStateOf("")
    var o by mutableStateOf("D"); var vung by mutableStateOf<IntArray?>(null)
    var hop by mutableStateOf<Hop?>(null); var sua by mutableStateOf<SuaO?>(null); var bao by mutableStateOf("")
    var cuon by mutableStateOf<Pair<Int, Int>?>(null)               // tới hàng của khách nào · 0 = lên đầu bảng, 1 = vừa đủ thấy
    var nhen by mutableStateOf(false); var moNhom by mutableStateOf<Set<String>?>(null); var moKh by mutableStateOf<Set<Int>>(emptySet()); var nho by mutableStateOf(0)
    var suaMau by mutableStateOf("")                                 // câu nhắn đang sửa mẫu: "mã khách|loại câu"
    var che by mutableStateOf(cai.getBoolean("che", false)); var moTim by mutableStateOf(false)
    var an by mutableStateOf(cai.getStringSet("an", emptySet())!!.toSet()); var vien = VienO(); var anTran by mutableStateOf(cai.getBoolean("anTran", false))
    val nut16 = LinkedHashMap<String, Nut16>()                        // chỉ nút nào Boss đã chỉnh
    var ds: List<Khach> = emptyList(); private var dsLan = -1
    val lap = LapTop(this)
    private var hgBao: Job? = null; private var hgLuu: Job? = null; private var hgGui: Job? = null; private var hgNhip: Job? = null

    init {
        so.sap = cai.getString("sap", "D")!!; docMap("mau").forEach { (k, v) -> so.mau[k] = v }
        so.maiNgay = cai.getString("maiNgay", "")!!; docMap("mai").forEach { (k, v) -> so.mai[k] = v }; docMap("maiF").forEach { (k, v) -> so.maiF[k] = v }
        runCatching { val v = JSONObject(cai.getString("vien", "") ?: ""); vien = VienO(v.getDouble("w").toFloat(), v.getBoolean("dut"), v.getString("canh"), v.getString("mau")) }
        runCatching { val a = JSONArray(cai.getString("nut", "[]")); for (i in 0 until a.length()) { val q = a.getJSONArray(i); nut16[q.getString(0)] = Nut16(q.getString(0), q.getDouble(1).toFloat(), q.getDouble(2).toFloat(), q.getDouble(3).toFloat(), q.getDouble(4).toFloat(), q.getDouble(5).toFloat(), q.getString(6)) } }
        db.nhan = { l, dau -> if (!dau && dangBan()) false else { ghepVao(so, l); if (so.chon == 0) so.chon = so.hien().firstOrNull()?.id ?: 0; ve(); true } }
    }
    private fun docMap(k: String): Map<String, String> = runCatching { val o = JSONObject(cai.getString(k, "{}")!!); o.keys().asSequence().associateWith { o.getString(it) } }.getOrDefault(emptyMap())
    private fun chuMap(m: Map<String, String>) = JSONObject(m as Map<*, *>).toString()
    fun luuCai() { cai.edit().putString("sap", so.sap).putString("mau", chuMap(so.mau)).putString("maiNgay", so.maiNgay).putString("mai", chuMap(so.mai)).putString("maiF", chuMap(so.maiF)).putStringSet("an", an).putBoolean("anTran", anTran).putBoolean("che", che)
        .putString("vien", JSONObject().put("w", vien.w.toDouble()).put("dut", vien.dut).put("canh", vien.canh).put("mau", vien.mau).toString())
        .putString("nut", JSONArray().also { a -> nut16.values.forEach { a.put(JSONArray().put(it.ten).put(it.x.toDouble()).put(it.y.toDouble()).put(it.w.toDouble()).put(it.h.toDouble()).put(it.c.toDouble()).put(it.m)) } }.toString()).apply() }

    fun chon(): Khach? = so.R(so.chon)
    fun hang(): List<Khach> { if (dsLan != lan) { ds = so.hien(); dsLan = lan }; return ds }
    fun ve() { lan++ }
    fun dangBan() = sua != null || hop?.loai in listOf("infor", "tien", "lich", "gio", "hoi", "del", "nut16", "mkweb") || suaMau.isNotEmpty() || dangKeo
    var dangKeo = false
    var toiHen by mutableStateOf("")                                // bấm vào thông báo hẹn: tới đúng khách đó
    fun tat() { hop = null }
    fun canBao(t: String) { bao = t; hgBao?.cancel(); hgBao = scope.launch { delay(4500); bao = "" } }

    // ── hoàn tác
    private val lui = ArrayDeque<() -> Unit>()
    fun nhoLai() { bao = ""; val b = so.H.map { it.ban() }; val c = so.chon; val m = HashMap(so.mai); val mf = HashMap(so.maiF); lui.addLast { so.H = b.toMutableList(); so.chon = c; so.mai = m; so.maiF = mf; so.laiTay.clear() }; if (lui.size > 60) lui.removeFirst() }
    fun hoanTac() { val f = lui.removeLastOrNull() ?: return; f(); vung = null; tat(); nho = 0; ve(); luu() }
    fun luiThem(f: () -> Unit) { lui.addLast(f) }
    /** sửa sổ: nhớ để hoàn tác, làm, vẽ lại, lưu máy, gửi web */
    fun doi(f: () -> Unit) { nhoLai(); f(); ve(); luu() }
    fun luu() { luuCai(); hgLuu?.cancel(); hgLuu = scope.launch { delay(350); luuMay() }; if (xongDau) { hgGui?.cancel(); hgGui = scope.launch { delay(1000); luot() } }; HenGio.dat(this) }

    // ── bản trong máy
    private suspend fun luuMay() { val k = kho.khoa ?: return; if (man != "xong" || so.H.isEmpty() && db.dau.isEmpty()) return; val s = db.goiMay(); withContext(nen + NonCancellable) { runCatching { ghiChac(tepSo, Ma.dong(s.toByteArray(), k)) } } }
    private suspend fun moMay(): Boolean { val k = kho.khoa ?: return false; if (!tepSo.exists()) return false; val s = withContext(nen) { runCatching { String(Ma.mo(tepSo.readBytes(), k)) }.getOrNull() } ?: return false; return runCatching { db.moMay(s); true }.getOrDefault(false) }

    // ── vào · ra
    private var daMo = false; var xongDau = false; private set
    fun mo() { if (daMo) { nhip(); return }; daMo = true
        scope.launch { val c = withContext(nen) { Ma.layMay(cai.getString("may", null)) }; if (c == null) { man = "dn"; return@launch }
            val vaoDuoc = withContext(nen) { runCatching { kho.nhap(JSONObject(c)) }.isSuccess }; if (!vaoDuoc) { man = "dn"; return@launch }
            if (moMay()) { vaoBang(); nhip() } else { dnCho = true; man = "dn"; tiep { } } } }
    fun vao(nhap: String) { if (dnCho || nhap.isEmpty()) return; dnCho = true; dnLoi = ""; scope.launch { tiep { try { kho.vao(nhap) } catch (e: IOException) { val g = cai.getString("goi", null); if (g == null || !tepSo.exists()) throw e; kho.vaoTrongMay(g, nhap) } } } }
    private suspend fun tiep(f: () -> Unit) {
        try { withContext(nen) { f(); val s = Ma.catMay(kho.xuat().toString()); cai.edit().putString("may", s).putString("goi", kho.goiCu).apply() }
            if (so.H.isEmpty()) moMay(); val co = db.xong1; if (!co) { db.motLuot(); db.xong1 = true; ttLuc = gioPhut(); tt = "on" }; vaoBang(); nhip()
        } catch (e: CancellationException) { throw e } catch (e: Exception) { man = "dn"; dnLoi = if (e is IOException) "Chưa nối được mạng, bấm ✓ để thử lại" else e.message ?: "Chưa mở được" } finally { dnCho = false } }
    private fun vaoBang() { xongDau = true; if (so.R(so.chon) == null) so.chon = so.hien().firstOrNull()?.id ?: 0; man = "xong"; ve(); scope.launch { luuMay(); val k = kho.khoa ?: return@launch; val s = db.goiMay(); val n = so.H.size; withContext(nen) { runCatching { sao.banNgay(s, n, k) } } } }
    fun dangXuat() { scope.launch { luot(); if (db.conCho()) { canBao("Còn chỗ chưa lên web, chưa đăng xuất"); return@launch }
        hgNhip?.cancel(); hgLuu?.cancel(); hgGui?.cancel(); luuMay(); cai.edit().remove("may").apply(); kho.quen(); so.H.clear(); so.chon = 0; lui.clear(); db.dau.clear(); db.vCu = 0; db.xong1 = false; xongDau = false; nhen = false; dnLoi = ""; man = "dn"; HenGio.dat(this@Tcx) } }
    /** nút đỏ: đưa chỗ vừa sửa lên web rồi về trang chủ · chưa có mạng vẫn về được vì máy đã giữ một bản, có mạng thì gửi tiếp */
    fun veNha(xong: () -> Unit) { scope.launch { tat(); nhen = false; nho = 0; if (man == "xong") { luuMay(); if (db.conCho()) withTimeoutOrNull(4000) { luot() } }; xong() } }
    fun nghi() { hgNhip?.cancel(); hgNhip = null; if (man == "xong") scope.launch { luuMay(); if (db.conCho()) luot() } }

    // ── nhịp đồng bộ
    private var dangLuot = false; private var soiGoi = false
    fun nhip() { if (hgNhip?.isActive == true || !xongDau) return; hgNhip = scope.launch { while (true) { sangNgay(); luot(); delay(6000) } } }
    private var phutCu = -1
    private fun sangNgay() { val d = so.lichNay(); if (d != so.NAY) { so.NAY = d; so.xepLai(); so.laiTay.clear(); ve() }; val p = so.phutNay(); if (p != phutCu) { phutCu = p; if (so.moMai().values.any { it != "1" }) ve() } }
    suspend fun luot() {
        if (dangLuot || !xongDau) return; dangLuot = true; if (tt != "dung") tt = if (tt == "on") "on" else "dang"
        try { if (!soiGoi) { if (withContext(nen) { kho.goiDoi() }) { cai.edit().remove("may").apply(); xongDau = false; hgNhip?.cancel(); dnLoi = "Mật khẩu web đã đổi, gõ số mới"; man = "dn"; return }; soiGoi = true }
            val truoc = db.vCu; val d = db.motLuot(); if (d != null) { tt = "dung"; ttChu = d } else { tt = "on"; ttLuc = gioPhut() }; if (db.vCu != truoc) { hgLuu?.cancel(); hgLuu = scope.launch { delay(350); luuMay() } }
        } catch (e: CancellationException) { throw e } catch (e: IOException) { tt = "loi"; ttChu = "Chưa nối được mạng, chỗ vừa sửa giữ trong máy" } catch (e: Exception) { tt = "loi"; ttChu = e.message ?: "Chưa đồng bộ được" } finally { dangLuot = false }
    }
    fun cuDongBo() { db.choMat = true; scope.launch { luot() } }
    fun taiLai() { scope.launch { so.xepLai(); so.laiTay.clear(); ve(); luot() } }
    fun gioPhut() = so.gioNay().format(DateTimeFormatter.ofPattern("HH:mm"))
    fun nenLam(f: suspend CoroutineScope.() -> Unit) = scope.launch(block = f)
    fun doiMk(moi: String, xong: (String?) -> Unit) { scope.launch { try { withContext(nen) { val cu = kho.datMk(moi); cai.edit().putString("goiTruoc_${System.currentTimeMillis()}", cu).putString("goi", kho.goiCu).putString("may", Ma.catMay(kho.xuat().toString())).apply() }; xong(null) } catch (e: CancellationException) { throw e } catch (e: Exception) { xong(if (e is IOException) "Chưa nối được mạng" else e.message) } } }

    // ── bấm bảng
    fun doiChon(id: Int) { if (id != so.chon) so.laiTay.clear(); so.chon = id }
    private fun boTim() { so.loc = ""; so.tim = ""; moTim = false }
    fun xep(v: String) { so.gom = ""; so.gomS = null; so.sap = v; so.xepLai(); so.boDuoi(); so.loc = ""; vung = null; ve(); luu(); cuon = -1 to 0 }
    /** bấm UUID: xếp A–Z, kéo dây đầu của khách lên đầu bảng */
    fun xepTen(r: Khach) { val x = so.dayDau(r); so.gom = ""; so.gomS = null; so.sap = "D"; so.xepLai(); so.boDuoi(); boTim(); vung = null; o = "u"; doiChon(x.id); ve(); luuCai(); cuon = x.id to 0 }
    fun gomSdt(r: Khach) { val g = if (r.I.isNotEmpty() && so.kn(r) < 4) so.H.filter { it.I == r.I && so.kn(it) < 4 && it.D.isNotEmpty() } else listOf(r); so.gom = if (g.size > 1) r.I else ""; so.gomS = g.map { it.id }; so.xepLai(); so.sap = "D"; boTim(); vung = null; o = "u"; val d = so.hien().firstOrNull { it.id in so.gomS!! } ?: r; doiChon(d.id); ve(); luuCai(); cuon = d.id to 0 }
    fun toiHang(id: Int) { doiChon(id); val r = so.R(id); if (r != null && so.loc.isNotEmpty() && so.loc != so.loai(r)) so.loc = ""; if (so.tim.isNotEmpty()) { so.tim = ""; moTim = false }; ve(); cuon = id to 0 }
    fun chonO(r: Khach, c: String) { o = c; vung = null; if (c != "I" || so.gomS?.contains(r.id) != true) so.gomS = null; if (r.id != so.chon) doiChon(r.id); ve() }
    fun locLoai(k: String) { so.loc = if (so.loc == k) "" else k; so.xepLai(); vung = null; ve(); cuon = -1 to 0 }
    fun timTen(t: String) { so.tim = t; ve() }

    fun themDay() { val c = chon() ?: return; if (so.H.size >= DEM_GOC) return canBao("Đã đủ $DEM_GOC hàng"); nhoLai(); val m = so.themDay(c); so.gomS?.let { so.gomS = it + m.id }; vung = null; doiChon(m.id); ve(); if (m !in hang()) { boTim(); ve() }; luu(); cuon = m.id to 1 }
    fun themKhach(): Khach? { if (so.H.size >= DEM_GOC) { canBao("Đã đủ $DEM_GOC hàng"); return null }; nhoLai(); val m = so.hangMoi(); so.H.add(m); boTim(); vung = null; toiHang(m.id); luu(); return m }
    fun chenDuoi(q: Khach) { if (so.H.size >= DEM_GOC) return canBao("Đã đủ $DEM_GOC hàng"); nhoLai(); val m = so.hangMoi(); m.duoi = q.id; m.C = q.C; so.H.add(m); vung = null; doiChon(m.id); ve(); luu(); cuon = m.id to 1 }
    fun xoaHang(r: Khach, tam: Boolean) { doi { if (tam) { r.C = "K4"; r.vang = 0; so.laiTay.clear() } else { val l = hang(); val i = l.indexOf(r); so.H.remove(r); so.chon = (l.getOrNull(i + 1) ?: l.getOrNull(i - 1))?.id ?: 0 } } }
    private var dongLuc = 0L
    /** cộng 7 ngày, xoá hẹn · null = hàng này không đóng tuần được · chạm liền hai cái chỉ tính một */
    fun dong1(r: Khach, moiLoai: Boolean = false): Pair<String, String>? { val f = so.doc(r.F) ?: return null; if (!moiLoai && so.kn(r) > 2) return null; val t = System.currentTimeMillis(); if (t - dongLuc < 700) return "" to ""; dongLuc = t; val cu = r.F; val m = f.plusDays(7); doi { r.F = so.s(m); r.H = ""; so.moMai().remove(so.khoaMai(r)) }; moKh = moKh - r.id; if (nho == r.id) nho = 0; return Lich.ng(cu) to Lich.ng(m) }
    fun datMai(r: Khach, b: String?) { val cu = so.moMai()[so.khoaMai(r)]; so.datMai(r, b); moKh = moKh - r.id; ve(); luu(); luiThem { so.datMai(r, cu); ve() } }
    fun hetDay() { val r = chon() ?: return; val du = so.het == r.id; if (!du) { if (so.cung(r).size > so.bonDay(r).size) { so.het = r.id; anTran = false } else anTran = !anTran } else so.het = 0; luuCai(); ve() }

    // ── vùng chọn
    fun duyet(f: (Khach, String) -> Unit) { val v = vung ?: return; val l = hang(); val cs = cot(); for (i in min(v[0], v[2])..max(v[0], v[2])) for (j in min(v[1], v[3])..max(v[1], v[3])) { val r = l.getOrNull(i) ?: continue; f(r, cs.getOrNull(j) ?: continue) } }
    fun cot() = listOf("D", "E", "F", "G", "H", "B", "u").filter { it !in an }
    fun coVung() = vung?.let { it[0] != it[2] || it[1] != it[3] } ?: false
    fun giaTri(r: Khach, c: String) = when (c) { "D" -> r.D; "E" -> if (r.E != 0L) tien(r.E) else ""; "F" -> r.F; "H" -> r.H; "B" -> r.B; "u" -> r.ma; else -> "${so.G(r) ?: ""}" }
    class Cong(val S: Long, val m: Int, val d: Int)
    fun tinhVung(): Cong { var S = 0L; var m = 0; var gs = 0L; var g = 0; var d = 0; duyet { r, c -> if (c == "E") { S += r.E; m++ }; if (c == "G") so.G(r)?.let { gs += it; g++ }; if (c == "G" || giaTri(r, c).isNotEmpty()) d++ }; return if (m > 0) Cong(S, m, d) else Cong(gs, g, d) }
    fun chuTong(): String { val r = chon(); if (coVung()) { val q = tinhVung(); val v = vung!!; return if (q.m > 0) tien(q.S) else "${kotlin.math.abs(v[2] - v[0]) + 1} hàng" }; return if (r == null) "" else tien(so.cung(r).sumOf { it.E }) }
    fun oXoaDuoc(): List<Pair<Khach, String>> { val l = ArrayList<Pair<Khach, String>>(); duyet { r, c -> if (c in "DEFHB" && giaTri(r, c).isNotEmpty()) l.add(r to c) }; return l }
    fun xoaTrang(l: List<Pair<Khach, String>>) = doi { l.forEach { (r, c) -> when (c) { "E" -> { r.E = 0; r.J = 0 }; "D" -> r.D = ""; "F" -> r.F = ""; "H" -> r.H = ""; "B" -> r.B = "" } }; so.laiTay.clear() }

    // ── bản dự phòng, file ra
    fun catBan(xong: suspend () -> Unit = {}) { val k = kho.khoa ?: return; val s = db.goiMay(); val n = so.H.size; scope.launch { withContext(nen) { runCatching { sao.cat(s, n, k) } }; xong() } }
    /** thay bảng bằng bản dự phòng: khách nào khác thì lượt đồng bộ sau đưa lên web như Boss vừa sửa tay */
    fun moBan(ten: String) { val k = kho.khoa ?: return; scope.launch { val s = try { withContext(nen) { sao.doc(ten, k) } } catch (e: LoiTcx) { canBao(e.message!!); return@launch }; catBan { nhoLai(); thayBang(s); ve(); luu() } } }
    private fun thayBang(s: String) { val a = JSONObject(s).getJSONArray("khach"); val cu = so.H.associateBy { it.ma }; val l = ArrayList<Khach>(); for (i in 0 until a.length()) { val x = a.getJSONObject(i); val r = Khach(cu[x.optString("A")]?.id ?: ++so.dem); DoiKhach.veApp(x, r); x.optJSONArray("dua")?.let { r.duaF = it.optString(0); r.duaT = it.optLong(1) }; r.tra = x.optString("tra", ""); l.add(r) }; so.H = l; so.xepLai(); if (chon() == null) so.chon = so.hien().firstOrNull()?.id ?: 0; so.laiTay.clear(); vung = null }
    fun chuJson(): String { val k = JSONArray(); so.H.forEach { k.put(DoiKhach.raWeb(it, db.dau[Ma.idCua(it.ma)]?.o)) }; return JSONObject().put("khach", k).toString() }
    fun gioTen(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))

    companion object { @Volatile private var mot: Tcx? = null; fun lay(c: Context) = mot ?: synchronized(this) { mot ?: Tcx(c.applicationContext).also { mot = it } } }
}

/** ra lệnh cho TCX trên Lap: đủ như hộp ⚡ của TCX WEB */
class LapTop(val t: Tcx) {
    class NutLenh(val b: String, val luc: Long, val v: Long = 0, var den: Long = 0, val chu: String = "", val gio: Long = 0) { fun voi(b: String, den: Long) = NutLenh(b, luc, v, den, chu, gio) }
    var lap by mutableStateOf(JSONObject()); var loi by mutableStateOf(""); var nhip by mutableIntStateOf(0); val nut = HashMap<String, NutLenh>()
    private var cho: JSONObject? = null; private var choV = 0L; private var choLuc = 0L; private var hgGui: Job? = null; private var hgDoc: Job? = null; private var hgVe: Job? = null; val menuLoi = HashMap<String, Pair<String, Long>>(); private var mo = false
    private fun nay() = System.currentTimeMillis()
    fun on() = nay() - lap.optLong("luc") < 90000
    fun moHop() { mo = true; hgDoc?.cancel(); hgDoc = t.nenLam { while (true) { doc(); delay(3000) } }; if (hgVe?.isActive != true) hgVe = t.nenLam { while (mo || nut.values.any { it.b == "cho" }) { xet(); nhip++; delay(200) } } }
    fun dongHop() { mo = false; hgDoc?.cancel(); boHoi(null) }
    private suspend fun doc() { try { lap = withContext(t.nen) { t.kho.lap() }; loi = "" } catch (e: CancellationException) { throw e } catch (e: Exception) { loi = "Chưa đọc được" }; xet(); nhip++ }
    fun boHoi(tru: String?) { nut.keys.filter { it != tru && nut[it]!!.b == "hoi" }.forEach { nut.remove(it) } }
    private fun gui(l: String, bat: Boolean, den: Long = 0) { val v = nay(); nut[l] = NutLenh("gui", v, v, den); nhip++; t.nenLam { try { withContext(t.nen) { t.kho.lenh(l, bat, v) } } catch (e: CancellationException) { throw e } catch (e: Exception) { if (nut[l]?.v == v) { nut[l] = NutLenh("loi", nay(), chu = "Chưa gửi được"); nhip++ } } } }
    fun cham(l: String) { boHoi(l); val o = nut[l]; if (o?.b in listOf("cho", "gui", "dem", "hoi")) { nhip++; return }; if (!on()) { nhip++; return }; if (l == "giu") gui("giu", !lap.optBoolean("giu")) else nut[l] = NutLenh("hoi", nay()); nhip++ }
    fun huy(l: String) { nut.remove(l); nhip++ }
    /** Lap tắt wifi sau khi nhận 3 giây nên điện thoại đếm trước 7 giây, cộng lại đủ 10 */
    fun ok(l: String) { val o = nut[l] ?: return; if (nay() - o.luc < 350) return; if (l == "wifiTat") nut[l] = NutLenh("cho", nay(), den = nay() + 10000) else gui(l, false); nhip++ }
    private fun xet() { val n = nay(); val kq = lap.optJSONObject("kq") ?: JSONObject()
        nut.toMap().forEach { (l, o) ->
            if (o.b == "cho" && n >= o.den - 3000) { if (n > o.den) nut[l] = NutLenh("loi", n, chu = "Chưa gửi, bấm lại") else gui(l, false, o.den) }
            else if ((o.b == "gui" || o.b == "dem") && kq.optLong("v") == o.v && o.v > 0) { val ok = kq.optBoolean("ok") || kq.optInt("ok") == 1; val lo = kq.optString("loi", "")
                if (l == "giu") { if (ok) nut.remove(l) else nut[l] = NutLenh("loi", n, chu = lo.ifEmpty { "Không làm được" }) }
                else if (!ok) nut[l] = NutLenh("loi", n, chu = if (Regex("Hu[ỷỹ]|H[uủ]y", RegexOption.IGNORE_CASE).containsMatchIn(lo)) "Hủy tại máy" else lo.ifEmpty { "Không làm được" })
                else if (kq.optBoolean("cho") || kq.optInt("cho") == 1) { if (o.b == "gui") nut[l] = o.voi("dem", min(n + 10000, max(n, kq.optLong("luc", n) + 10000))) }
                else if (o.den == 0L || n >= o.den) nut[l] = NutLenh("xong", n, gio = kq.optLong("luc", n)) }
            else if (o.b == "gui" && n - o.luc > 25000) nut[l] = NutLenh("loi", n, chu = "Lap chưa nhận")
            else if (o.b == "dem" && n > o.den + 6000) nut[l] = NutLenh("xong", n, gio = o.den)
            else if (o.b == "loi" && n - o.luc > 5000) nut.remove(l) else if (o.b == "xong" && n - o.luc > 60000) nut.remove(l) }
        if (lap.optLong("luc") > 0) { if (!lap.optBoolean("giu")) t.cai.edit().remove("lapGiu").apply() else if (kq.optString("lenh") == "giu" && kq.optLong("luc") > 0) t.cai.edit().putLong("lapGiu", kq.optLong("luc")).apply() }
        val c = cho; if (c != null && choV > 0) { if ((lap.optJSONObject("menu")?.optLong("v") ?: 0) >= choV) { cho = null; choV = 0 } else if (n - choLuc > 25000) hong("Lap chưa nhận") }
        menuLoi.entries.removeAll { it.value.second < n } }
    fun giuTu() = t.cai.getLong("lapGiu", 0)
    private fun hong(s: String) { cho?.keys()?.forEach { menuLoi[it] = s to nay() + 2500 }; cho = null; choV = 0; nhip++ }
    fun coMenu() = on() && lap.optJSONObject("menu")?.has("zalo") == true
    fun menu(w: String): JSONObject { val o = JSONObject((lap.optJSONObject("menu")?.optJSONObject(w) ?: JSONObject()).toString()); cho?.optJSONObject(w)?.let { c -> c.keys().forEach { o.put(it, c.get(it)) } }; return o }
    fun batTat(w: String) { val m = menu(w); if (!m.optBoolean("bat") && !m.optBoolean("du")) { menuLoi[w] = "Chưa soạn" to nay() + 2500; nhip++; return }; guiMenu(w, "bat", !m.optBoolean("bat")) }
    fun datGio(w: String, k: String, g: String) = guiMenu(w, k, g)
    private fun guiMenu(w: String, k: String, x: Any) { val c = cho ?: JSONObject().also { cho = it }; c.put(w, (c.optJSONObject(w) ?: JSONObject()).put(k, x)); choV = 0; choLuc = nay(); nhip++; hgGui?.cancel()
        hgGui = t.nenLam { delay(if (k == "bat") 60 else 900); val v = nay(); choV = v; choLuc = v; try { withContext(t.nen) { t.kho.menu(c, v) } } catch (e: CancellationException) { throw e } catch (e: Exception) { if (cho === c) hong("Chưa gửi được") } } }
}
