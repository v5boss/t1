package com.v5boss.hoangboss

import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*

/** toMp4: bài đang phát thành video. Bảng chọn, khung xem trước, chỉnh ảnh, tiến trình, lưu vào thư viện */
class ToMp4 private constructor(private val e: Phat) {
    companion object { private var mot: ToMp4? = null; fun cua(e: Phat) = mot ?: ToMp4(e).also { mot = it }; private val DOC = setOf("MP3", "M4A", "AAC", "WAV", "FLAC", "OGG", "OPUS", "AMR", "MP4", "M4V", "MOV", "MKV", "WEBM", "3GP"); private val HINH = setOf("MP4", "M4V", "MOV", "WEBM", "MKV", "3GP") }
    private class Xong(val tep: File, val ten: String, val tin: String)
    var lam by mutableStateOf<Bai?>(null); var tien by mutableFloatStateOf(0f); var viec by mutableStateOf(""); @Volatile private var dung = false
    private val co = mutableStateMapOf<String, Xong>(); private var bang by mutableStateOf<Bai?>(null); private var xongCua by mutableStateOf<Bai?>(null); private var cai by mutableStateOf(CaiClip.doc(UngDung.cai.getString("rx_mk", null))); private var anh by mutableStateOf<List<AnhNen>>(emptyList())
    fun huy() { if (lam != null) { dung = true; viec = "đang huỷ…" } }
    private fun tenClip(b: Bai) = b.tua + (if (b.duoi in HINH) " (đen)" else "") + ".mp4"

    private fun chay(b: Bai, chu: String, dau: Double, pcm: Pcm?) { lam = b; tien = 0f; viec = "đọc tệp"; dung = false; val c = UngDung.ctx; val ca = cai; val L = anh
        e.sc.launch { val khoa = (c.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hoangboss:clip"); khoa.acquire(3 * 3600_000L)
            val kq = withContext(Dispatchers.Default) { try { runCatching { DungClip.lam(c, b.uri, pcm, ca, L, chu, dau, { dung }) { p, v -> tien = p; if (!dung) viec = v } } } finally { pcm?.dong() } }; if (khoa.isHeld) khoa.release(); lam = null; viec = ""
            kq.onSuccess { r -> co[b.khoa] = Xong(r.tep, tenClip(b), (if (ca.doc) "Dọc" else "Ngang") + (if (L.isNotEmpty()) " · ${L.size} ảnh" else "") + (if (ca.ov > 0) " · ${TEN_OV[ca.ov]}" else "") + (if (ca.dap) " · đập" else "") + (if (ca.song) " · sóng" else "") + (if (chu.isNotEmpty()) " · có chữ" else "") + " · ${gioNhac(r.giay)} · ${String.format(java.util.Locale.US, "%.1f", r.tep.length() / 1048576.0)} MB"); xongCua = b }
                .onFailure { if (it is Huy) e.baoLa("Đã huỷ video\n${b.tua}") else { android.util.Log.e("toMp4", "lỗi", it); e.baoLa("Không chuyển được\n${b.ten}", ms = 4000) } } } }

    @Composable fun Nut(huyDi: (Rect) -> Unit) { val m = LocalMP.current; val b = e.dang; val xong = b != null && co.containsKey(b.khoa); val bat = lam != null || xong || b != null && b.duoi in DOC; var o by remember { mutableStateOf(Rect.Zero) }
        Box(Modifier.height(36.dp).then(if (lam != null) Modifier.width(92.dp) else Modifier).graphicsLayer { alpha = if (bat) 1f else .35f }.onGloballyPositioned { o = it.boundsInRoot() }.clip(CircleShape).background(if (lam != null) mau("#0F2A17") else if (xong) m.chu else m.chinh).then(if (lam != null) Modifier.border(1.dp, m.neon, CircleShape) else Modifier).bam(ten = if (lam != null) "Đang tạo video, chạm để huỷ" else "Chuyển bài đang phát thành MP4", bat = bat) { if (lam != null) { if (!dung) huyDi(o) } else if (xong) xongCua = b else bang = b }, Alignment.Center) {
            if (lam != null) { Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(tien.coerceIn(0f, 1f)).background(m.chinh)); Chu("${(tien * 100).roundToInt()}%", Color.White, 14, dam = 800, so = true, font = Archivo) } else Chu(if (xong) "📷 Lưu" else "toMp4", if (xong) m.nen else Color.White, 14, Modifier.padding(horizontal = 12.dp), dam = 800, font = Archivo) } }

    @Composable fun BangClip(e: Phat) { bang?.let { b -> Chon(b) { bang = null } }; xongCua?.let { b -> co[b.khoa]?.let { DaXong(b, it) } ?: run { xongCua = null } } }

    @Composable private fun Hop(rong: Int, dong: () -> Unit, nd: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xaa000000)).pointerInput(Unit) { detectTapGestures { dong() } }.windowInsetsPadding(WindowInsets.safeDrawing).imePadding(), Alignment.Center) { val m = LocalMP.current; val r = minOf(rong.dp, maxWidth - 48.dp)
        Column(Modifier.padding(vertical = 16.dp).width(r).clip(RoundedCornerShape(16.dp)).background(m.menu).border(1.dp, m.neon, RoundedCornerShape(16.dp)).pointerInput(Unit) { detectTapGestures { } }, content = nd) }
    @Composable private fun RowScope.NutHop(t: String, c: Color, bat: Boolean = true, lam: () -> Unit) = Box(Modifier.weight(1f).height(46.dp).bam(ten = t, bat = bat, lam = lam), Alignment.Center) { Chu(t, if (bat) c else c.copy(alpha = .5f), 16, dam = 700, font = Archivo) }

    @Composable private fun DaXong(b: Bai, x: Xong) { val m = LocalMP.current; val c = LocalContext.current; val sc = rememberCoroutineScope(); var luu by remember { mutableStateOf(false) }
        fun ghi() { luu = true; sc.launch { val ok = withContext(Dispatchers.IO) { runCatching { DungClip.luuVideo(c, x.tep, x.ten) }.isSuccess }; luu = false; if (ok) { x.tep.delete(); co.remove(b.khoa); xongCua = null; e.baoLa("Đã lưu\n${x.ten}") } else e.baoLa("Chưa lưu được, bấm lại") } }
        val xin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) ghi() else e.baoLa("Chưa cho phép lưu") }
        Hop(300, {}) { Chu("✓ Đã tạo video", m.chu, 17, Modifier.fillMaxWidth().padding(16.dp, 16.dp, 16.dp, 4.dp), dam = 800, can = TextAlign.Center, font = Archivo); Chu(x.ten, m.chu, 14, Modifier.fillMaxWidth().padding(16.dp, 0.dp, 16.dp, 4.dp), can = TextAlign.Center, dongMax = 3, font = Archivo); Chu(x.tin, m.mo, 12, Modifier.fillMaxWidth().padding(16.dp, 0.dp, 16.dp, 16.dp), can = TextAlign.Center, dongMax = 3, font = Archivo); Vach()
            Row { NutHop("Xoá", m.chu, !luu) { x.tep.delete(); co.remove(b.khoa); xongCua = null; e.baoLa("Đã xoá video\n${x.ten}") }; Box(Modifier.width(1.dp).height(46.dp).background(m.vien)); NutHop(if (luu) "Đang lưu…" else "📷 Lưu", m.neon, !luu) { if (android.os.Build.VERSION.SDK_INT < 29 && c.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != 0) xin.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) else ghi() } } } }

    @Composable private fun RowScope.O(t: String, on: Boolean, mo: Boolean = false, cham: Color? = null, lam: () -> Unit) { val m = LocalMP.current; Row(Modifier.weight(1f).height(30.dp).graphicsLayer { alpha = if (mo) .35f else 1f }.background(mau("#18171B"), RoundedCornerShape(9.dp)).border(1.dp, if (on) m.neon else m.vien, RoundedCornerShape(9.dp)).bam(ten = t, lam = lam), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { if (cham != null) Box(Modifier.size(12.dp).background(cham, CircleShape)); Chu(t, if (on) m.chu else m.mo, 13, dam = 700, font = Archivo) } }
    @Composable private fun De(t: String, phu: String = "") = Row(Modifier.padding(bottom = 4.dp)) { Chu(t, LocalMP.current.mo, 12, Modifier.weight(1f, false), dam = 700, font = Archivo); if (phu.isNotEmpty()) Chu(" $phu", LocalMP.current.neon, 12, dam = 700, font = Archivo) }
    @Composable private fun O5(nd: @Composable RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), Arrangement.spacedBy(5.dp), content = nd)

    @Composable private fun Chon(b: Bai, dong: () -> Unit) {
        val m = LocalMP.current; val c = LocalContext.current; val sc = rememberCoroutineScope(); var chu by remember { mutableStateOf(e.loi[b.khoa] ?: "") }; var giay by remember { mutableStateOf(cai.moiAnh.let { if (it % 1 == 0f) "${it.toInt()}" else "$it".replace('.', ',') }) }; var dai by remember { mutableDoubleStateOf(e.dai / 1000.0) }; var dau by remember { mutableDoubleStateOf(e.gio / 1000.0) }
        var pcm by remember { mutableStateOf<Pcm?>(null) }; var dinh by remember { mutableStateOf<FloatArray?>(null) }; var docHong by remember { mutableStateOf(false) }; var thu by remember { mutableStateOf<MediaPlayer?>(null) }; var suaAnh by remember { mutableStateOf<Pair<AnhNen, Boolean>?>(null) }; var docAnh by remember { mutableStateOf("") }; val giu = remember { booleanArrayOf(false) }
        fun tatThu() { thu?.let { runCatching { it.stop() }; it.release() }; thu = null }
        DisposableEffect(b) { e.nghi(); onDispose { tatThu(); if (!giu[0]) pcm?.dong(); e.tiep() } }
        LaunchedEffect(b) { var bo = false; val v = async(Dispatchers.IO) { runCatching { DungClip.giaiMa(c, b.uri, { bo || !isActive }) } }; try { v.await().onSuccess { p -> pcm = p; dai = p.giay; dinh = withContext(Dispatchers.Default) { DungClip.dinhSong(p) } }.onFailure { docHong = true } } finally { bo = true } }
        LaunchedEffect(thu) { val t = thu ?: return@LaunchedEffect; while (true) { delay(100); val d = DungClip.doan(cai, dai, dau) ?: (0.0 to dai); val v = runCatching { t.currentPosition / 1000.0 }.getOrNull() ?: break; if (v >= d.first + d.second || v < d.first - 1) t.seekTo((d.first * 1000).toInt()) } }
        val layAnh = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(100)) { us -> sc.launch { val moi = ArrayList<AnhNen>(); us.forEachIndexed { i, u -> if (us.size > 1) docAnh = "Ảnh ${i + 1}/${us.size}" else docAnh = "Đọc ảnh"; val a = withContext(Dispatchers.IO) { docAnh(c, u, 2160)?.let { AnhNen(it) } }; if (a == null) e.baoLa("Không mở được ảnh") else { moi.add(a); anh = anh + a } }; docAnh = ""; if (moi.size == 1) suaAnh = moi[0] to true } }
        BackHandler { dong() }
        Hop(340, dong) { Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Chu("Chuyển sang MP4", m.chu, 17, Modifier.padding(top = 12.dp, bottom = 6.dp), dam = 800, font = Archivo)
            O5 { O("▯ Dọc 9:16", cai.doc) { cai = cai.copy(doc = true) }; O("▭ Ngang 16:9", !cai.doc) { cai = cai.copy(doc = false) } }
            De("HIỆU ỨNG TRÊN CLIP"); O5 { (1..4).forEach { v -> O(TEN_OV[v], cai.ov == v) { cai = cai.copy(ov = if (cai.ov == v) 0 else v) } } }
            O5 { O("Đập", cai.dap) { cai = cai.copy(dap = !cai.dap) }; O("Sóng", cai.song) { cai = cai.copy(song = !cai.song) }; O("Mơ", cai.mo) { cai = cai.copy(mo = !cai.mo) }; O("Màu", false, cham = mau(cai.mau)) { cai = cai.copy(mau = MAU_CLIP[(MAU_CLIP.indexOfFirst { it.second == cai.mau } + 1) % MAU_CLIP.size].second) } }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).background(mau("#18171B"), RoundedCornerShape(9.dp)).border(1.dp, m.vien, RoundedCornerShape(9.dp)).padding(4.dp, 3.dp), Arrangement.SpaceBetween) { MAU_CLIP.forEach { (n, k) -> val on = k == cai.mau; Box(Modifier.size(28.dp).border(if (on) 2.dp else 1.dp, if (on) m.chu else m.vien, CircleShape).bam(ten = n) { cai = cai.copy(mau = k) }, Alignment.Center) { Box(Modifier.size(if (on) 16.dp else 18.dp).background(mau(k), CircleShape)) } } }
            De("NHẠC: ${b.ten}" + if (pcm != null) " · ${gioNhac(dai)}" else ""); val d = DungClip.doan(cai, dai, dau); val hieu = if (dai > 0 && d == null) 0 else cai.dai
            O5 { listOf(15, 30, 45, 0).forEach { l -> O(if (l == 0) "Cả bài" else "${l}s", l == hieu, l > 0 && dai > 0 && dai <= l) { if (l > 0 && dai > 0 && dai <= l) e.baoLa("Bài chỉ dài ${gioNhac(dai)}") else cai = cai.copy(dai = l) } } }
            if (hieu != 0) Column(Modifier.padding(bottom = 8.dp)) { Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Chu("Đoạn nhạc", m.mo, 12, dam = 700, font = Archivo); Chu(if (docHong) "không đọc được sóng nhạc" else if (dinh == null) "đang đọc sóng nhạc…" else d?.let { "${gioNhac(it.first)} – ${gioNhac(it.first + it.second)}" } ?: "", m.chu, 12, Modifier.weight(1f), dam = 700, can = TextAlign.End, so = true, font = Archivo)
                    Box(Modifier.size(40.dp, 26.dp).background(mau("#18171B"), CircleShape).border(1.dp, m.vien, CircleShape).bam(ten = "Nghe thử") { if (thu != null) tatThu() else runCatching { MediaPlayer().apply { setDataSource(c, b.uri); prepare(); seekTo(((DungClip.doan(cai, dai, dau)?.first ?: 0.0) * 1000).toInt()); start() } }.onSuccess { thu = it } }, Alignment.Center) { Hinh(if (thu != null) H.DUNG else H.PHAT, m.chu, 16) } }
                Canvas(Modifier.fillMaxWidth().height(34.dp).background(mau("#121115"), RoundedCornerShape(8.dp)).pointerInput(dinh != null) { if (dinh != null) awaitEachGesture { val g = awaitFirstDown(); g.consume(); val o = DungClip.doan(cai, dai, dau) ?: return@awaitEachGesture; val ts = g.position.x / size.width * dai; var s0 = o.first; if (ts < o.first || ts > o.first + o.second) { s0 = (ts - o.second / 2).coerceIn(0.0, dai - o.second); dau = s0 }; drag(g.id) { it.consume(); dau = (s0 + (it.position.x - g.position.x) / size.width * dai).coerceIn(0.0, dai - o.second) }; thu?.seekTo((dau * 1000).toInt()) } }) {
                    val p = dinh ?: return@Canvas; val o = d ?: return@Canvas; val x0 = (o.first / dai * size.width).toFloat(); val x1 = ((o.first + o.second) / dai * size.width).toFloat(); val bw = size.width / p.size; p.forEachIndexed { i, v -> val x = i * bw; val h = max(2.dp.toPx(), v * (size.height - 8.dp.toPx())); drawRect(if (x + bw > x0 && x < x1) Color.White else mau("#55535B"), Offset(x + bw * .15f, (size.height - h) / 2), Size(max(1f, bw * .7f), h)) }; drawRoundRect(m.neon, Offset(x0 + 1.dp.toPx(), 1.dp.toPx()), Size(max(4.dp.toPx(), x1 - x0 - 2.dp.toPx()), size.height - 2.dp.toPx()), CornerRadius(6.dp.toPx()), style = Stroke(2.dp.toPx())) } }
            val tong = d?.second ?: if (dai > 0) dai else 180.0; val soHien = min(anh.size, ceil(tong / cai.moiAnh).toInt())
            val ben: @Composable (Modifier) -> Unit = { md -> Column(md, Arrangement.spacedBy(8.dp)) {
                Column { De("Chữ dưới", "(theo màu)"); ONhap(chu, "Nhập chữ…") { chu = it.take(200) } }; Column { De("Giây mỗi ảnh", if (soHien < anh.size) "hiện $soHien/${anh.size}" else ""); ONhap(giay, "", true) { giay = it.take(5); it.replace(',', '.').toFloatOrNull()?.let { v -> if (v > 0) cai = cai.copy(giay = v) } } }
                if (anh.isEmpty()) NutTron("Chọn ảnh…", Modifier.fillMaxWidth()) { layAnh.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } else { val kt = cai.kieu(anh.size); NutTron("Chuyển: ${TEN_LAT[kt]}", Modifier.fillMaxWidth(), 9) { cai = if (anh.size == 1) cai.copy(lat1 = LAT1_SAU[kt] ?: "fade") else cai.copy(lat = LAT_SAU[kt] ?: "fade") }
                    val co = if (cai.doc) 38.dp else 46.dp; @OptIn(ExperimentalLayoutApi::class) FlowRow(Modifier.fillMaxWidth().heightIn(max = 114.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(5.dp), Arrangement.spacedBy(5.dp)) { Box(Modifier.size(co).background(mau("#18171B"), RoundedCornerShape(8.dp)).border(1.dp, m.vien, RoundedCornerShape(8.dp)).bam(ten = "Thêm ảnh") { layAnh.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Alignment.Center) { Chu("+", m.chu, 20, dam = 700) }
                        anh.forEachIndexed { i, a -> Box(Modifier.size(co).clip(RoundedCornerShape(8.dp)).bam(ten = "Ảnh ${i + 1}") { suaAnh = a to false }) { Image(remember(a) { a.nho.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop); Chu("${i + 1}", Color.White, 10, Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 1.dp), dam = 800) } } } } } }
            if (cai.doc) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { Truoc(chu.trim(), tong, Modifier.width(150.dp).aspectRatio(9f / 16)); ben(Modifier.weight(1f)) } else Column(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { Truoc(chu.trim(), tong, Modifier.fillMaxWidth().aspectRatio(16f / 9)); ben(Modifier.fillMaxWidth()) } }
            Vach(); Row { NutHop("Huỷ", m.chu) { dong() }; Box(Modifier.width(1.dp).height(46.dp).background(m.vien)); NutHop(docAnh.ifEmpty { "Chuyển" }, m.neon, docAnh.isEmpty()) { cai = cai.copy(giay = cai.moiAnh); UngDung.cai.edit().putString("rx_mk", cai.ghi()).apply(); giu[0] = pcm != null; chay(b, chu.trim(), dau, pcm); dong() } } }
        suaAnh?.let { (a, moi) -> ChinhAnh(a, moi, cai) { kq -> if (kq == "xoa" || kq == "huy" && moi) anh = anh - a; suaAnh = null; anh = anh.toList() } }
    }
    @Composable private fun NutTron(t: String, md: Modifier, bo: Int = 99, lam: () -> Unit) = Box(md.height(30.dp).background(mau("#18171B"), RoundedCornerShape(bo.dp)).border(1.dp, LocalMP.current.vien, RoundedCornerShape(bo.dp)).bam(ten = t, lam = lam), Alignment.Center) { Chu(t, LocalMP.current.chu, 13, dam = 700, font = Archivo) }
    @Composable private fun ONhap(v: String, goi: String, so: Boolean = false, doi: (String) -> Unit) { val m = LocalMP.current; BasicTextField(v, { doi(it.replace("\n", " ")) }, Modifier.fillMaxWidth(), singleLine = true, textStyle = kieu(m.chu, 16, 500, Archivo), cursorBrush = SolidColor(m.neon), keyboardOptions = if (so) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default, decorationBox = { t -> Box(Modifier.height(34.dp).background(mau("#18171B"), RoundedCornerShape(9.dp)).border(1.dp, m.vien, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp), Alignment.CenterStart) { if (v.isEmpty()) Chu(goi, m.mo, 16, font = Archivo); t() } }) }
    /** Khung xem trước chạy liên tục bằng nhịp giả */
    @Composable private fun Truoc(chu: String, tong: Double, md: Modifier) { var t by remember { mutableFloatStateOf(0f) }; LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t = (it - t0) / 1e9f } }; val v = remember(cai, chu) { VeClip(cai, chu) }; val f = remember { NhipGia() }
        BoxWithConstraints(md.clip(RoundedCornerShape(8.dp)).border(1.dp, LocalMP.current.vien, RoundedCornerShape(8.dp))) { val w = constraints.maxWidth; val h = constraints.maxHeight; val nen = remember(anh, cai.doc, cai.mo, w, h) { if (anh.isEmpty() || w <= 0) null else NenClip(anh, cai, w, h) }; Canvas(Modifier.fillMaxSize()) { val s = t % max(1.0, tong).toFloat(); drawIntoCanvas { c -> val n = c.nativeCanvas; n.save(); val k = size.width / cai.khung.first; n.scale(k, k); n.clipRect(0f, 0f, cai.khung.first.toFloat(), cai.khung.second.toFloat()); v.ve(n, s.toInt(), tong, nen, f.toi(s)); n.restore() } } } }

    /** Chỉnh ảnh trong khung: 1 ngón kéo, 2 ngón phóng, chạm đúp đổi Lấp đầy / Vừa khung */
    @Composable private fun ChinhAnh(a: AnhNen, moi: Boolean, cai: CaiClip, xong: (String) -> Unit) { val m = LocalMP.current; val truoc = remember { a.dat }; var d by remember { mutableStateOf(a.datCho(cai)) }; val (FW, FH) = cai.khung; val anhI = remember(a) { a.b.asImageBitmap() }; fun huy() { a.dat = truoc; xong("huy") }; BackHandler { huy() }
        Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(14.dp, 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Chu("Huỷ", m.chu, 16, Modifier.bam { huy() }.padding(4.dp, 6.dp), dam = 700, font = Archivo); Chu("Chỉnh ảnh · ${if (cai.doc) "Dọc 9:16" else "Ngang 16:9"}", m.chu, 16, dam = 800, font = Archivo); Chu("OK", m.neon, 16, Modifier.bam { a.dat = d; xong("ok") }.padding(4.dp, 6.dp), dam = 900, font = Archivo) }
            Canvas(Modifier.weight(1f).fillMaxWidth().pointerInput(a) { detectTapGestures(onDoubleTap = { val day = a.vua(cai, true); d = if (abs(d.s - day.s) < 1e-6 && d.cx == day.cx && d.cy == day.cy) a.vua(cai, false) else day }) }.pointerInput(a) { val pad = 20.dp.toPx(); detectTransformGestures { tam, keo, phong, _ -> val k = min((size.width - pad * 2) / FW, (size.height - pad * 2) / FH); val fx = (size.width - FW * k) / 2; val fy = (size.height - FH * k) / 2; val ns = (d.s * phong).coerceIn(a.vua(cai, false).s * .3f, a.vua(cai, true).s * 8); val f = ns / d.s; val x1 = (tam.x - fx) / k; val y1 = (tam.y - fy) / k; val x0 = x1 - keo.x / k; val y0 = y1 - keo.y / k; d = d.copy(s = ns, cx = x1 + (d.cx - x0) * f, cy = y1 + (d.cy - y0) * f) } }) {
                val pad = 20.dp.toPx(); val k = min((size.width - pad * 2) / FW, (size.height - pad * 2) / FH); val o = Size(FW * k, FH * k); val x = (size.width - o.width) / 2; val y = (size.height - o.height) / 2; val dw = a.b.width * d.s * k; val dh = a.b.height * d.s * k; val ix = x + d.cx * k - dw / 2; val iy = y + d.cy * k - dh / 2
                fun ve() { drawImage(anhI, dstOffset = IntOffset(ix.roundToInt(), iy.roundToInt()), dstSize = IntSize(max(1, dw.roundToInt()), max(1, dh.roundToInt()))) }; clipRect { ve(); drawRect(Color(0xa6000000)) }; clipRect(x, y, x + o.width, y + o.height) { drawRect(Color.Black); ve() }; drawRect(Color.White, Offset(x, y), o, style = Stroke(1.5.dp.toPx())) }
            Chu("Kéo để di chuyển · 2 ngón để phóng to / thu nhỏ", m.mo, 12, Modifier.fillMaxWidth().padding(bottom = 4.dp), can = TextAlign.Center, font = Archivo)
            Row(Modifier.fillMaxWidth().padding(14.dp, 10.dp, 14.dp, 14.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) { listOf("Lấp đầy" to { d = a.vua(cai, true) }, "Vừa khung" to { d = a.vua(cai, false) }, "↺" to { d = a.vua(cai, true) }, "Xoá ảnh" to { xong("xoa") }).forEach { (t, l) -> Box(Modifier.height(34.dp).background(m.tam, CircleShape).border(1.dp, m.vien, CircleShape).bam(ten = t, lam = l).padding(horizontal = 14.dp), Alignment.Center) { Chu(t, if (t == "Xoá ảnh") m.neon else m.chu, 14, dam = 700, font = Archivo) } } } } }
}
@Composable internal fun NutClip(c: ToMp4, huy: (Rect) -> Unit) = c.Nut(huy)
