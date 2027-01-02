package com.v5boss.hoangboss

import android.graphics.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Vẽ hiệu ứng Mơ ở vài giây để so với bản web (ảnh mẫu /tmp/mo/anh*.png nếu có, không có thì tự vẽ) */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], application = UngDung::class)
class MoTest {
    private fun anh(i: Int): Bitmap { val f = File("/tmp/mo/anh$i.png"); if (f.exists()) return BitmapFactory.decodeFile(f.path); val b = Bitmap.createBitmap(540, 960, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(if (i == 1) Color.rgb(40, 90, 140) else Color.rgb(150, 70, 40)); c.drawCircle(270f, 400f, 150f, Paint().apply { color = Color.WHITE }); return b }
    private fun ve(cai: CaiClip, n: Int, t: Float): Bitmap { val (W, H) = cai.khung; val b = Bitmap.createBitmap(W / 2, H / 2, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.scale(.5f, .5f)
        VeClip(cai, "").ve(c, t.toInt(), 15.0, if (n == 0) null else NenClip((1..n).map { AnhNen(anh(it)) }, cai, W / 2, H / 2), Nhip(FloatArray(NB), 0f, t, emptyList())); return b }
    private fun luu(ten: String, b: Bitmap) { if (File("/tmp/mo").isDirectory) File("/tmp/mo/$ten.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    private fun khac(a: Bitmap, b: Bitmap): Double { var s = 0L; var n = 0; for (y in 0 until a.height step 7) for (x in 0 until a.width step 7) { s += Math.abs(Color.green(a.getPixel(x, y)) - Color.green(b.getPixel(x, y))); n++ }; return s.toDouble() / n }

    @Test fun mo() { val co = CaiClip(ov = 0, mo = true)
        for (t in listOf(0f, .6f, 1.2f, 1.8f, 5f)) luu("app_d_$t", ve(co, 1, t)); luu("app_n_0.3", ve(co.copy(doc = false), 1, .3f)); luu("app_h_6.5", ve(co, 2, 6.5f)); luu("app_k_2.0", ve(co, 0, 2f))
        assertTrue(khac(ve(co, 1, 0f), ve(co, 1, 5f)) > 10); assertEquals(0.0, khac(ve(co, 1, .6f), ve(co, 1, .6f)), 0.0)                  // nghiêng ở đầu, và chỉ phụ thuộc giây
        assertTrue(khac(ve(co, 1, 5f), ve(CaiClip(ov = 0), 1, 5f)) > 1)
        assertFalse(CaiClip().mo); assertFalse(CaiClip.doc("{\"ov\":1}").mo); assertTrue(CaiClip.doc(co.ghi()).mo); assertTrue(co.dong(0)); assertFalse(CaiClip().dong(1)) }
}
