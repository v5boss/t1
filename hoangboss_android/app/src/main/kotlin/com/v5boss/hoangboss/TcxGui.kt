package com.v5boss.hoangboss

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.core.content.FileProvider
import java.io.File

/** đưa ảnh, câu nhắn sang Zalo, Mess · app chỉ mở sẵn, Boss bấm gửi bên đó */
object GuiKhach {
    const val ZALO = "com.zing.zalo"; const val MESS = "com.facebook.orca"
    fun tepAnh(c: Context, b: Bitmap): Uri { val d = File(c.cacheDir, "ra").apply { mkdirs() }; d.listFiles { f -> f.name.startsWith("tcx_") }?.sortedBy { it.name }?.dropLast(4)?.forEach { it.delete() }; val f = File(d, "tcx_${System.currentTimeMillis()}.png"); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; return FileProvider.getUriForFile(c, c.packageName + ".tep", f) }
    private fun bo(c: Context, d: ClipData) { if (Build.VERSION.SDK_INT >= 33) d.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }; (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(d) }
    fun chepAnh(c: Context, u: Uri) = runCatching { bo(c, ClipData.newUri(c.contentResolver, "ảnh TCX", u)) }.isSuccess
    fun chepChu(c: Context, t: String) = runCatching { bo(c, ClipData.newPlainText("TCX", t)) }.isSuccess
    private fun mo(c: Context, i: Intent) = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    /** mở đúng ô chat Zalo của số này; khách không có SĐT thì mở Zalo */
    fun moZalo(c: Context, sdt: String): Boolean { if (Regex("""^0\d{9}$""").matches(sdt)) { val u = Uri.parse("https://zalo.me/$sdt"); if (mo(c, Intent(Intent.ACTION_VIEW, u).setPackage(ZALO)) || mo(c, Intent(Intent.ACTION_VIEW, u))) return true }; val i = c.packageManager.getLaunchIntentForPackage(ZALO) ?: return false; return mo(c, i) }
    fun moMess(c: Context, fb: String): Boolean { val m = fb.trim().trimEnd('/').substringAfterLast('/').substringAfterLast("id="); if (m.isNotEmpty() && Regex("""^[\w.]+$""").matches(m)) { val u = Uri.parse("https://m.me/$m"); if (mo(c, Intent(Intent.ACTION_VIEW, u).setPackage(MESS)) || mo(c, Intent(Intent.ACTION_VIEW, u))) return true }; val i = c.packageManager.getLaunchIntentForPackage(MESS) ?: return false; return mo(c, i) }
    fun guiAnh(c: Context, u: Uri, app: String) = mo(c, Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).apply { clipData = ClipData.newRawUri("", u) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).setPackage(app))
}
