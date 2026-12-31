package com.v5boss.hoangboss

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.math.*

/** Cài đặt khung chữ của cameraX, nhớ giữa các lần mở */
class CaiAnh(private val c: Context) {
    private val s = UngDung.cai
    var mau by mutableStateOf(s.getString("cam_mau", "#22c33a")!!); var ghi by mutableStateOf(s.getString("cam_ghi", "")!!)
    var dau by mutableStateOf(s.getBoolean("cam_dau", true)); var toaDo by mutableStateOf(s.getBoolean("cam_toado", false))
    var tiLe by mutableStateOf(s.getString("cam_tile", "16:9")!!)
    var logo by mutableStateOf(doc("logo")); var hinh by mutableStateOf(doc("hinh"))
    private fun tep(t: String) = File(c.filesDir, "cam_$t.png")
    private fun doc(t: String): Bitmap? = tep(t).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    fun luu() = s.edit().putString("cam_mau", mau).putString("cam_ghi", ghi).putBoolean("cam_dau", dau).putBoolean("cam_toado", toaDo).putString("cam_tile", tiLe).apply()
    fun datHinh(t: String, b: Bitmap?) { if (b == null) tep(t).delete() else tep(t).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; if (t == "logo") logo = b else hinh = b }
}

class ViTri(val lat: Double, val lon: Double, val sai: Float)

private val NGAY = listOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
private val HEP = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
private val HEP5: Typeface get() = if (Build.VERSION.SDK_INT >= 28) Typeface.create(HEP, 500, false) else Typeface.create("sans-serif-condensed-medium", Typeface.NORMAL)
val TILE = linkedMapOf("16:9" to 9f / 16, "3:4" to 3f / 4, "1:1" to 1f)

private fun ngatDong(p: Paint, chu: String, rong: Float, max: Int): List<String> {
    val L = ArrayList<String>(); var cur = ""
    for (w in chu.split(Regex("\\s+")).filter { it.isNotEmpty() }) { val t = if (cur.isEmpty()) w else "$cur $w"; if (p.measureText(t) > rong && cur.isNotEmpty()) { L.add(cur); cur = w } else cur = t }
    if (cur.isNotEmpty()) L.add(cur)
    return if (L.size > max) L.take(max).toMutableList().also { it[max - 1] += "…" } else L
}
fun chuToaDo(v: ViTri) = String.format(Locale.US, "%.6f, %.6f", v.lat, v.lon)

/** Vẽ giờ, ngày, địa chỉ lên ảnh. Khung ngắm và ảnh chụp dùng chung hàm này nên luôn giống nhau. */
fun veDau(c: android.graphics.Canvas, W: Float, H: Float, d: Calendar, cai: CaiAnh, viTri: ViTri?, diaChi: String) {
    val s = min(W / 1152, H / 1300); val ix = 24 * s; val lineH = 46 * s
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = HEP; textSize = 34 * s }
    val rong = min(W - ix * 2 - 31 * s, 760 * s)
    val L = ArrayList<Pair<String, Float>>()
    L.add("${NGAY[d[Calendar.DAY_OF_WEEK] - 1]}, ${d[Calendar.DAY_OF_MONTH]} Tháng ${d[Calendar.MONTH] + 1}, ${d[Calendar.YEAR]}" to 0f)
    ngatDong(p, diaChi.ifEmpty { viTri?.let { chuToaDo(it) } ?: "Đang lấy vị trí…" }, rong, 3).forEachIndexed { i, t -> L.add(t to if (i > 0) 0f else 14 * s) }
    if (cai.toaDo && viTri != null && diaChi.isNotEmpty()) L.add(chuToaDo(viTri) to 0f)
    if (cai.ghi.isNotEmpty()) ngatDong(p, cai.ghi, rong, 2).forEachIndexed { i, t -> L.add(t to if (i > 0) 0f else 14 * s) }
    val cao = L.sumOf { (lineH + it.second).toDouble() }.toFloat(); val top = H - 40 * s - cao
    p.color = 0xfff5b800.toInt(); c.drawRect(ix, top - 2 * s, ix + 4 * s, top + cao + 2 * s, p)
    fun giua(y: Float) = y - (p.fontMetrics.ascent + p.fontMetrics.descent) / 2
    p.color = -1; p.setShadowLayer(max(.1f, 3.4f * s), 0f, s, 0x99000000.toInt())
    var y = top; for ((t, g) in L) { y += g; c.drawText(t, ix + 31 * s, giua(y + lineH / 2), p); y += lineH }
    p.clearShadowLayer()
    val bh = 110 * s; val by = top - 16 * s - bh; val ip = 29 * s; val cy = by + bh / 2
    p.typeface = HEP5; p.textSize = 86 * s
    val gio = "${p2(d[Calendar.HOUR_OF_DAY])}:${p2(d[Calendar.MINUTE])}"; val tw = p.measureText(gio)
    val lw = if (cai.logo != null) 134 * s else 0f; val bw = ip + lw + tw + (if (cai.dau) 102 * s else 0f) + ip
    p.color = mau(cai.mau).toArgb(); c.drawRoundRect(ix, by, ix + bw, by + bh, 8 * s, 8 * s, p)
    var x = ix + ip; val anhP = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    cai.logo?.let { b -> val r = 52 * s; val cx = x + r; p.color = -1; c.drawCircle(cx, cy, r, p)
        c.save(); c.clipPath(android.graphics.Path().apply { addCircle(cx, cy, r, android.graphics.Path.Direction.CW) }); val k = max(2 * r / b.width, 2 * r / b.height)
        c.drawBitmap(b, null, RectF(cx - b.width * k / 2, cy - b.height * k / 2, cx + b.width * k / 2, cy + b.height * k / 2), anhP); c.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = 4 * s; c.drawCircle(cx, cy, r, p); p.style = Paint.Style.FILL; x += lw }
    p.color = -1; c.drawText(gio, x, giua(cy + 3 * s), p); x += tw
    if (cai.dau) { val r = 31 * s; val cx = x + 36 * s + r; p.style = Paint.Style.STROKE; p.strokeWidth = 6 * s; c.drawCircle(cx, cy, r, p)
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = 7 * s
        c.drawPath(android.graphics.Path().apply { moveTo(cx - 14 * s, cy + s); lineTo(cx - 4 * s, cy + 11 * s); lineTo(cx + 15 * s, cy - 10 * s) }, p); p.style = Paint.Style.FILL }
    cai.hinh?.let { b -> val k = min(400 * s / b.width, 180 * s / b.height); val pw = b.width * k; val ph = b.height * k; val o = RectF(W - ix - pw, by, W - ix, by + ph)
        c.save(); c.clipPath(android.graphics.Path().apply { addRoundRect(o, 8 * s, 8 * s, android.graphics.Path.Direction.CW) }); c.drawBitmap(b, null, o, anhP); c.restore() }
}

/** Định vị và tra địa chỉ */
class DinhVi(private val c: Context, private val sc: CoroutineScope) {
    var viTri by mutableStateOf<ViTri?>(null); var diaChi by mutableStateOf(""); var bao by mutableStateOf("Đang lấy vị trí…"); var duoc by mutableStateOf(false)
    private val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var lanTra: ViTri? = null; private var hen: Job? = null; private var tuGps = 0L
    private val nghe = object : LocationListener {
        override fun onLocationChanged(l: Location) { if (l.provider != LocationManager.GPS_PROVIDER && System.currentTimeMillis() - tuGps < 20000) return; if (l.provider == LocationManager.GPS_PROVIDER) tuGps = System.currentTimeMillis(); toi(l) }
        override fun onProviderEnabled(p: String) {}; override fun onProviderDisabled(p: String) {}
        @Deprecated("") override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
    }
    private fun toi(l: Location) {
        val v = ViTri(l.latitude, l.longitude, l.accuracy); viTri = v
        dat(if (diaChi.isNotEmpty()) "±${v.sai.roundToInt()} m" else "±${v.sai.roundToInt()} m · đang tìm địa chỉ", diaChi.isNotEmpty())
        val cu = lanTra; if (cu == null || xa(cu, v) > 25) { hen?.cancel(); hen = sc.launch { if (cu != null) delay(1500); tra() } }
    }
    private fun dat(t: String, ok: Boolean) { bao = t; duoc = ok }
    @SuppressLint("MissingPermission")
    fun bat() {
        if (listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).none { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) return dat("Chưa cho phép Vị trí", false)
        val ds = lm.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }; if (ds.isEmpty()) return dat("Máy đang tắt Vị trí", false)
        ds.forEach { runCatching { lm.requestLocationUpdates(it, 1000L, 0f, nghe, Looper.getMainLooper()) } }
    }
    fun tat() { lm.removeUpdates(nghe); hen?.cancel() }
    private fun xa(a: ViTri, b: ViTri): Float { val o = FloatArray(1); Location.distanceBetween(a.lat, a.lon, b.lat, b.lon, o); return o[0] }
    private suspend fun tra() {
        val p = viTri ?: return; val kq = withContext(Dispatchers.IO) { runCatching { nominatim(p) }.getOrNull()?.ifEmpty { null } ?: runCatching { may(p) }.getOrNull()?.ifEmpty { null } }
        if (kq == null) return dat("Không tra được địa chỉ, sẽ ghi tọa độ", false)
        diaChi = kq; lanTra = p; dat("±${(viTri ?: p).sai.roundToInt()} m", true)
    }
    private fun nominatim(p: ViTri): String {
        val h = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&addressdetails=1&accept-language=vi&lat=${p.lat}&lon=${p.lon}").openConnection() as HttpURLConnection
        h.connectTimeout = 8000; h.readTimeout = 8000; h.setRequestProperty("User-Agent", "cameraX-Android/1.0")
        return chonDiaChi(JSONObject(h.inputStream.bufferedReader().use { it.readText() }))
    }
    @Suppress("DEPRECATION") private fun may(p: ViTri): String = Geocoder(c, Locale("vi")).getFromLocation(p.lat, p.lon, 1)?.firstOrNull()?.getAddressLine(0)?.removeSuffix(", Việt Nam") ?: ""
}
fun chonDiaChi(j: JSONObject): String {
    val a = j.optJSONObject("address") ?: JSONObject(); fun g(k: String) = a.optString(k)
    val duong = listOf(g("house_number"), g("road")).filter { it.isNotEmpty() }.joinToString(" ")
    val khu = listOf("quarter", "suburb", "village", "town", "hamlet", "neighbourhood").map(::g).firstOrNull { it.isNotEmpty() } ?: ""
    val tp = listOf("city", "state", "province").map(::g).firstOrNull { it.isNotEmpty() } ?: ""
    val s = listOf(duong, khu, g("city_district").takeIf { it != khu } ?: "", tp).filter { it.isNotEmpty() }.distinct()
    return if (s.size >= 2) s.joinToString(", ") else j.optString("display_name").split(", ").filter { !Regex("\\d{5,6}").matches(it) && it != "Việt Nam" }.joinToString(", ")
}

private fun coQuyen(c: Context, q: String) = c.checkSelfPermission(q) == PackageManager.PERMISSION_GRANTED

private class AnhChup(val anh: Bitmap, val ten: String, val tep: Deferred<File>)

@Composable
fun ManMayAnh(veNha: () -> Unit) {
    val c = LocalContext.current; val sc = rememberCoroutineScope(); val doi = LocalLifecycleOwner.current
    val cai = remember { CaiAnh(c) }; val dv = remember { DinhVi(c, sc) }
    var mo by remember { mutableStateOf(coQuyen(c, Manifest.permission.CAMERA)) }; var loi by remember { mutableStateOf("") }
    var truoc by remember { mutableStateOf(false) }; var zoom by remember { mutableFloatStateOf(1f) }
    var chup by remember { mutableStateOf<AnhChup?>(null) }; var xem by remember { mutableStateOf(false) }; var bang by remember { mutableStateOf(false) }
    var bayGio by remember { mutableStateOf(Calendar.getInstance()) }; var may by remember { mutableStateOf<Camera?>(null) }; var dangChup by remember { mutableStateOf(false) }
    val khungNgam = remember { PreviewView(c).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    val bat = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).setJpegQuality(95)
        .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY).setResolutionStrategy(ResolutionStrategy(Size(4096, 3072), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)).build()).build() }

    LaunchedEffect(mo) { if (mo) { dv.bat(); while (true) { bayGio = Calendar.getInstance(); delay(1000) } } }
    LaunchedEffect(mo, truoc) {
        if (!mo) return@LaunchedEffect
        val nha = suspendCancellableCoroutine<ProcessCameraProvider> { k -> val f = ProcessCameraProvider.getInstance(c); f.addListener({ runCatching { f.get() }.onSuccess { k.resume(it) {} }.onFailure { k.cancel(it) } }, ContextCompat.getMainExecutor(c)) }
        try {
            nha.unbindAll()
            val xemTruoc = Preview.Builder().setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY).build()).build().also { it.surfaceProvider = khungNgam.surfaceProvider }
            may = nha.bindToLifecycle(doi, if (truoc) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, xemTruoc, bat); zoom = 1f
        } catch (e: Exception) { loi = "Không mở được camera: ${e.message ?: "máy đang bận"}"; if (truoc) truoc = false else mo = false }
    }
    DisposableEffect(Unit) {
        val ob = LifecycleEventObserver { _, e -> if (mo) { if (e == Lifecycle.Event.ON_STOP) dv.tat() else if (e == Lifecycle.Event.ON_START) dv.bat() } }; doi.lifecycle.addObserver(ob)
        onDispose { doi.lifecycle.removeObserver(ob); dv.tat(); runCatching { ProcessCameraProvider.getInstance(c).get().unbindAll() } }
    }
    val xin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (coQuyen(c, Manifest.permission.CAMERA)) { loi = ""; mo = true } else loi = "Không mở được camera: bạn chưa cho phép. Vào Cài đặt > Ứng dụng > Hoàng Boss > Quyền để bật lại." }
    BackHandler { if (bang) bang = false else if (xem) xem = false else veNha() }
    fun datZoom(z: Float) { zoom = z.coerceIn(1f, 5f).let { if (it < 1.03f) 1f else it }; may?.let { m -> m.cameraControl.setZoomRatio(zoom.coerceIn(m.cameraInfo.zoomState.value?.minZoomRatio ?: 1f, m.cameraInfo.zoomState.value?.maxZoomRatio ?: 5f)) } }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                awaitEachGesture { var d0 = 0f; var z0 = 1f; do { val e = awaitPointerEvent(); val n = e.changes.filter { it.pressed }
                    if (n.size == 2) { val g = (n[0].position - n[1].position).getDistance(); if (d0 == 0f) { d0 = g; z0 = zoom } else datZoom(z0 * g / d0); e.changes.forEach { it.consume() } } else d0 = 0f } while (e.changes.any { it.pressed }) }
            }, Alignment.Center) {
                val vw = maxWidth; val vh = maxHeight; var a = TILE[cai.tiLe] ?: (9f / 16); if (vw > vh) a = 1 / a
                val w = minOf(vw, vh * a); val h = w / a
                Box(Modifier.size(w, h).clip(RoundedCornerShape(0.dp)).background(mau("#111111"))) {
                    if (mo) AndroidView({ khungNgam }, Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) { val t = bayGio; drawIntoCanvas { veDau(it.nativeCanvas, size.width, size.height, t, cai, dv.viTri, dv.diaChi) } }
                }
                if (zoom > 1f) Box(Modifier.align(Alignment.TopCenter).padding(top = 64.dp).height(36.dp).widthIn(min = 52.dp).clip(CircleShape).background(Color(0x80000000)).bam(ten = "Về 1×") { datZoom(1f) }.padding(horizontal = 12.dp), Alignment.Center) { Chu(String.format(Locale.US, "%.1f×", zoom), Color.White, 14, dam = 600) }
                Row(Modifier.align(Alignment.TopCenter).width(w).padding(10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    NutTron(H.BANHRANG, "Cài đặt") { bang = true }; NutTron(H.NHA, "Về trang chủ") { veNha() }
                    Row(Modifier.weight(1f, false).padding(horizontal = 6.dp).clip(RoundedCornerShape(20.dp)).background(Color(0x80000000)).padding(12.dp, 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(if (dv.duoc) mau("#3DDC55") else mau("#F5B800"), CircleShape)); Chu(dv.bao, Color.White, 13, dam = 400, dong = 18) }
                    NutTron(H.LATCAM, "Đổi camera") { truoc = !truoc; zoom = 1f }
                }
            }
            Row(Modifier.fillMaxWidth().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).height(120.dp), Arrangement.SpaceAround, Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(mau("#222222")).border(2.dp, mau("#444444"), RoundedCornerShape(10.dp)).bam(ten = "Ảnh vừa chụp") { if (chup != null) xem = true }) { chup?.let { Image(remember(it) { it.anh.asImageBitmap() }, null, Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) } }
                Box(Modifier.size(76.dp).border(5.dp, Color.White, CircleShape), Alignment.Center) { Box(Modifier.size(60.dp).bam(.88f, "Chụp", mo && !dangChup) {
                    if (may == null) return@bam; dangChup = true; val luc = Calendar.getInstance(); val khung = khungNgam.width.toFloat() / khungNgam.height
                    bat.targetRotation = khungNgam.display?.rotation ?: Surface.ROTATION_0
                    bat.takePicture(ContextCompat.getMainExecutor(c), object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(im: ImageProxy) { val guong = truoc; sc.launch {
                            val b = withContext(Dispatchers.Default) { runCatching { im.use { catAnh(it.toBitmap(), it.imageInfo.rotationDegrees, khung, guong) }.also { b -> veDau(android.graphics.Canvas(b), b.width.toFloat(), b.height.toFloat(), luc, cai, dv.viTri, dv.diaChi) } }.getOrNull() }
                            dangChup = false; if (b == null) { loi = "Chưa chụp được, bấm lại"; return@launch }
                            val ten = String.format(Locale.US, "IMG_%1\$tY%1\$tm%1\$td_%1\$tH%1\$tM%1\$tS.jpg", luc)
                            chup = AnhChup(b, ten, sc.async(Dispatchers.IO) { File(File(c.cacheDir, "anh").apply { mkdirs(); listFiles()?.forEach { f -> f.delete() } }, ten).also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) } } }); xem = true } }
                        override fun onError(e: ImageCaptureException) { dangChup = false }
                    }) }.background(Color.White, CircleShape)) }
                Box(Modifier.size(52.dp).background(mau("#222222"), CircleShape).bam(ten = "Đổi tỉ lệ ảnh") { val k = TILE.keys.toList(); cai.tiLe = k[(k.indexOf(cai.tiLe) + 1) % k.size]; cai.luu() }, Alignment.Center) { Chu(cai.tiLe, Color.White, 14, dam = 600) }
            }
        }
        if (!mo) Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(24.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Chu("cameraX", Color.White, 28, dam = 700, dong = 32); Chu("Ảnh chụp sẽ tự ghi giờ, ngày và địa chỉ lấy từ GPS. Khi được hỏi, hãy cho phép dùng Camera và Vị trí.", mau("#BBBBBB"), 16, Modifier.widthIn(max = 340.dp), dam = 400, dong = 22.4, can = TextAlign.Center, dongMax = 6)
            NutChu("Bật camera", mau(cai.mau)) { loi = ""; if (coQuyen(c, Manifest.permission.CAMERA)) mo = true else xin.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
            Chu(loi, mau("#FF8A80"), 14, Modifier.widthIn(max = 360.dp), dam = 400, dong = 19.6, can = TextAlign.Center, dongMax = 5)
            Chu("‹ Trang chủ", mau("#9BE7A8"), 15, Modifier.bam { veNha() }.padding(8.dp), dam = 400)
        }
        val t = chup; if (xem && t != null) XemAnh(t, mau(cai.mau), sc, { xem = false }, veNha)
        if (bang) BangCai(cai) { bang = false }
    }
}

/** Xoay thẳng, lật nếu camera trước, cắt giữa đúng tỉ lệ khung ngắm */
fun catAnh(b: Bitmap, xoay: Int, tile: Float, guong: Boolean): Bitmap {
    val ngang = xoay % 180 != 0; val vw = if (ngang) b.height else b.width; val vh = if (ngang) b.width else b.height
    var cw = vw; var ch = vh; if (vw.toFloat() / vh > tile) cw = (vh * tile).roundToInt() else ch = (vw / tile).roundToInt()
    val ra = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
    val m = Matrix().apply { postTranslate(-b.width / 2f, -b.height / 2f); postRotate(xoay.toFloat()); if (guong) postScale(-1f, 1f); postTranslate(cw / 2f, ch / 2f) }
    android.graphics.Canvas(ra).drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG)); b.recycle(); return ra
}

@Composable private fun NutTron(h: List<Net>, ten: String, lam: () -> Unit) = Box(Modifier.size(44.dp).background(Color(0x73000000), CircleShape).bam(ten = ten, lam = lam), Alignment.Center) { Hinh(h, Color.White, 24) }
@Composable private fun NutChu(t: String, nen: Color, m: Modifier = Modifier, lam: () -> Unit) = Box(m.heightIn(min = 48.dp).background(nen, RoundedCornerShape(14.dp)).bam(ten = t, lam = lam).padding(22.dp, 12.dp), Alignment.Center) { Chu(t, Color.White, 16, dam = 600) }

@Composable
private fun XemAnh(a: AnhChup, chinh: Color, sc: CoroutineScope, dong: () -> Unit, thoat: () -> Unit) {
    val c = LocalContext.current; var nhac by remember { mutableStateOf("") }; var chep by remember { mutableIntStateOf(0) }; var luu by remember { mutableIntStateOf(0) }
    val xinGhi = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { nhac = if (it) "Bấm Lưu lần nữa" else "Chưa cho phép lưu ảnh" }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Image(remember(a) { a.anh.asImageBitmap() }, "Ảnh đã chụp", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            Box(Modifier.fillMaxWidth().height(120.dp)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp, 48.dp).background(mau("#E5342B"), RoundedCornerShape(14.dp)).bam(ten = "Thoát", lam = thoat), Alignment.Center) { Hinh(H.NGUON, Color.White, 24) }
                    Spacer(Modifier.weight(1f)); val o = Modifier.size(72.dp, 48.dp)
                    Box(o.background(mau("#2A2A2A"), RoundedCornerShape(14.dp)).bam(ten = "Chụp lại", lam = dong), Alignment.Center) { Hinh(H.CHUPLAI, Color.White, 36) }
                    Box(o.background(mau("#2A2A2A"), RoundedCornerShape(14.dp)).bam(ten = "Chép ảnh") { nhac = ""; chep = 1; sc.launch {
                        runCatching { val u = FileProvider.getUriForFile(c, c.packageName + ".tep", a.tep.await()); (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newUri(c.contentResolver, "Ảnh", u)) }.onSuccess { chep = 2; delay(2000); chep = 0 }.onFailure { chep = 0; nhac = "Chưa chép được, bấm lại" } } }, Alignment.Center) { if (chep == 2) Hinh(H.XONG, mau("#3DDC55"), 30) else Hinh(H.CHEP, if (chep == 1) Color(0x66FFFFFF) else Color.White, 30) }
                    Box(o.background(chinh, RoundedCornerShape(14.dp)).bam(ten = "Lưu ảnh") {
                        if (Build.VERSION.SDK_INT < 29 && !coQuyen(c, Manifest.permission.WRITE_EXTERNAL_STORAGE)) { xinGhi.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE); return@bam }
                        if (luu == 1) return@bam; luu = 1; nhac = ""; sc.launch { val ok = withContext(Dispatchers.IO) { runCatching { luuAnh(c, a.tep.await(), a.ten) }.isSuccess }; luu = if (ok) 2 else 0; nhac = if (ok) "Đã lưu vào Thư viện ảnh, album cameraX" else "Chưa lưu được, bấm lại" } }, Alignment.Center) { if (luu == 2) Hinh(H.XONG, Color.White, 30) else Hinh(H.LUU, if (luu == 1) Color(0x66FFFFFF) else Color.White, 30) }
                }
                if (nhac.isNotEmpty()) Chu(nhac, mau("#AAAAAA"), 13, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), dam = 400)
            }
        }
    }
}

fun luuAnh(c: Context, tep: File, ten: String, album: String = "cameraX"): Uri {
    val v = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, ten); put(MediaStore.Images.Media.MIME_TYPE, if (ten.endsWith("png")) "image/png" else "image/jpeg"); put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
        if (Build.VERSION.SDK_INT >= 29) { put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + album); put(MediaStore.Images.Media.IS_PENDING, 1) }
        else @Suppress("DEPRECATION") put(MediaStore.Images.Media.DATA, File(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), album).apply { mkdirs() }, ten).path) }
    val u = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: error("không tạo được ảnh")
    try { c.contentResolver.openOutputStream(u)!!.use { o -> tep.inputStream().use { it.copyTo(o) } } } catch (e: Exception) { c.contentResolver.delete(u, null, null); throw e }
    if (Build.VERSION.SDK_INT >= 29) c.contentResolver.update(u, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null); return u
}

/** Đọc ảnh từ thư viện, đã xoay đúng chiều, cạnh dài không quá max */
fun docAnh(c: Context, u: Uri, max: Int): Bitmap? = runCatching {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, o) }
    var n = 1; while (max(o.outWidth, o.outHeight) / (n * 2) >= max) n *= 2
    val b = c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = n }) }!!
    val xoay = c.contentResolver.openInputStream(u)!!.use { androidx.exifinterface.media.ExifInterface(it).rotationDegrees }; val k = min(1f, max.toFloat() / max(b.width, b.height))
    if (xoay == 0 && k == 1f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postScale(k, k); postRotate(xoay.toFloat()) }, true)
}.getOrNull()

@Composable
private fun BangCai(cai: CaiAnh, dong: () -> Unit) {
    val c = LocalContext.current; val sc = rememberCoroutineScope(); var chonMau by remember { mutableStateOf(false) }
    val layLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) sc.launch { withContext(Dispatchers.IO) { docAnh(c, u, 1200)?.let { b -> val z = 300; Bitmap.createBitmap(z, z, Bitmap.Config.ARGB_8888).also { r -> val k = max(z / b.width.toFloat(), z / b.height.toFloat()); android.graphics.Canvas(r).drawBitmap(b, null, RectF((z - b.width * k) / 2, (z - b.height * k) / 2, (z + b.width * k) / 2, (z + b.height * k) / 2), Paint(Paint.FILTER_BITMAP_FLAG)) } } }?.let { cai.datHinh("logo", it) } } }
    val layHinh = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) sc.launch { withContext(Dispatchers.IO) { docAnh(c, u, 1200) }?.let { cai.datHinh("hinh", it) } } }
    val anh = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { dong() } }, Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp, 18.dp, 0.dp, 0.dp)).background(mau("#1B1B1B")).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp)) {
            Chu("Tùy chỉnh khung", Color.White, 18, dam = 700, dong = 25)
            Dong("Logo") { Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White)) { cai.logo?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }; NutChu("Chọn ảnh", mau("#2A2A2A")) { layLogo.launch(anh) }; NutChu("Bỏ", mau("#2A2A2A")) { cai.datHinh("logo", null) } }
            Dong("Hình bên phải", "Cỡ 1200 × 540 px") { Box(Modifier.size(89.dp, 40.dp).clip(RoundedCornerShape(6.dp)).background(mau("#111111")).border(1.dp, mau("#444444"), RoundedCornerShape(6.dp))) { cai.hinh?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }; NutChu("Chọn", mau("#2A2A2A")) { layHinh.launch(anh) }; NutChu("Bỏ", mau("#2A2A2A")) { cai.datHinh("hinh", null) } }
            Dong("Màu khung") { Box(Modifier.size(52.dp, 36.dp).background(mau(cai.mau), RoundedCornerShape(5.dp)).border(1.dp, mau("#777777"), RoundedCornerShape(5.dp)).bam(ten = "Đổi màu khung") { chonMau = !chonMau }) }
            if (chonMau) ChonMau(cai.mau) { cai.mau = it; cai.luu() }
            Dong("Dòng ghi chú") { BasicTextField(cai.ghi, { cai.ghi = it.take(60).replace("\n", " "); cai.luu() }, Modifier.weight(1f), singleLine = true, textStyle = kieu(Color.White, 16, 400), cursorBrush = SolidColor(Color.White), decorationBox = { t -> Box(Modifier.background(mau("#111111"), RoundedCornerShape(10.dp)).border(1.dp, mau("#444444"), RoundedCornerShape(10.dp)).padding(10.dp)) { if (cai.ghi.isEmpty()) Chu("VD: Tên nhân viên, công trình", mau("#777777"), 16, dam = 400); t() } }) }
            Dong("Hiện dấu ✓") { Hop(cai.dau, mau(cai.mau)) { cai.dau = !cai.dau; cai.luu() } }
            Dong("Hiện tọa độ GPS") { Hop(cai.toaDo, mau(cai.mau)) { cai.toaDo = !cai.toaDo; cai.luu() } }
            Chu("Giờ và vị trí luôn lấy thật từ điện thoại lúc bấm chụp, không chỉnh tay được.", mau("#999999"), 13, dam = 400, dong = 18.2, dongMax = 3)
            NutChu("Xong", mau(cai.mau), Modifier.fillMaxWidth(), dong)
        }
    }
}
@Composable private fun Dong(t: String, phu: String? = null, phai: @Composable RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Column { Chu(t, Color.White, 16, dam = 400, dong = 22.4); if (phu != null) Chu(phu, mau("#999999"), 13, dam = 400) }; if (t != "Dòng ghi chú") Spacer(Modifier.weight(1f)); phai() }
@Composable private fun Hop(bat: Boolean, m: Color, lam: () -> Unit) = Box(Modifier.size(24.dp).background(if (bat) m else Color.White, RoundedCornerShape(4.dp)).bam(lam = lam), Alignment.Center) { if (bat) Hinh(H.XONG, Color.White, 18) }
@Composable private fun ChonMau(m: String, doi: (String) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(mau(m).toArgb(), it) } }; var ve by remember { mutableIntStateOf(0) }
    fun ra() { ve++; doi(String.format("#%06x", android.graphics.Color.HSVToColor(hsv) and 0xffffff)) }
    @Composable fun Thanh(b: List<Color>, v: Float, dat: (Float) -> Unit) = Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(15.dp)).background(Brush.horizontalGradient(b))
        .pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(); d.consume(); dat((d.position.x / size.width).coerceIn(0f, 1f)); drag(d.id) { it.consume(); dat((it.position.x / size.width).coerceIn(0f, 1f)) } } }
        .drawBehind { drawCircle(Color.White, 11.dp.toPx(), Offset(15.dp.toPx() + v * (size.width - 30.dp.toPx()), size.height / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())) })
    ve.let { fun h(s: Float, v: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], s, v)))
        Thanh((0..6).map { i -> Color(android.graphics.Color.HSVToColor(floatArrayOf(i * 60f, 1f, 1f))) }, hsv[0] / 360) { hsv[0] = it * 359.9f; ra() }
        Thanh(listOf(h(0f, hsv[2]), h(1f, hsv[2])), hsv[1]) { hsv[1] = it; ra() }; Thanh(listOf(Color.Black, h(hsv[1], 1f)), hsv[2]) { hsv[2] = it; ra() } }
}
