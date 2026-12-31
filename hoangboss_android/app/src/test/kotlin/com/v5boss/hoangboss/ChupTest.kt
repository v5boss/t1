package com.v5boss.hoangboss

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** Chụp từng màn để so với web, không cần máy thật */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi", application = UngDung::class)
class ChupTest {
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private fun chup(ten: String) { val v = r.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); r.runOnUiThread { v.draw(android.graphics.Canvas(b)) }; File("/tmp/h/$ten.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    private fun dat(nd: @Composable () -> Unit) { r.mainClock.autoAdvance = false; r.setContent(nd); r.mainClock.advanceTimeBy(600) }
    private fun gia(e: Phat): Tab { val t = Tab(1, "", "Remix", "x", "Remix", "az"); t.bai = (1..14).map { Bai("Nhạc số $it - Liên khúc remix hay nhất ${if (it % 3 == 0) "tuyển chọn đặc biệt dài" else ""}.${if (e.phim) "mp4" else "mp3"}", Uri.parse("file:///$it"), it * 1000L, it.toLong(), "Remix", "cay") }; val u = Tab(2, "", "Sàn", "y", "Sàn", "az"); u.bai = t.bai.take(3).map { Bai("S" + it.ten, it.uri, 5, 5, "Sàn", "cay") }
        e.tabs = listOf(t, u); e.xem = t; e.gan[t.bai[1].khoa] = listOf("vip", "mix"); e.loi[t.bai[2].khoa] = "lời ghi chú ngắn"; e.lamYeu(); e.pf = t; e.dang = t.bai[2]; e.gio = 65000; e.dai = 245000; return t }
    @Test fun nha() { dat { TrangChu({ Calendar.getInstance().apply { set(2026, 11, 31, 21, 8) } }) {} }; chup("nha") }
    @Test fun nhac() { val e = Phat.NHAC; dat { ManPhat(e) {} }; chup("nhac_trong"); r.runOnUiThread { gia(e); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }; r.mainClock.advanceTimeBy(500); chup("nhac"); r.onAllNodesWithContentDescription("Xoá bài")[3].performClick(); r.mainClock.advanceTimeBy(300); chup("nhac_xoa"); r.onNodeWithText("Huỷ").performClick(); r.mainClock.advanceTimeBy(300); r.onNodeWithContentDescription("Thêm nhạc").performClick(); r.mainClock.advanceTimeBy(500); chup("nhac_nguon"); r.onNodeWithContentDescription("Thêm nhạc").performClick(); r.mainClock.advanceTimeBy(500); r.onNodeWithContentDescription("Chuyển bài đang phát thành MP4").performClick(); r.mainClock.advanceTimeBy(500); chup("nhac_mp4") }
    @Test fun phim() { val e = Phat.PHIM; dat { ManPhat(e) {} }; chup("phim_trong"); r.runOnUiThread { gia(e); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }; r.mainClock.advanceTimeBy(500); chup("phim") }
    @Test @Config(qualifiers = "w844dp-h390dp-land-xhdpi") fun ngang() { val e = Phat.PHIM; dat { ManPhat(e) {} }; r.runOnUiThread { gia(e); androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }; r.mainClock.advanceTimeBy(500); chup("phim_ngang") }
    @Test fun anh() { dat { ManMayAnh {} }; chup("anh")
        val b = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); c.drawColor(0xff335544.toInt()); veDau(c, 1080f, 1920f, Calendar.getInstance().apply { set(2026, 11, 31, 21, 8) }, CaiAnh(r.activity).also { it.toaDo = true; it.ghi = "Ghi chú thử" }, ViTri(10.776889, 106.700806, 8f), "12 Lê Lợi, Phường Bến Nghé, Quận 1, Thành phố Hồ Chí Minh"); File("/tmp/h/anh_dau.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
}
