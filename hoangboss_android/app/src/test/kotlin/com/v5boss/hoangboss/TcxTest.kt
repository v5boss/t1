package com.v5boss.hoangboss

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/** màn TCX chạy với 21 khách bịa giống bộ dùng để chụp bản web, bấm thử từng phần rồi chụp lại để so */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi", application = UngDung::class)
class TcxTest {
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private val nay = LocalDate.of(2026, 12, 31); private val g = SoTest.Gia(); private lateinit var t: Tcx; private var veNha = 0
    private fun nap(so: SoKhach) { val m = "ABCDEFGHJKLMNPQRSTUVWXYZ"; var i = 0
        fun k(c: String, ten: String, e: Int, v: Long, d: Long, h: Long?, s: String, f: Khach.() -> Unit = {}) { val x = Khach(++so.dem); x.ma = "MAU2${m[i++]}234"; x.C = c; x.D = ten; x.E = e * 1000000L; x.J = e * 100000L; x.B = Lich.s(nay.minusDays(v)); x.F = Lich.s(nay.minusDays(d)); x.H = h?.let { Lich.s(nay.plusDays(it)) } ?: ""; x.I = s; x.f(); so.H.add(x) }
        k("K1", "An Bình", 5, 28, 7, null, "0900000101") { K = "Shop hoa"; L = "Mới đóng:17/12" }; k("K1", "An Bình 2", 3, 21, 7, null, "0900000101"); k("K1", "An Bình 3", 2, 14, 0, null, "0900000101"); k("K1", "Bảo Mẫu", 10, 35, 14, null, "0900000102"); k("K1", "Chi Mẫu", 2, 21, 14, 0, "0900000103") { K = "Lương ngày 5" }; k("K1", "Dũng Mẫu", 7, 16, 9, null, "0900000104"); k("K1", "Giang Mẫu", 4, 20, 13, -2, "0900000105"); k("K1", "Hà Mẫu", 6, 7, 7, null, "0900000106"); k("K1", "Khoa Mẫu", 3, 45, 24, null, "0900000107"); k("K1", "Linh Mẫu", 5, 3, 3, null, "0900000108"); k("K1", "Minh Mẫu", 8, 30, 2, 4, "0900000109"); k("K1", "Nga Mẫu", 2, 28, 14, null, "0900000110"); k("K1", "Oanh Mẫu", 3, 12, 5, null, "0900000111") { J = 0 }
        k("K2", "Phúc Mẫu", 10, 30, 4, null, "0900000112") { K = "Góp mỗi ngày"; gop = mutableListOf(Gop("12/12/2026", 500000), Gop("15/12/2026", 500000), Gop("20/12/2026", 1000000)) }; k("K2", "Quân Mẫu", 4, 18, 6, null, "0900000113") { gop = mutableListOf(Gop("18/12/2026", 400000)) }; k("K3", "Sơn Mẫu", 2, 2, 2, 1, "0900000114"); k("K3", "Vàng Mẫu", 2, 2, 2, null, "") { vang = 1 }; k("K4", "Tâm Mẫu", 3, 70, 40, null, "0900000115"); k("K4", "Uyên Mẫu", 5, 80, 52, null, "0900000116"); k("K5", "Vinh Mẫu", 2, 190, 160, null, "0900000117"); k("K6", "Xuân Mẫu", 20, 60, 1, null, "0900000119") }
    private fun troi(ms: Long = 500) { r.runOnUiThread { Snapshot.sendApplyNotifications() }; org.robolectric.shadows.ShadowLooper.idleMainLooper(); r.mainClock.advanceTimeBy(ms); org.robolectric.shadows.ShadowLooper.idleMainLooper(); r.mainClock.advanceTimeBy(100) }
    private fun chup(ten: String) { File("/tmp/h").mkdirs(); val v = r.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); r.runOnUiThread { v.draw(android.graphics.Canvas(b)) }; luu(ten, b) }
    private fun luu(ten: String, b: Bitmap) = File("/tmp/h/$ten.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    private fun mo(vao: Boolean = true) { val so = SoKhach({ nay }, { LocalTime.of(20, 0) }); nap(so); var c: String? = null; val k = KhoWeb(g) { if (it != null) c = it; c }; k.vao("123456"); runBlocking { DongBo(so, k, Dispatchers.Unconfined).motLuot() }
        t = Tcx(r.activity, g, Dispatchers.Unconfined, { nay }, { LocalTime.of(20, 0) }); t.cai.edit().putString("nhen12", "31/12/2026").commit(); r.mainClock.autoAdvance = false; r.setContent { ManTcx(t) { veNha++ } }; troi(); if (vao) { r.runOnUiThread { t.vao("123456") }; troi(900); assertEquals(t.dnLoi, "xong", t.man) } }
    private val W get() = Kho16.tinh(But(r.activity), t, 390f, 844f)
    /** chạm theo điểm trang */
    private fun cham(x: Float, y: Float, hai: Boolean = false, ms: Long = 500) { val d = r.activity.window.decorView.width / W.W; r.onRoot().performTouchInput { down(Offset(x * d, y * d)); advanceEventTime(40); up(); if (hai) { advanceEventTime(90); down(Offset(x * d, y * d)); advanceEventTime(40); up() } }; troi(ms) }
    private fun o(q: String, i: Int): Pair<Float, Float> { val (x, w) = W.oCot(q); return x + w / 2 to 423f + i * 30 + 15 }
    private fun cham(q: String, i: Int, hai: Boolean = false) { val (x, y) = o(q, i); cham(x, y, hai) }
    private fun nut(ten: String) { r.onAllNodesWithContentDescription(ten)[0].performClick(); troi() }
    private fun k(ten: String) = t.so.H.first { it.D == ten }

    @Test fun bang() { mo(false); chup("t_dn"); r.runOnUiThread { t.vao("000000") }; troi(); assertEquals("Sai mật khẩu", t.dnLoi); r.runOnUiThread { t.vao("123456") }; troi(900); assertEquals(21, t.so.H.size); chup("t_chinh")
        cham("E", 1, true); chup("t_tien"); nut("Huỷ"); cham("D", 1, true); assertEquals("infor", t.hop?.loai); chup("t_infor"); nut("HUỶ"); cham("B", 1, true); chup("t_lich"); nut("08/12/2026"); assertEquals("08/12/2026", k("An Bình 2").B); r.runOnUiThread { t.hoanTac() }; troi(); assertEquals("10/12/2026", k("An Bình 2").B)
        cham("G", 4); assertEquals(k("Chi Mẫu").id, t.nho); chup("t_nho"); nut("Hẹn giờ"); chup("t_gio"); nut("21"); nut("30"); assertEquals("21:30", t.so.gioHen(k("Chi Mẫu"))) }
    @Test fun nhen() { mo(); nut("Bảng nhện"); chup("t_nhen"); nut("Khách An Bình 2"); chup("t_nhen2"); nut("Đóng 1 tuần cho An Bình 2"); assertEquals("31/12/2026", k("An Bình 2").F); nut("Nhóm Trễ hẹn"); nut("Nhóm Không thu lãi"); chup("t_nhen3"); r.runOnUiThread { t.nhen = false }; troi()
        nut("Menu"); chup("t_menu"); nut("Viền ô chọn"); chup("t_vien"); nut("Menu"); if (t.hop?.loai != "menu") nut("Menu"); nut("Đồng bộ với web…"); chup("t_sync"); nut("Đặt lại…"); chup("t_mk"); nut("Huỷ"); r.runOnUiThread { t.hop = Hop("nut16", androidx.compose.ui.geometry.Rect(98f, 386f, 471f, 420f), a = "fx") }; troi(); chup("t_nut"); r.runOnUiThread { t.tat() }; troi()
        nut("Điều khiển Lap"); chup("t_lap"); r.runOnUiThread { t.lap.dongHop(); t.tat() }; troi(); nut("Che màn hình"); troi(900); chup("t_che") }
    @Test fun nut16() { mo(); cham("D", 5); nut("fx"); chup("t_fx"); nut("K3"); assertEquals("K3", k("Dũng Mẫu").C); r.runOnUiThread { t.hoanTac() }; troi(); nut("del"); chup("t_del"); nut("Xoá luôn"); assertEquals(20, t.so.H.size); chup("t_daxoa"); r.runOnUiThread { t.tat(); t.hoanTac() }; troi(); assertEquals(21, t.so.H.size)
        cham("D", 0); nut("Đóng 1 tuần"); chup("t_dong1"); assertEquals("31/12/2026", k("An Bình").F); nut("Hoàn tác"); assertEquals("24/12/2026", k("An Bình").F)
        cham(200f, 64f); assertEquals("K", t.sua?.let { "K" }); troi(); chup("t_suaK"); r.onNode(hasSetTextAction()).performTextReplacement("ghi thử"); troi(); cham("D", 3); assertEquals("ghi thử", k("An Bình").K); assertEquals(k("Bảo Mẫu").id, t.so.chon)
        cham("D", 0); cham(50f, 130f); chup("t_doivay"); r.runOnUiThread { t.tat() }; troi(); nut("n"); assertEquals("An Bình2", t.chon()!!.D); chup("t_them"); nut("Lọc K2"); chup("t_k2"); nut("Lọc K2")
        val v = VeTcx(But(r.activity), t.so); luu("a_1", v.anh1(k("Giang Mẫu"), W.k, true)); r.runOnUiThread { t.doiChon(k("An Bình").id) }; luu("a_2", v.anh2(k("An Bình"), W.k)); luu("a_3", v.anh3(k("An Bình"), W.c, "31/12")); luu("a_4", v.anhXoa(k("An Bình 2")))
        nut("Về trang chủ"); troi(4500); assertEquals(1, veNha) }
    @Test fun excel() { mo(); val so = t.so; val b = Excel.xuat(so.H, so); File("/tmp/h/thu.xlsm").writeBytes(b); var x = Excel.doc(b, so); assertEquals(0, x.sua.size + x.them.size + x.sai); k("An Bình").E = 6000000; x = Excel.doc(b, so); assertEquals("sửa trong app sau khi xuất thì giữ", 0, x.sua.size); so.H.remove(k("Hà Mẫu")); assertEquals("đã xoá trong app thì không dựng lại", 0, Excel.doc(b, so).them.size)
        val zi = java.util.zip.ZipInputStream(b.inputStream()); val ra = java.io.ByteArrayOutputStream(); java.util.zip.ZipOutputStream(ra).use { z -> while (true) { val e = zi.nextEntry ?: break; var s = String(zi.readBytes()); if (e.name.endsWith("sheet1.xml")) s = s.replace(">Chi Mẫu<", ">Chi Sửa<"); z.putNextEntry(java.util.zip.ZipEntry(e.name)); z.write(s.toByteArray()) } }
        x = Excel.doc(ra.toByteArray(), so); assertEquals(1, x.sua.size); Excel.ap(so, x); assertTrue(so.H.any { it.D == "Chi Sửa" }) }
    @Test @Config(qualifiers = "w844dp-h390dp-land-xhdpi") fun ngang() { mo(); chup("t_ngang") }
}
