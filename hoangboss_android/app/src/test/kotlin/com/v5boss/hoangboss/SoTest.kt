package com.v5boss.hoangboss

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/** luật tiền và đồng bộ · dữ liệu bịa hết, máy chủ giả trong bộ nhớ, không đụng web thật */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])
class SoTest {
    private val nay = LocalDate.of(2026, 12, 31)
    private fun so() = SoKhach({ nay }, { LocalTime.of(20, 0) })
    private fun SoKhach.them(ten: String, k: String, e: Long, vay: Long, dong: Long, hen: Long? = null, i: String = ""): Khach { val r = Khach(++dem); r.ma = "MAU%05d".format(r.id).replace('0', 'A').replace('1', 'B'); r.D = ten; r.C = k; r.E = e; r.J = e / 10; r.B = Lich.s(NAY.minusDays(vay)); r.F = Lich.s(NAY.minusDays(dong)); r.H = hen?.let { Lich.s(NAY.plusDays(it)) } ?: ""; r.I = i; H.add(r); return r }

    @Test fun luatTien() { val s = so()
        val a = s.them("An 2", "K1", 5000000, 28, 7, null, "0900000101"); s.chon = a.id
        assertEquals(500000L, s.lai(a)); assertEquals("31/12, 1 tuần, 500.000, dây2", s.cau(a, "lai")); assertEquals(listOf("tron"), s.tinNhen(a).map { it.khoa }); assertEquals("31/12, 1 tuần\ndây2, 500.000", s.tinNhen(a)[0].chu)
        assertEquals("1 tuần", s.hangTuan(a)[3].cuoi); assertEquals("xong", s.hangTuan(a)[2].lop); assertEquals(7, s.hangVua(a))
        s.traLai(a, 150000); assertEquals(350000L, s.lai(a)); assertEquals("thiếu 350k", s.hangTuan(a)[3].cuoi); assertTrue(s.dangCho(a))
        s.traLai(a, 350000); assertEquals("31/12/2026", a.F); assertEquals(0L, a.duaT)
        val b = s.them("Bình", "K1", 2000000, 9, 9, 5); s.chon = b.id; assertEquals(listOf("31/12, 1 tuần 2 ngày", "hẹn 05/01, là 14 ngày\n400.000"), s.tinNho(b).map { it.chu }); assertEquals(2, s.hangHen(b)); assertTrue(s.hangTuan(b)[1].henMui); assertEquals("400.000", s.hangTuan(b)[1].chuMui)
        assertEquals("toi", s.tinNho(b).last().khoa); assertEquals("", s.nhomThat(b))
        val c = s.them("Chi", "K1", 1000000, 21, 10, -2); assertEquals("tre", s.nhomCua(c)); assertEquals("31/12 là trễ 2 ngày rồi", s.tinNhen(c)[0].chu)
        assertEquals(1500000L, goTra("1tr5")); assertEquals(300000L, soGo("300")); assertEquals("05/01/2027", Lich.s(s.doc("5/1")!!))
    }
    @Test fun kyGop() { val s = so(); val r = s.them("Góp", "K2", 10000000, 5, 5); s.bamKy(r, 0) {}; assertEquals(1000000L, r.gop[0].tien); assertEquals("27/12/2026", r.gop[0].ngay); s.luuGop(r, 1, 500000); s.bamKy(r, 2) {}; assertEquals(500000L, r.gop[2].tien)
        s.bamKy(r, 0) {}; assertEquals(1, r.gop.size); s.bamKy(r, 0) {}; assertEquals(0, r.gop.size) }

    /** máy chủ giả */
    class Gia : Mang { val dong = LinkedHashMap<String, JSONObject>(); val o = HashMap<Int, JSONObject>(); var mk = "goc-thử-ậ"; var gui = 0; var tat = false
        init { o[1] = JSONObject().put("goi", Ma.dong(mk, Ma.tu("123456", "v5boss-tcx-web", 200000))) }
        override fun goi(url: String, cach: String, dau: Map<String, String>, than: String?): Pair<Int, String> { if (tat) throw java.io.IOException("mất mạng")
            if (url.endsWith("tcx.html")) return 200 to "x\nconst CFG={url:\"https://gia.test\",key:\"k\",email:\"e\"};\n"
            if ("/auth/" in url) return if (JSONObject(than!!).getString("password") == mk) 200 to "{\"access_token\":\"t\"}" else 400 to "{}"
            if ("tcx_web" in url) { if (cach == "POST") { val x = JSONArray(than).getJSONObject(0); o[x.getInt("id")] = x; return 201 to "" }; val i = Regex("id=eq\\.(\\d+)").find(url)!!.groupValues[1].toInt(); return 200 to JSONArray(listOfNotNull(o[i])).toString() }
            if (cach == "POST") { val a = JSONArray(than); gui += a.length(); for (i in 0 until a.length()) a.getJSONObject(i).let { dong[it.getString("id")] = it }; return 201 to "" }
            val tu = Regex("v=gt\\.(\\d+)").find(url)!!.groupValues[1].toLong(); return 200 to JSONArray(if ("offset=0" in url) dong.values.filter { it.getLong("v") > tu } else emptyList<JSONObject>()).toString() } }
    private var gio = 1000000000L
    private fun may(g: Gia, s: SoKhach = so()): DongBo { var cfg: String? = null; val k = KhoWeb(g) { if (it != null) cfg = it; cfg }; k.vao("123456"); return DongBo(s, k, Dispatchers.Unconfined) { gio += 1000; gio } }

    @Test fun dongBo() = runBlocking { val g = Gia(); val a = may(g); val r = a.so.them("An", "K1", 5000000, 7, 7); a.so.them("Bình", "K2", 1000000, 7, 7).also { a.so.luuGop(it, 0, 100000) }
        assertNull(a.motLuot()); a.xong1 = true; assertEquals(2, g.dong.size); assertFalse(a.conCho())
        val b = may(g); assertNull(b.motLuot()); b.xong1 = true; assertEquals(listOf("An", "Bình"), b.so.H.map { it.D }.sorted()); assertEquals(5000000L, b.so.H.first { it.D == "An" }.E); assertEquals(100000L, b.so.H.first { it.C == "K2" }.gop[0].tien)
        val n = g.gui; assertNull(b.motLuot()); assertNull(a.motLuot()); assertEquals("không sửa thì không gửi", n, g.gui)
        // cột lạ của app khác phải còn nguyên khi máy này sửa
        val id = Ma.idCua(r.ma); val k = a.kho.khoa!!; g.dong[id]!!.let { it.put("du_lieu", Ma.dong(JSONObject(Ma.mo(it.getString("du_lieu"), k)).put("x", JSONObject().put("Z", "giữ")).put("M", 7).put("K", "từ Mac").toString(), k)); it.put("v", gio + 5000) }; gio += 9000
        b.motLuot(); val rb = b.so.H.first { it.D == "An" }; assertEquals("từ Mac", rb.K); rb.L = "từ điện thoại"; b.motLuot(); val o = JSONObject(Ma.mo(g.dong[id]!!.getString("du_lieu"), k)); assertEquals("giữ", o.getJSONObject("x").getString("Z")); assertEquals(7, o.getInt("M")); assertEquals("5.000.000", o.getString("E")); assertEquals("từ điện thoại", o.getString("L"))
        // bên sửa sau thắng, xoá lan sang máy kia
        a.motLuot(); assertEquals("từ điện thoại", r.L); a.so.H.remove(r); a.motLuot(); assertEquals("", g.dong[id]!!.getString("du_lieu")); b.motLuot(); assertEquals(1, b.so.H.size)
        // bản cất trong máy mở lại được, chỗ sửa lúc mất mạng vẫn lên web
        g.tat = true; b.so.H[0].K = "sửa lúc mất mạng"; try { b.motLuot(); fail() } catch (e: java.io.IOException) {}; val c = may(Gia().also { it.dong.putAll(g.dong) }.let { g.tat = false; g }); c.moMay(b.goiMay()); assertTrue(c.conCho()); c.motLuot(); assertFalse(c.conCho()); a.motLuot(); assertEquals("sửa lúc mất mạng", a.so.H[0].K) }
    @Test fun matNhieuThiDung() = runBlocking { val g = Gia(); val a = may(g); repeat(30) { a.so.them("K$it", "K1", 1000000, 7, 7) }; a.motLuot(); a.xong1 = true; val n = g.gui; a.so.H.subList(0, 15).clear(); assertEquals("15 khách mất khỏi bảng cùng lúc", a.motLuot()); assertEquals(n, g.gui); a.choMat = true; assertNull(a.motLuot()); assertEquals(n + 15, g.gui) }
    @Test fun matKhau() = runBlocking { val g = Gia(); val a = may(g); try { a.kho.vao("000000"); fail() } catch (e: LoiTcx) { assertEquals("Sai mật khẩu", e.message) }; a.kho.vao("123456"); a.kho.datMk("654321"); a.kho.vao("654321"); assertNotNull(a.kho.khoa); try { a.kho.datMk("12ab"); fail() } catch (e: LoiTcx) {} ; Unit }
    /** gói do trình duyệt (crypto.subtle) làm ra, app phải mở được */
    @Test fun khopWeb() { val f = java.io.File("/tmp/w/gia.json"); org.junit.Assume.assumeTrue(f.exists()); val o = JSONObject(f.readText()); val goc = Ma.mo(o.getString("goi"), Ma.tu("123456", "v5boss-tcx-web", 200000)); assertEquals("goc-thu-nghiem", goc); val k = Ma.tu(goc, "v5boss-tcx-khach", 100000); val d = o.getJSONArray("rows").getJSONObject(0); val r = DoiKhach.moi(JSONObject(Ma.mo(d.getString("du_lieu"), k))); assertEquals("An Bình", r.D); assertEquals(d.getString("id"), Ma.idCua(r.ma)) }
}
