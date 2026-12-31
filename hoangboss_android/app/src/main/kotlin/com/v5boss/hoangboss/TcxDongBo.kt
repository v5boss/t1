package com.v5boss.hoangboss

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max

// TCX: khoá mã và đồng bộ sổ khách với web · khớp từng byte với tcx.html, app Mac và TCX.apk: bảng tcx_khach, nguon "tcx", AES-GCM, bên sửa sau cùng thắng
//   chỉ đụng dòng nguon "tcx", hai ô lệnh 41, 42 của nút ⚡ và gói mật khẩu (dòng 1) khi Boss đặt lại mật khẩu · không xoá dòng nào, không đụng nguồn khác

class LoiTcx(m: String) : Exception(m)

object Ma {
    fun tu(p: String, muoi: String, vong: Int): SecretKeySpec {      // PBKDF2 · tự làm bằng Mac để chữ có dấu vẫn ra đúng byte UTF-8 như web
        val m = Mac.getInstance("HmacSHA256"); m.init(SecretKeySpec(p.toByteArray(), "HmacSHA256"))
        m.update(muoi.toByteArray()); var u = m.doFinal(byteArrayOf(0, 0, 0, 1)); val k = u.copyOf()
        for (i in 1 until vong) { u = m.doFinal(u); for (j in 0 until 32) k[j] = (k[j].toInt() xor u[j].toInt()).toByte() }
        return SecretKeySpec(k, "AES")
    }
    fun dong(b: ByteArray, k: SecretKey): ByteArray { val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }; val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, iv)); return iv + c.doFinal(b) }
    fun mo(b: ByteArray, k: SecretKey): ByteArray { val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, b, 0, 12)); return c.doFinal(b, 12, b.size - 12) }
    fun dong(s: String, k: SecretKey): String = Base64.encodeToString(dong(s.toByteArray(), k), Base64.NO_WRAP)
    fun mo(s: String, k: SecretKey): String = String(mo(Base64.decode(s, Base64.DEFAULT), k))
    private val nho = HashMap<String, String>()
    fun idCua(ma: String): String = synchronized(nho) { nho.getOrPut(ma) {
        val u = MessageDigest.getInstance("SHA-256").digest("tcx-app:$ma".toByteArray()).copyOf(16); u[6] = (u[6].toInt() and 15 or 80).toByte(); u[8] = (u[8].toInt() and 63 or 128).toByte()
        val h = u.joinToString("") { "%02x".format(Locale.US, it) }; "${h.substring(0, 8)}-${h.substring(8, 12)}-${h.substring(12, 16)}-${h.substring(16, 20)}-${h.substring(20)}" } }

    // mật khẩu Boss đã gõ: khoá bằng chìa nằm trong máy (Android Keystore), không để chữ trần
    private fun chia(): SecretKey { val s = KeyStore.getInstance("AndroidKeyStore"); s.load(null); (s.getKey("tcx", null) as? SecretKey)?.let { return it }
        val g = KeyGenerator.getInstance("AES", "AndroidKeyStore"); g.init(KeyGenParameterSpec.Builder("tcx", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()); return g.generateKey() }
    fun catMay(s: String): String? = try { val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, chia()); Base64.encodeToString(c.iv + c.doFinal(s.toByteArray()), Base64.NO_WRAP) } catch (e: Exception) { null }
    fun layMay(s: String?): String? = try { s?.let { mo(it, chia()) } } catch (e: Exception) { null }
}

/** một khách ⇄ dạng web đọc */
object DoiKhach {
    private val NHOM = listOf("B", "C", "D", "F", "H", "I", "K", "L")
    private fun ch(o: JSONObject, k: String): String { val v = o.opt(k); return when (v) { null, JSONObject.NULL -> ""; is String -> v.trim(); is Number -> v.toString(); else -> "" } }
    private fun lay(r: Khach, k: String) = when (k) { "B" -> r.B; "C" -> r.C; "D" -> r.D; "F" -> r.F; "H" -> r.H; "I" -> r.I; "K" -> r.K; else -> r.L }.trim()
    fun dat(r: Khach, k: String, v: String) { when (k) { "B" -> r.B = v; "C" -> r.C = v; "D" -> r.D = v; "F" -> r.F = v; "H" -> r.H = v; "I" -> r.I = v; "K" -> r.K = v; "L" -> r.L = v } }
    fun maDung(m: String) = Regex("^[0-9A-Z]{8}$").matches(m)
    fun hopLe(r: Khach) = r.D.isNotBlank() && maDung(r.ma)
    /** dấu của khách: phần các bên cùng dùng */
    fun bam(r: Khach) = (NHOM.map { lay(r, it) } + listOf("${r.E}", "${r.J}", "${r.vang}", if (r.gop.isEmpty()) "" else r.gopJson().toString())).joinToString("\u0001")
    /** cu = bản đang có trên web: cột riêng của app Mac mà app này không biết thì để nguyên */
    fun raWeb(r: Khach, cu: JSONObject?): JSONObject {
        val o = if (cu != null) JSONObject(cu.toString()) else JSONObject().put("id", r.id).put("M", 0).put("x", JSONObject())
        NHOM.forEach { o.put(it, lay(r, it)) }; o.put("A", r.ma); o.put("ma", r.ma); 
        fun t(n: Long): String { return if (n == 0L) "" else tien(n) }
        o.put("E", t(r.E)); o.put("J", t(r.J))
        if (r.vang != 0) o.put("vang", r.vang) else o.remove("vang")
        o.put("gop", r.gopJson()); if (r.zl != null) o.put("zl", r.zl); if (r.fb.isNotEmpty() || !o.has("fb")) o.put("fb", r.fb)
        if (r.duaT != 0L) o.put("dua", JSONArray().put(r.duaF).put(r.duaT)); if (r.tra.isNotEmpty()) o.put("tra", r.tra)
        return o
    }
    fun veApp(o: JSONObject, r: Khach) { NHOM.forEach { dat(r, it, ch(o, it)) }; r.ma = ch(o, "A"); r.E = soNguyen(o.opt("E")); r.J = soNguyen(o.opt("J")); r.vang = soNguyen(o.opt("vang")).toInt(); r.docGop(o.optJSONArray("gop")); r.zl = o.optString("zl", "").ifEmpty { null }; r.fb = ch(o, "fb") }
    fun moi(o: JSONObject) = Khach(0).also { veApp(o, it) }
}

class Dau(var ma: String, var goc: String?, var v: Long, var thay: String?, var luc: Long, var o: JSONObject? = null)
class NhanWeb(val ma: String, val o: Khach?, val goc: JSONObject?)          // o = null: web đã xoá

interface Mang { fun goi(url: String, cach: String, dau: Map<String, String>, than: String?): Pair<Int, String> }
object MangThat : Mang {
    override fun goi(url: String, cach: String, dau: Map<String, String>, than: String?): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection; c.connectTimeout = 12000; c.readTimeout = 25000; c.requestMethod = cach; c.useCaches = false; dau.forEach { (k, v) -> c.setRequestProperty(k, v) }
        try { if (than != null) { c.doOutput = true; c.outputStream.use { it.write(than.toByteArray()) } }; val m = c.responseCode; val s = (if (m < 400) c.inputStream else c.errorStream)?.use { String(it.readBytes()) } ?: ""; return m to s } finally { c.disconnect() }
    }
}

/** nói chuyện với nơi chứa dữ liệu · mọi hàm chạy ở luồng nền */
class KhoWeb(private val mang: Mang, private val nhoCfg: (String?) -> String?) {
    private var url = ""; private var key = ""; private var email = ""; private var mk = ""; private var ve = ""; private var veLuc = 0L
    var khoa: SecretKeySpec? = null; private set
    var goiCu = ""; private set
    private fun hoc(d: String) {
        fun o(t: String): String { return Regex("$t:\"([^\"]*)\"").find(d)?.groupValues?.get(1) ?: throw LoiTcx("Không tìm thấy nơi chứa dữ liệu") }
        url = o("url").trimEnd('/'); key = o("key"); email = o("email") }
    private fun timCfg() {
        if (url.isNotEmpty()) return; val cu = nhoCfg(null)
        try { val (m, s) = mang.goi("https://hoangboss.com/tcx.html", "GET", emptyMap(), null); val d = if (m == 200) Regex("const CFG=\\{[^\\n]*").find(s)?.value else null; if (d != null) { hoc(d); nhoCfg(d); return } } catch (e: IOException) { if (cu == null) throw e }
        hoc(cu ?: throw LoiTcx("Không tìm thấy nơi chứa dữ liệu"))
    }
    private fun goiThang(duong: String, cach: String = "GET", than: String? = null, quyen: String? = null): String {
        val h = HashMap<String, String>(); h["apikey"] = key; if (quyen != null) h["Authorization"] = "Bearer $quyen"
        if (than != null) { h["Content-Type"] = "application/json"; if (quyen != null) h["Prefer"] = "resolution=merge-duplicates,return=minimal" }
        val (m, s) = mang.goi(url + duong, cach, h, than); if (m in 200..299) return s; if (m == 401) ve = ""
        throw LoiTcx(if (quyen != null) "Web trả lỗi $m" else if (m == 400) "Sai mật khẩu" else if (m == 429) "Thử sai nhiều lần, chờ 10 phút" else "Web trả lỗi $m")
    }
    private fun dangNhap(): String {
        if (ve.isNotEmpty() && System.currentTimeMillis() - veLuc < 45 * 60000) return ve
        ve = JSONObject(goiThang("/auth/v1/token?grant_type=password", "POST", JSONObject().put("email", email).put("password", mk).toString())).optString("access_token"); if (ve.isEmpty()) throw LoiTcx("Không đăng nhập được web"); veLuc = System.currentTimeMillis(); return ve
    }
    fun api(duong: String, cach: String = "GET", than: String? = null) = goiThang("/rest/v1/$duong", cach, than, dangNhap())
    private fun moGoi(goi: String, nhap: String): String = try { Ma.mo(goi, Ma.tu(nhap, "v5boss-tcx-web", 200000)) } catch (e: Exception) { throw LoiTcx("Sai mật khẩu") }
    private fun layGoi() = JSONArray(goiThang("/rest/v1/tcx_web?id=eq.1&select=goi", quyen = key)).optJSONObject(0)?.optString("goi") ?: ""
    /** mật khẩu Boss gõ mở gói lấy mật khẩu gốc, y như web */
    fun vao(nhap: String) { timCfg(); khoa = null; ve = ""; goiCu = layGoi(); mk = if (goiCu.isNotEmpty()) moGoi(goiCu, nhap) else nhap; dangNhap(); khoa = Ma.tu(mk, "v5boss-tcx-khach", 100000) }
    /** chưa có mạng: mở bằng gói nhớ trong máy, có mạng thì lượt đồng bộ sau tự đăng nhập */
    fun vaoTrongMay(goi: String, nhap: String) { hoc(nhoCfg(null) ?: throw LoiTcx("Chưa nối được mạng")); goiCu = goi; mk = if (goi.isNotEmpty()) moGoi(goi, nhap) else nhap; khoa = Ma.tu(mk, "v5boss-tcx-khach", 100000) }
    /** cất vào máy (khoá bằng Android Keystore) để lần sau mở thẳng, khỏi gõ lại */
    fun xuat(): JSONObject = JSONObject().put("mk", mk).put("goi", goiCu).put("k", Base64.encodeToString(khoa!!.encoded, Base64.NO_WRAP))
    fun nhap(o: JSONObject) { hoc(nhoCfg(null) ?: throw LoiTcx("Chưa có")); mk = o.getString("mk"); goiCu = o.getString("goi"); khoa = SecretKeySpec(Base64.decode(o.getString("k"), Base64.DEFAULT), "AES") }
    fun quen() { mk = ""; ve = ""; khoa = null; goiCu = "" }
    fun goiDoi() = goiCu.isNotEmpty() && layGoi().let { it.isNotEmpty() && it != goiCu }
    fun taiHet(loc: String): List<JSONObject> { val ra = ArrayList<JSONObject>(); var i = 0; while (true) { val a = JSONArray(api("tcx_khach?select=id,du_lieu,v,nguon&$loc&order=id.asc&limit=1000&offset=$i")); for (j in 0 until a.length()) ra.add(a.getJSONObject(j)); if (a.length() < 1000) return ra; i += 1000 } }
    fun dua(ds: List<JSONObject>) = ds.chunked(200).forEach { l -> api("tcx_khach", "POST", JSONArray(l).toString()) }
    fun lap(): JSONObject = try { JSONObject(Ma.mo(JSONArray(api("tcx_web?id=eq.40&select=goi,v")).getJSONObject(0).getString("goi"), khoa!!)) } catch (e: IOException) { throw e } catch (e: LoiTcx) { throw e } catch (e: Exception) { JSONObject() }
    private fun oLenh(id: Int, o: JSONObject, v: Long) { api("tcx_web", "POST", JSONArray().put(JSONObject().put("id", id).put("goi", Ma.dong(o.toString(), khoa!!)).put("v", v)).toString()) }
    fun lenh(l: String, bat: Boolean, v: Long) { if (l !in listOf("giu", "ngu", "wifiTat", "tatMay") || v <= 0) throw LoiTcx("Không có lệnh này"); oLenh(41, JSONObject().put("lenh", l).put("bat", bat).put("v", v), v) }
    fun menu(m: JSONObject, v: Long) { if (m.length() == 0 || v <= 0) throw LoiTcx("Không có gì để gửi"); oLenh(42, JSONObject().put("o", 42).put("menu", m).put("v", v), v) }
    /** đặt lại mật khẩu web: gói lại mật khẩu gốc đang giữ bằng số mới, mở thử đúng rồi mới ghi, ghi xong đọc lại so · khách để nguyên */
    fun datMk(moi: String): String {
        if (!Regex("^[0-9]{6,10}$").matches(moi)) throw LoiTcx("Mật khẩu phải là 6–10 chữ số"); if (goiCu.isEmpty() || mk.isEmpty()) throw LoiTcx("Web này chưa có gói mật khẩu")
        val g = Ma.dong(mk, Ma.tu(moi, "v5boss-tcx-web", 200000)); if (moGoi(g, moi) != mk) throw LoiTcx("Không gói được, chưa đổi gì")
        val cu = layGoi(); api("tcx_web", "POST", JSONArray().put(JSONObject().put("id", 1).put("goi", g).put("v", System.currentTimeMillis())).toString())
        if (layGoi() != g) throw LoiTcx("Web chưa nhận, mật khẩu cũ vẫn dùng"); goiCu = g; return cu
    }
}

/** đồng bộ: chép theo cầu nối của tcx.html */
class DongBo(val so: SoKhach, val kho: KhoWeb, private val nen: CoroutineDispatcher = Dispatchers.IO, private val gio: () -> Long = { System.currentTimeMillis() }) {
    val dau = HashMap<String, Dau>(); var vCu = 0L; var xong1 = false; var choMat = false
    /** đưa chỗ sửa từ web vào bảng · trả false = bảng đang bận, lượt sau làm lại */
    var nhan: (List<NhanWeb>, Boolean) -> Boolean = { l, _ -> ghepVao(so, l); true }

    fun layGan() = so.H.filter { DoiKhach.hopLe(it) }.associateBy { Ma.idCua(it.ma) }
    fun ghiThay(gan: Map<String, Khach>, luc: Long) {
        gan.forEach { (id, r) -> val b = DoiKhach.bam(r); val d = dau[id]; if (d == null) dau[id] = Dau(r.ma, null, 0, b, luc) else if (d.thay != b) { d.thay = b; d.luc = luc } }
        dau.forEach { (id, d) -> if (id !in gan && d.thay != null) { d.thay = null; d.luc = luc } }
    }
    fun conCho(): Boolean { ghiThay(layGan(), gio()); return dau.values.any { it.thay != it.goc } }
    private fun matNhieu(n: Int, tong: Int) = n > 10 && n * 5 > tong
    private class Xa(val id: String, val v: Long, val o: JSONObject?, val k: Khach?)

    /** trả về câu báo dừng, null = xong */
    suspend fun motLuot(): String? {
        ghiThay(layGan(), gio()); val khoa = kho.khoa ?: throw LoiTcx("Chưa đăng nhập"); val v0 = max(0L, vCu - 600000); val daCo = dau.mapValues { it.value.v }      // nhìn lại 10 phút: máy khác đồng hồ chậm vẫn không sót
        var hong = 0; var vMax = vCu; var tongTai = 0
        val xa = withContext(nen) { val ds = kho.taiHet("nguon=eq.tcx&v=gt.$v0"); tongTai = ds.size; ds.mapNotNull { d -> val v = soNguyen(d.opt("v")); vMax = max(vMax, v); val id = d.getString("id"); if (daCo[id] == v) return@mapNotNull null
            val dl = d.optString("du_lieu", ""); if (d.isNull("du_lieu") || dl.isEmpty()) return@mapNotNull Xa(id, v, null, null); try { val o = JSONObject(Ma.mo(dl, khoa)); Xa(id, v, o, DoiKhach.moi(o)) } catch (e: Exception) { hong++; null } } }
        if (hong > 0 && hong == tongTai) throw LoiTcx("Không mở được dữ liệu trên web, mật khẩu đã đổi?")
        val gan = layGan(); ghiThay(gan, gio()); val vao = ArrayList<NhanWeb>(); val vaoXa = ArrayList<Xa>(); val giu = HashSet<String>()
        for (x in xa) {
            val cu = dau[x.id]; val co = x.id in gan; val doi = cu != null && cu.goc != null && cu.thay != cu.goc
            if (x.o == null || x.k == null) {
                if (!co || cu == null) { dau.remove(x.id); continue }
                if (cu.goc == null || doi && cu.luc > x.v) { cu.v = x.v; cu.goc = "xoa"; continue }                 // máy này vừa sửa sau đó: giữ khách, gửi lại
                vao.add(NhanWeb(cu.ma, null, null)); vaoXa.add(x); giu.add(x.id); continue
            }
            val b = DoiKhach.bam(x.k); if (cu != null) cu.o = x.o
            if (co && cu != null && b == cu.thay) { cu.goc = b; cu.v = x.v; continue }
            if (doi && cu!!.luc > x.v) { cu.v = x.v; continue }                                                       // máy này sửa hoặc xoá sau cùng: gửi đè
            if (!DoiKhach.hopLe(x.k) || Ma.idCua(x.k.ma) != x.id) continue
            vao.add(NhanWeb(x.k.ma, x.k, x.o)); vaoXa.add(x); giu.add(x.id)
        }
        val gui = ArrayList<String>(); val xoa = ArrayList<String>(); dau.forEach { (id, d) -> if (id !in giu && d.thay != d.goc) (if (d.thay != null) gui else xoa).add(id) }
        val mat = vao.count { it.o == null }; val tong = max(dau.size, 1)
        if (xong1 && !choMat && matNhieu(max(xoa.size, mat), tong)) return if (xoa.size >= mat) "${xoa.size} khách mất khỏi bảng cùng lúc" else "Web vừa xoá $mat khách cùng lúc"
        choMat = false
        if (vao.isNotEmpty()) {
            if (!nhan(vao, !xong1)) return null
            val moi = layGan(); vaoXa.forEach { x -> val r = moi[x.id]; if (r != null && x.o != null) { val b = DoiKhach.bam(r); dau[x.id] = Dau(r.ma, b, x.v, b, gio(), x.o) } else if (x.o == null && r == null) dau.remove(x.id) }
        }
        val v2 = max(gio(), vMax + 1); val b2 = HashMap<String, String>()
        val goi = gui.mapNotNull { id -> val r = gan[id] ?: return@mapNotNull null; b2[id] = DoiKhach.bam(r); id to DoiKhach.raWeb(r, dau[id]?.o).toString() }
        if (goi.isNotEmpty() || xoa.isNotEmpty()) withContext(nen) { kho.dua(goi.map { (id, s) -> JSONObject().put("id", id).put("du_lieu", Ma.dong(s, khoa)).put("v", v2).put("nguon", "tcx") } + xoa.map { JSONObject().put("id", it).put("du_lieu", "").put("v", v2).put("nguon", "tcx") }) }
        b2.forEach { (id, b) -> dau[id]?.let { it.goc = b; it.v = v2 } }; goi.forEach { (id, s) -> dau[id]?.o = JSONObject(s) }
        xoa.forEach { if (dau[it]?.thay == null) dau.remove(it) else { dau[it]!!.goc = null; dau[it]!!.v = v2 } }
        vCu = max(vMax, if (goi.isNotEmpty() || xoa.isNotEmpty()) v2 else 0); return null
    }

    // ── bản trong máy, khoá bằng khoá dữ liệu: mất mạng, hết pin hay bị tắt giữa chừng cũng không mất chỗ vừa sửa
    fun goiMay(): String {
        ghiThay(layGan(), gio()); val o = JSONObject().put("vCu", vCu).put("chon", so.R(so.chon)?.ma ?: ""); val k = JSONArray(); so.H.forEach { r -> k.put(DoiKhach.raWeb(r, null).put("duoi", so.R(r.duoi)?.ma ?: "")) }; o.put("khach", k)
        val d = JSONObject(); dau.forEach { (id, x) -> d.put(id, JSONObject().put("ma", x.ma).put("goc", x.goc ?: JSONObject.NULL).put("v", x.v).put("thay", x.thay ?: JSONObject.NULL).put("luc", x.luc).put("o", x.o ?: JSONObject.NULL)) }; return o.put("dau", d).toString()
    }
    fun moMay(s: String) {
        val o = JSONObject(s); val k = o.getJSONArray("khach"); val l = ArrayList<Pair<Khach, String>>(); for (i in 0 until k.length()) { val x = k.getJSONObject(i); val r = Khach(++so.dem); DoiKhach.veApp(x, r); x.optJSONArray("dua")?.let { r.duaF = it.optString(0); r.duaT = it.optLong(1) }; r.tra = x.optString("tra", ""); l.add(r to x.optString("duoi")) }
        so.H = l.map { it.first }.toMutableList(); l.forEach { (r, d) -> if (d.isNotEmpty()) r.duoi = so.H.firstOrNull { it.ma == d }?.id ?: 0 }
        val d = o.getJSONObject("dau"); dau.clear(); d.keys().forEach { id -> val x = d.getJSONObject(id); dau[id] = Dau(x.getString("ma"), if (x.isNull("goc")) null else x.getString("goc"), x.getLong("v"), if (x.isNull("thay")) null else x.getString("thay"), x.getLong("luc"), x.optJSONObject("o")) }
        vCu = o.getLong("vCu"); so.chon = so.H.firstOrNull { it.ma == o.optString("chon") }?.id ?: 0; so.xepLai(); xong1 = true
    }
}

/** ghép chỗ sửa từ web vào sổ */
fun ghepVao(so: SoKhach, l: List<NhanWeb>) {
    val ds = so.hien(); val theo = HashMap<String, Khach>(); so.H.forEach { theo[it.ma] = it }
    l.forEach { n ->
        var r = theo[n.ma]
        if (n.o == null) { if (r == null) return@forEach; val i = ds.indexOf(r); so.H.remove(r); theo.remove(n.ma); if (so.chon == r.id) so.chon = (ds.getOrNull(i + 1) ?: ds.getOrNull(i - 1))?.id ?: 0; return@forEach }
        if (r == null) { if (so.H.size >= DEM_GOC) return@forEach; r = Khach(++so.dem); r.ma = n.ma; r.fb = n.o.fb; r.zl = n.o.zl; so.H.add(r); theo[n.ma] = r }
        if (r.D != n.o.D) so.doiTen(r, n.o.D); r.B = n.o.B; r.C = n.o.C; r.E = n.o.E; r.F = n.o.F; r.H = n.o.H; r.I = n.o.I; r.J = n.o.J; r.K = n.o.K; r.L = n.o.L; r.vang = n.o.vang; r.gop = n.o.gop.map { it.ban() }.toMutableList()
    }
    so.laiTay.clear()
}

/** bản dự phòng đã khoá, giữ 20 bản mới nhất trong máy */
class SaoLuu(private val nha: File) {
    class Ban(val ten: String, val luc: String, val so: Int)
    init { nha.mkdirs() }
    private fun ds() = (nha.list { _, n -> n.startsWith("khach_") } ?: emptyArray()).sortedDescending()
    fun cat(chu: String, so: Int, k: SecretKey) { if (so == 0) return; val t = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")); val f = File(nha, "khach_${t}_$so"); ghiChac(f, Ma.dong(chu.toByteArray(), k)); ds().drop(20).forEach { File(nha, it).delete() } }
    fun banNgay(chu: String, so: Int, k: SecretKey) { val d = "khach_" + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE); if (ds().none { it.startsWith(d) }) cat(chu, so, k) }
    fun ke() = ds().take(8).mapNotNull { n -> val p = n.split("_"); if (p.size < 4) null else Ban(n, "${p[1].substring(8)}/${p[1].substring(5, 7)} ${p[2].take(2)}:${p[2].substring(2, 4)}", p[3].toIntOrNull() ?: 0) }
    fun doc(ten: String, k: SecretKey) = try { String(Ma.mo(File(nha, ten).readBytes(), k)) } catch (e: java.io.FileNotFoundException) { throw LoiTcx("Không thấy bản dự phòng này") } catch (e: Exception) { throw LoiTcx("Bản này khoá bằng mật khẩu cũ") }
}
fun ghiChac(f: File, b: ByteArray) { val t = File(f.path + ".tam"); t.outputStream().use { it.write(b); it.fd.sync() }; if (!t.renameTo(f)) { f.delete(); t.renameTo(f) } }
