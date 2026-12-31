package com.v5boss.hoangboss

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.OrientationEventListener
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

class MauPhat(val nen: Color, val tam: Color, val vien: Color, val chinh: Color, val neon: Color, val vong: Color, val dau: Color, val menu: Color, val nhanBat: Color) { val chu = mau("#F3EDE4"); val mo = mau("#9A948C") }
val MAU_NHAC = MauPhat(mau("#111013"), mau("#1B1A1F"), mau("#2A2830"), mau("#178038"), mau("#30D158"), mau("#30D158"), mau("#141317"), mau("#211F25"), mau("#2A1C1D"))
val MAU_PHIM = MauPhat(mau("#0E1210"), mau("#171D19"), mau("#253029"), mau("#22C55E"), mau("#2EE66B"), mau("#22C55E"), mau("#111613"), mau("#1A221D"), mau("#15281C"))
internal val LocalMP = staticCompositionLocalOf { MAU_NHAC }

private sealed class Bang(val o: Rect) { class Gan(val b: Bai, o: Rect) : Bang(o); class Xoa(val b: Bai, o: Rect) : Bang(o); class HuyClip(o: Rect) : Bang(o) }
/** Trạng thái cửa sổ nhỏ, MainActivity cập nhật */
object KhungNho { var bat by mutableStateOf(false); var vao: (() -> Boolean)? = null }

@Composable
fun ManPhat(e: Phat, veNha: () -> Unit) {
    val m = if (e.phim) MAU_PHIM else MAU_NHAC; val act = LocalContext.current as? Activity; val sc = rememberCoroutineScope()
    var bang by remember { mutableStateOf<Bang?>(null) }; var nguon by remember { mutableStateOf(false) }; var sang by remember { mutableFloatStateOf(UngDung.cai.getFloat(if (e.phim) "vx_sg" else "rx_sg", -1f)) }; val clip = remember { if (e.phim) null else ToMp4.cua(e) }
    val cf = LocalConfiguration.current; val mayNgang = cf.orientation == Configuration.ORIENTATION_LANDSCAPE && cf.screenHeightDp <= 600; var boNgang by remember { mutableStateOf(false) }; val ngang = e.phim && mayNgang && !boNgang; var noi by remember { mutableStateOf(false) }
    LaunchedEffect(mayNgang) { if (!mayNgang) { boNgang = false; noi = false } }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { e.quayLai() }; LifecycleEventEffect(Lifecycle.Event.ON_STOP) { e.hien = false; if (e.phim && !KhungNho.bat) e.nghi() }
    DisposableEffect(Unit) { e.napLai(); e.quayLai(); act?.window?.let { w -> if (sang >= 0) w.attributes = w.attributes.apply { screenBrightness = max(.01f, sang) } }; onDispose { e.hien = false; act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = -1f }; w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }; act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED } }
    LaunchedEffect(e.chay, clip?.lam != null) { if ((e.phim && e.chay) || clip?.lam != null) act?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else act?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    if (e.phim) XoayTuDo(act)
    val layCay = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u -> if (u != null) e.themCay(u) }
    val layAnh = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(100)) { us -> if (us.isNotEmpty()) e.themAlbum(us) }
    val quyen = remember { if (Build.VERSION.SDK_INT >= 33) (if (e.phim) arrayOf(Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)) else if (Build.VERSION.SDK_INT < 29) arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE) }
    val xin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.any { it }) e.quet() else e.baoLa("Chưa cho phép đọc ${if (e.phim) "video" else "nhạc"}\nBật ở Cài đặt > Ứng dụng > Hoàng Boss", ms = 4000) }
    val hoi = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r -> val k = e.xinHoi; e.xinHoi = null; k?.second?.invoke(r.resultCode == Activity.RESULT_OK) }
    LaunchedEffect(e.xinHoi) { e.xinHoi?.let { runCatching { hoi.launch(IntentSenderRequest.Builder(it.first).build()) }.onFailure { e.xinHoi = null } } }
    fun chonNguon(k: String) { nguon = false; when (k) { "album" -> layAnh.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)); "dir" -> runCatching { layCay.launch(null) }.onFailure { e.baoLa("Máy không có trình chọn thư mục") }; else -> if (quyen.any { act?.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) e.quet() else xin.launch(quyen) } }
    fun denBai(giua: Boolean) { val t = e.pf ?: return; if (e.xem !== t) e.moTab(t); sc.launch { delay(30); cuonDen(t, e.dang ?: return@launch, giua, true, true) } }
    fun xoayNgang() { if (ngang) { if (cf.orientation == Configuration.ORIENTATION_LANDSCAPE) { noi = false; act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT } } else if (mayNgang) boNgang = false else act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }
    BackHandler { if (bang != null) bang = null else if (nguon) nguon = false else if (noi) noi = false else if (ngang) xoayNgang() else if (e.phim) { e.nghi(); e.muon = false; veNha() } else veNha() }
    val manh = remember { movableContentOf { md: Modifier -> ManhPhim(e, md) } }

    CompositionLocalProvider(LocalMP provides m, LocalXoay provides ::xoayNgang) {
        if (e.phim && KhungNho.bat) { Box(Modifier.fillMaxSize().background(Color.Black)) { manh(Modifier.fillMaxSize()) }; return@CompositionLocalProvider }
        BoxWithConstraints(Modifier.fillMaxSize().background(m.nen)) {
            val W = maxWidth; val Hc = maxHeight; val le = max(12f, W.value * .04f).dp
            if (ngang) Ngang(e, W, Hc, nguon, { nguon = it }, ::chonNguon, noi, { noi = it }, { bang = it }, ::xoayNgang, { denBai(true) }, manh)
            else Column(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().zIndexTren().drawBehind { drawRect(Brush.verticalGradient(0f to m.neon.copy(alpha = .6f), .35f to m.neon.copy(alpha = .22f), 1f to m.neon.copy(alpha = 0f), startY = size.height, endY = size.height + 14.dp.toPx()), Offset(0f, size.height), Size(size.width, 14.dp.toPx())); drawRect(m.neon, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())); drawRect(m.dau, size = Size(size.width, size.height - 1.dp.toPx())) }.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(top = 8.dp, bottom = 1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 820.dp).padding(horizontal = le)) {
                        Row(Modifier.fillMaxWidth().height(36.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { TenApp(e, 22); ChuDang(e, clip, Modifier.weight(1f)) { denBai(true) }
                            Row(Modifier.padding(end = 14.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { if (clip != null) NutClip(clip) { r -> bang = Bang.HuyClip(r) }; NutXanh(H.SAU, if (e.phim) "Video sau" else "Bài sau") { e.buoc(1) } }
                            NutNguon(nguon) { nguon = !nguon } }
                        BangNguon(e, nguon, ::chonNguon)
                        if (e.phim) manh(Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(max = Hc * .42f).aspectRatio(16f / 9, W * 9 / 16 > Hc * .42f).align(Alignment.CenterHorizontally))
                    }
                    ThanhTab(e, Modifier.widthIn(max = 820.dp).padding(horizontal = le, vertical = 8.dp))
                }
                DanhSach(e, Modifier.weight(1f), le, true) { bang = it }
            }
            if (!ngang) {
                val day = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(); val don = mayNgang
                ThanhKeo(H.LOA, "Âm lượng", e.am, Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = if (don) W / 2 + 66.dp else 76.dp, bottom = day + if (don) 16.dp else 74.dp)) { e.datAm(it) }
                ThanhKeo(H.SANG, "Độ sáng", if (sang < 0) .5f else sang, Modifier.align(Alignment.BottomStart).padding(start = if (don) W / 2 + 6.dp else 16.dp, end = 76.dp, bottom = day + 16.dp)) { sang = it; UngDung.cai.edit().putFloat(if (e.phim) "vx_sg" else "rx_sg", it).apply(); act?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = max(.01f, it) } } }
                NutNguonTat(m.vong, "Chạy ngầm", Modifier.align(Alignment.BottomEnd).padding(end = if (don) W / 2 + 6.dp else 16.dp, bottom = day + if (don) 16.dp else 74.dp)) { if (!e.muon || e.dang == null) e.baoLa(if (e.phim) "Chưa phát video nào" else "Chưa phát bài nào") else if (e.phim) { if (KhungNho.vao?.invoke() != true) e.baoLa("Không bật được khung nhỏ để chạy ngầm") } else veNha() }
                NutNguonTat(mau("#FF453A"), "Thoát hẳn", Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = day + 16.dp)) { e.thoat(); veNha() }
            }
            bang?.let { b -> MenuDuoi(b.o, { bang = null }) { when (b) { is Bang.Gan -> MenuNhan(e, b.b); is Bang.Xoa -> MenuXoa(e, b.b) { bang = null }; is Bang.HuyClip -> { MucMenu(null, "Huỷ video đang tạo", mau("#FF6B60")) { bang = null; clip?.huy() }; Vach(); MucMenu(null, "Làm tiếp") { bang = null } } } } }
            e.bao?.let { t -> Row(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 8.dp, end = 8.dp, bottom = if (ngang) 14.dp else if (mayNgang) 76.dp else 134.dp).background(m.chu, RoundedCornerShape(10.dp)).padding(14.dp, 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f, false), horizontalAlignment = Alignment.CenterHorizontally) { t.dong.forEachIndexed { i, d -> Chu(d, m.nen, if (d.length > 42) 12 else 14, dam = if (i == 0 && t.dong.size > 1) 700 else 500, dong = 19, font = Archivo) } }
                if (t.nut != null) Chu(t.nut, m.chinh, 14, Modifier.bam { e.bao = null; t.lam?.invoke() }.padding(4.dp), dam = 900, font = Archivo) } }
            if (clip != null) clip.BangClip(e)
        }
    }
}
private fun Modifier.zIndexTren() = this.graphicsLayer { clip = false }.then(Modifier.zIndex(2f))

/** Khi app tự xoay ngang/dọc, đợi máy nghiêng đúng chiều đó rồi trả quyền xoay lại cho máy */
@Composable private fun XoayTuDo(act: Activity?) { DisposableEffect(act) { val ng = act?.let { a -> object : OrientationEventListener(a) { override fun onOrientationChanged(g: Int) { if (g < 0) return; val doc = g < 25 || g > 335; val ngang = g in 65..115 || g in 245..295; val q = a.requestedOrientation
        if ((doc && q == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT || ngang && q == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) && Settings.System.getInt(a.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1) a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED } } }; ng?.enable(); onDispose { ng?.disable() } } }

@Composable private fun TenApp(e: Phat, co: Int) = Chu(e.app.ten, LocalMP.current.chu, co, dam = 900, font = Archivo, dong = co, cach = (-.02f).em, tran = TextOverflow.Visible)
@Composable internal fun NutXanh(h: List<Net>, ten: String, nen: Color = LocalMP.current.chinh, mauH: Color = Color.White, lam: () -> Unit) = Box(Modifier.size(44.dp, 36.dp).background(nen, CircleShape).bam(ten = ten, lam = lam), Alignment.Center) { Hinh(h, mauH, 20) }
@Composable private fun NutNguon(mo: Boolean, lam: () -> Unit) { val m = LocalMP.current; NutXanh(H.THUMUC, "Thêm nhạc", if (mo) m.chu else m.chinh, if (mo) m.nen else Color.White, lam) }

@Composable private fun ColumnScope.BangNguon(e: Phat, mo: Boolean, chon: (String) -> Unit) { val m = LocalMP.current
    AnimatedVisibility(mo, enter = expandVertically(tween(280)) + fadeIn(tween(200)), exit = shrinkVertically(tween(280)) + fadeOut(tween(200))) { Column(Modifier.padding(top = 8.dp)) {
        listOf(listOf("album", "Album ảnh", if (e.phim) "Chọn video trong ứng dụng Ảnh" else "Lấy tiếng từ video trong ứng dụng Ảnh"), listOf("dir", "Một thư mục", if (e.phim) "Chỉ video nằm trong thư mục đó" else "Nhạc và video nằm trong thư mục đó"), listOf("all", "Quét toàn bộ", if (e.phim) "Mọi video có trong máy" else "Mọi nhạc và video có trong máy")).forEachIndexed { i, (k, t, p) ->
            if (i > 0) Vach(); Row(Modifier.fillMaxWidth().heightIn(min = 63.dp).bam(ten = t) { chon(k) }.padding(2.dp, 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(m.chinh, RoundedCornerShape(14.dp)), Alignment.Center) { Hinh(if (i == 0) H.ALBUM else if (i == 1) H.MOTTM else if (e.phim) H.QUETHINH else H.QUETNHAC, Color.White, 29) }
                Column(Modifier.weight(1f)) { Chu(t, m.chu, 17, dam = 700, dong = 21, font = Archivo); Chu(p, m.mo, 12.5, dong = 16, font = Archivo) }; Hinh(H.MUITEN, m.mo, 17) } } } } }
@Composable internal fun Vach() = Box(Modifier.fillMaxWidth().height(1.dp).background(LocalMP.current.vien))

/** Tên bài đang phát chạy ngang, đứng lại khi dừng nhạc */
@Composable private fun ChuDang(e: Phat, clip: ToMp4?, md: Modifier, lam: () -> Unit) { val m = LocalMP.current; val b = e.dang; val lamClip = clip?.lam; val t = if (lamClip != null) lamClip.tua + (if (clip.viec.isNotEmpty()) " · " + clip.viec else "") else b?.duong
    Box(md.height(28.dp).drawWithContent { drawRect(m.tam); if (lamClip != null) drawRect(mau("#178038").copy(alpha = .25f), size = Size(size.width * clip.tien, size.height)); drawContent(); drawRect(if (b != null) m.chinh.copy(alpha = .4f) else m.vien, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
        val n = m.dau; drawRect(Brush.horizontalGradient(listOf(n, n.copy(alpha = 0f)), endX = 10.dp.toPx())); drawRect(Brush.horizontalGradient(listOf(n.copy(alpha = 0f), n), startX = size.width - 14.dp.toPx())) }.bam(ten = "Đến bài đang phát", lam = lam), Alignment.CenterStart) {
        if (t == null || lamClip != null) Chu(t ?: "Chưa phát", if (lamClip != null) m.chu else m.mo, 13, Modifier.padding(horizontal = 8.dp), dam = 700, font = Archivo) else ChuChay(t, if (e.phim) m.chinh else m.neon, 13, 700, 40f, e.chay, 8.dp) } }
@Composable internal fun ChuChay(t: String, mauC: Color, co: Number, dam: Int, toc: Float, chay: Boolean, le: Dp = 0.dp) { val do_ = rememberTextMeasurer(); val st = kieu(mauC, co, dam, Archivo); val don = t + "\u00a0\u00a0\u00a0•\u00a0\u00a0\u00a0"; val o = remember(don, st) { do_.measure(don, st, softWrap = false, maxLines = 1) }; var x by remember(t) { mutableFloatStateOf(0f) }; val d = LocalDensity.current.density
    LaunchedEffect(t, chay) { if (chay) { var c = withFrameNanos { it }; while (true) withFrameNanos { n -> x = (x + (n - c) / 1e9f * toc * d) % o.size.width; c = n } } }
    Canvas(Modifier.fillMaxWidth().height(with(LocalDensity.current) { o.size.height.toDp() }).clipToBounds()) { var p = le.toPx() - x; while (p < size.width) { drawText(o, topLeft = Offset(p, 0f)); p += o.size.width } } }

/** Ô chữ sửa ngay tại chỗ, không viền, không đổi chiều cao */
@Composable internal fun SuaTaiCho(dau: String, st: TextStyle, md: Modifier, goiY: String = "", max: Int = 200, tay: Color = Color.White, bamXong: Int = 0, xong: (String) -> Unit) { var v by remember { mutableStateOf(TextFieldValue(dau, TextRange(0, dau.length))) }; val f = remember { FocusRequester() }; var co by remember { mutableStateOf(false) }; var roi by remember { mutableStateOf(false) }
    fun het() { if (!roi) { roi = true; xong(v.text) } }
    BasicTextField(v, { if (it.text.length <= max) v = it.copy(text = it.text.replace("\n", " ")) }, md.focusRequester(f).onFocusChanged { if (it.isFocused) co = true else if (co) het() }, textStyle = st, singleLine = true, cursorBrush = SolidColor(tay), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions { het() }, decorationBox = { o -> Box { if (v.text.isEmpty() && goiY.isNotEmpty()) BasicText(goiY, style = st.copy(color = st.color.copy(alpha = .55f)), maxLines = 1); o() } })
    LaunchedEffect(Unit) { f.requestFocus() }; LaunchedEffect(bamXong) { if (bamXong > 0) het() } }

@Composable private fun ThanhTab(e: Phat, md: Modifier) { val m = LocalMP.current; var sua by remember { mutableStateOf<Tab?>(null) }; var xong by remember { mutableIntStateOf(0) }; val cuon = rememberLazyListState(); val so = e.tabs.indexOf(e.xem)
    LaunchedEffect(so, e.tabs.size) { if (so >= 0 && cuon.layoutInfo.visibleItemsInfo.none { it.index == so && it.offset >= 0 && it.offset + it.size <= cuon.layoutInfo.viewportEndOffset }) cuon.animateScrollToItem(so) }
    Row(md.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        LazyRow(Modifier.weight(1f).height(36.dp), cuon, horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(e.tabs, { it.id }) { t -> val on = t === e.xem; val nen = if (on) m.chinh else m.tam
            Row(Modifier.height(36.dp).widthIn(max = 180.dp).background(nen, RoundedCornerShape(10.dp)).border(1.dp, if (on) m.chinh else m.vien, RoundedCornerShape(10.dp)).bam(ten = t.ten, giu = { e.moTab(t); sua = t }) { if (sua !== t) { if (t !== e.xem) e.moTab(t) else e.doiXep(t) } }.padding(horizontal = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f, false)) { if (sua === t) SuaTaiCho(t.ten, kieu(Color.White, 14, 700, Archivo, 15.4), Modifier.width(110.dp), max = 40, bamXong = xong) { sua = null; xong = 0; e.doiTen(t, it) } else Chu(t.ten, if (on) Color.White else m.chu, 14, dam = 700, dong = 15.4, font = Archivo)
                    Chu("${XEP_NHAN[t.xep]} | (${t.bai.size})", if (on) Color(0xccffffff) else m.mo, 8, dong = 9, so = true, font = Archivo) }
                if (sua === t) Box(Modifier.size(24.dp).background(Color.White, CircleShape).bam(ten = "Lưu tên") { xong++ }, Alignment.Center) { Hinh(H.DAU, m.chinh, 16) } } } }
        val on = e.xem === e.YEU; Row(Modifier.height(36.dp).background(if (on) m.chinh else m.tam, RoundedCornerShape(10.dp)).border(1.dp, if (on) m.chinh else m.vien, RoundedCornerShape(10.dp)).bam(ten = "Bài yêu thích") { if (!on) e.moTab(e.YEU) else if (e.pf === e.YEU) e.cuonToi++ }.padding(start = 8.dp, end = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Hinh(H.SAO, if (on) Color.White else m.chinh, 18); Chu("${e.yeuHet.size}", if (on) Color(0xccffffff) else m.mo, 11, so = true, font = Archivo) } } }

/** Đưa bài đang phát vào tầm nhìn: chỉ cuộn khi bị khuất hoặc nằm 2 hàng cuối */
private suspend fun cuonDen(t: Tab, b: Bai, giua: Boolean, ep: Boolean, muot: Boolean) { val i = t.bai.indexOf(b); if (i < 0) return; val L = t.cuon.layoutInfo; val h = L.visibleItemsInfo.firstOrNull { it.index == i }; val cao = L.viewportEndOffset - L.viewportStartOffset; val hang = h?.size ?: L.visibleItemsInfo.firstOrNull()?.size ?: 150
    if (!ep && h != null && h.offset >= -1 && h.offset + h.size <= cao - 2 * h.size + 1) return; val le = if (giua) -(cao / 2 - hang / 2) else 0; val o = if (giua && i * hang + le < 0) 0 to 0 else i to le
    if (muot && abs(i - t.cuon.firstVisibleItemIndex) < 60) t.cuon.animateScrollToItem(o.first, o.second) else t.cuon.scrollToItem(o.first, o.second) }

@Composable private fun DanhSach(e: Phat, md: Modifier, le: Dp, day: Boolean, mo: (Bang) -> Unit) { val m = LocalMP.current; val t = e.xem
    if (t == null) { Column(md.fillMaxWidth().verticalScroll(rememberScrollState()).padding(le, 18.dp).widthIn(max = 820.dp)) { val L = if (e.phim) listOf("Album ảnh" to ": đánh dấu các video muốn xem trong ứng dụng Ảnh.", "Một thư mục" to ": chỉ lấy video nằm ngay trong thư mục đó.", "Quét toàn bộ" to ": lấy hết video có trong máy.") else listOf("Album ảnh" to ": đánh dấu các video muốn nghe trong ứng dụng Ảnh.", "Một thư mục" to ": lấy nhạc và video nằm ngay trong thư mục đó.", "Quét toàn bộ" to ": lấy hết nhạc và video có trong máy.")
        val st = kieu(m.mo, 16, 500, Archivo, 24); val dm = SpanStyle(color = m.chu, fontWeight = FontWeight.W700); if (e.dangQuet) BasicText("Đang đọc danh sách…", style = st) else { BasicText("Bấm 📁 rồi chọn nơi lấy ${if (e.phim) "video" else "nhạc"}:", style = st); Spacer(Modifier.height(8.dp)); L.forEachIndexed { i, (a, b) -> Row(Modifier.padding(start = 4.dp)) { BasicText("${i + 1}. ", style = st); BasicText(buildAnnotatedString { withStyle(dm) { append(a) }; append(b) }, style = st) } }; Spacer(Modifier.height(8.dp))
            BasicText(if (e.phim) "Mỗi lựa chọn thành một tab. Chạm lại tab đang mở để đổi A-Z / Z-A, nhấn giữ tab để đổi tên. File chỉ có tiếng được bỏ qua." else "Mỗi lựa chọn thành một tab. Video cũng chỉ phát tiếng. Tắt màn hình vẫn nghe, lần sau mở lại vẫn còn nguyên danh sách.", style = st) } }; return }
    LaunchedEffect(e.cuonToi, t) { val b = e.dang; if (b != null && e.pf === t) { delay(40); cuonDen(t, b, false, e.xem === e.YEU && false, true) } }
    var suaLoi by remember(t) { mutableStateOf<Bai?>(null) }
    Column(md.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (t === e.YEU) Column { var suaN by remember { mutableStateOf<Nhan?>(null) }; Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = le, end = le, top = 10.dp, bottom = 8.dp), Arrangement.spacedBy(6.dp)) { e.nhan.forEach { n -> val on = e.loc == n.id
            Row(Modifier.height(34.dp).background(if (on) m.nhanBat else m.tam, CircleShape).border(1.dp, if (on) m.chinh else m.vien, CircleShape).bam(ten = n.ten, giu = { suaN = n }) { if (suaN == null) e.locNhan(n.id) }.padding(horizontal = 12.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Hinh(H.SAO, n.mau, 18); if (suaN === n) SuaTaiCho(n.ten, kieu(m.chu, 14, 700, Archivo), Modifier.width(60.dp), max = 16) { suaN = null; e.tenNhan(n, it) } else Chu(n.ten, m.chu, 14, dam = 700, font = Archivo); Chu("${e.yeuHet.count { n.id in e.nhanCua(it) }}", m.mo, 12, font = Archivo) } } }; Vach() }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.TopCenter) { val cao = maxHeight
            if (t === e.YEU && t.bai.isEmpty()) Chu("Chưa có bài nào trong nhãn này. Chạm ☆ cạnh tên bài để gắn nhãn.", m.mo, 16, Modifier.fillMaxWidth().padding(le + 6.dp, 18.dp), dong = 24, dongMax = 3, font = Archivo)
            else LazyColumn(Modifier.fillMaxSize().widthIn(max = 820.dp), t.cuon, PaddingValues(start = le, end = le, top = 4.dp)) {
                itemsIndexed(t.bai, { _, b -> b.uri.toString() }) { i, b -> HangBai(e, t, b, i, day, suaLoi === b, { suaLoi = if (it) b else null }, mo) }
                item("duoi") { Spacer(Modifier.height(max(0f, cao.value - 56f).dp)) } } } } }

@Composable private fun HangBai(e: Phat, t: Tab, b: Bai, i: Int, day: Boolean, sua: Boolean, datSua: (Boolean) -> Unit, mo: (Bang) -> Unit) { val m = LocalMP.current; val on = e.pf === t && e.dang === b; var de by remember { mutableStateOf(false) }; var xong by remember { mutableIntStateOf(0) }; val lo = e.loi[b.khoa] ?: ""; val nh = e.nhanCua(b)
    Box(Modifier.fillMaxWidth().background(if (on || de) m.tam else Color.Transparent).drawBehind { if (on) drawRect(m.chinh, size = Size(3.dp.toPx(), size.height)) }.dangDe { de = it }.bam(ten = b.tua) { if (on) e.batTat() else e.phat(t, b) }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 51.dp).padding(6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Row(Modifier.weight(1f)) { Chu("${i + 1}", if (on) m.chinh else m.mo, 13, Modifier.width(37.dp).alignByBaseline(), so = true, font = Archivo, dong = 24)
                Column(Modifier.weight(1f).alignByBaseline()) { BasicText(buildAnnotatedString { append(b.tua); if (t.kieu == "all") withStyle(SpanStyle(m.mo, 12.sp / LocalDensity.current.fontScale, FontWeight.W500)) { append("  " + b.dir.substringAfterLast('/')) } }, style = kieu(if (on) m.chinh else m.chu, 16, if (on) 700 else 500, Archivo, 24), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (sua) SuaTaiCho(lo, kieu(m.chu, 10, 500, Archivo, 14), Modifier.fillMaxWidth().height(14.dp), "Gợi nhớ lời…", 200, m.chinh, xong) { e.ghiLoi(b, it); datSua(false); xong = 0 } else if (lo.isNotEmpty()) BoxWithConstraints { val do_ = rememberTextMeasurer(); val st = kieu(m.mo, 10, 500, Archivo, 14); val dai = remember(lo, st) { do_.measure(lo, st, softWrap = false).size.width } > constraints.maxWidth; if (on && dai) ChuChay(lo, m.mo, 10, 500, 35f, e.chay) else BasicText(lo, style = st, maxLines = 1, overflow = TextOverflow.Ellipsis) } } }
            if (day) { var rs by remember { mutableStateOf(Rect.Zero) }; var rx by remember { mutableStateOf(Rect.Zero) }
                Row(Modifier.defaultMinSize(40.dp, 40.dp).onGloballyPositioned { rs = it.boundsInRoot() }.bam(ten = "Gắn nhãn yêu thích") { mo(Bang.Gan(b, rs)) }.padding(horizontal = 2.dp), Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { if (nh.isEmpty()) Hinh(H.SAO_RONG, m.mo, 18) else e.nhan.filter { it.id in nh }.forEach { Hinh(H.SAO, it.mau, 18) } }
                val c = LocalContext.current; Box(Modifier.height(22.dp).border(1.dp, m.vien, RoundedCornerShape(6.dp)).bam(ten = "Mở bằng ứng dụng khác") { e.moNgoai(c, b) }.padding(horizontal = 6.dp), Alignment.Center) { Chu(b.duoi, m.mo, 12, font = Archivo) }
                Box(Modifier.size(40.dp).onGloballyPositioned { rx = it.boundsInRoot() }.bam(ten = "Xoá bài") { mo(Bang.Xoa(b, rx)) }, Alignment.Center) { Hinh(H.RAC, m.mo, 20) }
                Box(Modifier.offset(x = 6.dp).size(40.dp).bam(ten = if (sua) "Lưu lời" else "Ghi gợi nhớ lời") { if (sua) xong++ else datSua(true) }, Alignment.Center) { if (sua) Hinh(H.DAU, m.chinh, 22) else Hinh(H.BUT, if (lo.isNotEmpty()) m.chu else m.mo, 19) } } }
        if (on) { Chu("${gioNhac(e.gio / 1000.0)} / ${gioNhac(e.dai / 1000.0)}", m.mo, 8, Modifier.offset(6.dp, 1.dp), dam = 700, dong = 9, so = true, font = Archivo, tran = TextOverflow.Visible); SongNho(e.chay, Modifier.offset(6.dp, 35.dp)) }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(m.vien)) } }
@Composable private fun SongNho(chay: Boolean, md: Modifier) { val m = LocalMP.current.chinh; if (chay) { val v = rememberInfiniteTransition(label = "s"); val p by v.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "s"); Canvas(md.size(13.dp, 12.dp)) { for (i in 0..2) { val q = (p + i / 3f) % 1f; val h = (.3f + .7f * (.5f - .5f * cos(q * 2 * PI.toFloat()))) * size.height; drawRoundRect(m, Offset(i * 5.dp.toPx(), size.height - h), Size(3.dp.toPx(), h), CornerRadius(1.dp.toPx())) } } } else Canvas(md.size(13.dp, 12.dp)) { drawRoundRect(m, Offset.Zero, Size(4.dp.toPx(), size.height), CornerRadius(1.dp.toPx())); drawRoundRect(m, Offset(8.dp.toPx(), 0f), Size(4.dp.toPx(), size.height), CornerRadius(1.dp.toPx())) } }

/* ----- menu ngay dưới chỗ bấm ----- */
@Composable internal fun MenuDuoi(o: Rect, dong: () -> Unit, nd: @Composable ColumnScope.() -> Unit) { val m = LocalMP.current
    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false).consume(); dong(); do { val v = awaitPointerEvent(); v.changes.forEach { it.consume() } } while (v.changes.any { it.pressed }) } })
    Layout({ Column(Modifier.width(IntrinsicSize.Max).widthIn(min = 190.dp).quang(m.neon.copy(alpha = .4f), 12.dp, 10.dp, nen = m.menu).background(m.menu, RoundedCornerShape(12.dp)).border(1.dp, m.neon, RoundedCornerShape(12.dp)).pointerInput(Unit) { detectTapGestures { } }.padding(5.dp), content = nd) }) { L, c -> val p = L[0].measure(Constraints()); layout(c.maxWidth, c.maxHeight) { val k = 4.dp.roundToPx(); val y = if (o.bottom + k + p.height > c.maxHeight) o.top - k - p.height else o.bottom + k; val x = min(c.maxWidth - p.width - 2f * k, o.right - p.width); p.place(max(2f * k, x).roundToInt(), y.roundToInt()) } } }
@Composable internal fun MucMenu(h: List<Net>?, t: String, mauC: Color = LocalMP.current.chu, mauH: Color = LocalMP.current.chinh, cuoi: String? = null, lam: () -> Unit) = Row(Modifier.fillMaxWidth().height(44.dp).bam(ten = t, lam = lam).padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { if (h != null) Hinh(h, mauH, 20); Chu(t, mauC, 15, Modifier.weight(1f), dam = 700, font = Archivo, tran = TextOverflow.Visible); if (cuoi != null) Chu(cuoi, LocalMP.current.chinh, 15, Modifier.width(16.dp), dam = 900, can = TextAlign.Center) }
@Composable private fun MenuNhan(e: Phat, b: Bai) = e.nhan.forEachIndexed { i, n -> if (i > 0) Vach(); MucMenu(H.SAO, n.ten, mauH = n.mau, cuoi = if (n.id in e.nhanCua(b)) "✓" else "") { e.doiNhan(b, n.id) } }
@Composable private fun MenuXoa(e: Phat, b: Bai, dong: () -> Unit) { val do_ = mau("#FF6B60"); if (e.phim) { var hoi by remember { mutableStateOf(false) }; MucMenu(H.RAC, if (hoi) "Bấm lần nữa để xoá" else if (b.nguon == "album") "Bỏ khỏi danh sách" else "Xoá luôn", if (hoi) do_ else LocalMP.current.chu) { if (b.nguon != "album" && !hoi) hoi = true else { dong(); e.xoa(b) } }; if (b.nguon != "album") { Vach(); MucMenu(H.RACSAU, "Xoá sau (ToDelete)") { dong(); e.xoaSau(b) } } }
    else { MucMenu(H.RAC, if (b.nguon == "album") "Bỏ khỏi danh sách" else "Xoá luôn tệp này", do_) { dong(); e.xoa(b) }; Vach(); MucMenu(null, "Huỷ") { dong() } } }

@Composable private fun ThanhKeo(h: List<Net>, ten: String, v: Float, md: Modifier, doi: (Float) -> Unit) { val m = LocalMP.current; val d by rememberUpdatedState(doi)
    Row(md.fillMaxWidth().height(48.dp).quang(m.vong.copy(alpha = .4f), 24.dp, 8.dp, nen = m.tam).background(m.tam, CircleShape).border(1.5.dp, m.vong, CircleShape).padding(start = 14.dp, end = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Hinh(h, m.vong, 22)
        Canvas(Modifier.weight(1f).height(46.dp).semantics { contentDescription = ten }.pointerInput(Unit) { val r = 10.dp.toPx(); awaitEachGesture { val g = awaitFirstDown(); g.consume(); fun f(x: Float) { d(((x - r) / (size.width - 2 * r)).coerceIn(0f, 1f)) }; f(g.position.x); drag(g.id) { it.consume(); f(it.position.x) } } }) { val r = 10.dp.toPx(); val x = r + v * (size.width - 2 * r); val y = size.height / 2; val t = 2.dp.toPx(); drawRoundRect(Color(0x2effffff), Offset(0f, y - t), Size(size.width, 2 * t), CornerRadius(t)); drawRoundRect(m.vong, Offset(0f, y - t), Size(x, 2 * t), CornerRadius(t)); drawCircle(m.vong, r, Offset(x, y)) } } }
@Composable private fun NutNguonTat(c: Color, ten: String, md: Modifier, lam: () -> Unit) = Box(md.size(48.dp).bam(.92f, ten, lam = lam).quang(c.copy(alpha = .4f), 24.dp, 8.dp, nen = LocalMP.current.tam).background(LocalMP.current.tam, CircleShape).border(1.5.dp, c, CircleShape), Alignment.Center) { Hinh(H.NGUON2, c, 22) }

/* ----- khung video ----- */
@Composable private fun ManhPhim(e: Phat, md: Modifier) { val m = LocalMP.current; val nho = KhungNho.bat; var hien by remember { mutableStateOf(true) }; var keo by remember { mutableStateOf<Float?>(null) }; var lan by remember { mutableIntStateOf(0) }; var tuaT by remember { mutableIntStateOf(0) }; val co = e.dang != null
    LaunchedEffect(hien, lan, e.chay, keo) { if (hien && e.chay && keo == null) { delay(3000); hien = false } }; LaunchedEffect(e.chay) { hien = true }; LaunchedEffect(tuaT) { if (tuaT != 0) { delay(600); tuaT = 0 } }
    Box(md.then(if (nho) Modifier else Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, m.chinh, RoundedCornerShape(12.dp))).background(Color.Black), Alignment.Center) {
        if (Build.FINGERPRINT != "robolectric") AndroidView({ TextureView(it) }, Modifier.aspectRatio(e.tiLe, e.tiLe < 1), update = { v -> e.dang; e.player?.setVideoTextureView(v) }, onRelease = { e.player?.clearVideoTextureView(it) })
        if (nho) return@Box
        if (!co) Column(Modifier.background(Color.Black).fillMaxSize(), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Hinh(H.VIDEO, m.chinh.copy(alpha = .8f), 44); Chu("Bấm 📁 để thêm video", m.mo, 13, font = Archivo) }
        else Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onDoubleTap = { p -> if (p.x < size.width / 2) { e.tua(e.gio - 10000); tuaT = -1 } else { e.tua(e.gio + 10000); tuaT = 1 } }, onTap = { hien = !hien; lan++ }) }) {
            if (e.cho) { val q by rememberInfiniteTransition(label = "q").animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "q"); Canvas(Modifier.align(Alignment.Center).size(34.dp)) { val s = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()); drawCircle(Color(0x33ffffff), style = s); drawArc(m.chinh, q - 135, 90f, false, style = s) } }
            for (k in listOf(-1, 1)) if (tuaT == k) Box(Modifier.align(if (k < 0) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = 40.dp).background(Color(0xaa000000), CircleShape).padding(10.dp, 6.dp)) { Chu(if (k < 0) "−10s" else "+10s", Color.White, 13, dam = 700, font = Archivo) }
            androidx.compose.animation.AnimatedVisibility(hien, Modifier.fillMaxSize(), enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) { Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.55f to Color.Transparent, 1f to Color(0xcc000000)))) {
                Box(Modifier.align(Alignment.Center).size(60.dp).background(Color(0xaa000000), CircleShape).border(1.dp, Color(0x22ffffff), CircleShape).bam(ten = "Phát / Dừng") { e.batTat(); lan++ }, Alignment.Center) { Hinh(if (e.chay) H.DUNG else H.PHAT, Color.White, 30) }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { val dai = e.dai.toFloat(); val v = keo ?: if (dai > 0) (e.gio / dai).coerceIn(0f, 1f) else 0f
                    Chu(gioNhac((keo?.let { it * dai } ?: e.gio.toFloat()) / 1000.0), Color.White, 11, Modifier.widthIn(min = 30.dp), so = true, can = TextAlign.Center, font = Archivo)
                    Canvas(Modifier.weight(1f).height(30.dp).semantics { contentDescription = "Tua" }.pointerInput(Unit) { awaitEachGesture { val g = awaitFirstDown(); g.consume(); fun f(x: Float) { keo = (x / size.width).coerceIn(0f, 1f) }; f(g.position.x); drag(g.id) { it.consume(); f(it.position.x) }; keo?.let { e.tua((it * e.dai).toLong()) }; keo = null; lan++ } }) { val y = size.height / 2; val t = 2.dp.toPx(); val r = 7.dp.toPx(); val x = r + v * (size.width - 2 * r); drawRoundRect(Color(0x55ffffff), Offset(0f, y - t), Size(size.width, 2 * t), CornerRadius(t)); drawRoundRect(m.chinh, Offset(0f, y - t), Size(x, 2 * t), CornerRadius(t)); drawCircle(m.chinh, r, Offset(x, y)) }
                    Chu(gioNhac(dai / 1000.0), Color.White, 11, Modifier.widthIn(min = 30.dp), so = true, can = TextAlign.Center, font = Archivo)
                    Box(Modifier.height(30.dp).widthIn(min = 30.dp).bam(ten = "Tốc độ phát") { e.doiToc(); lan++ }.padding(horizontal = 4.dp), Alignment.Center) { Chu(e.TOC[e.tocDo].let { if (it % 1 == 0f) "${it.toInt()}x" else "${it}x" }, Color.White, 12, dam = 700, font = Archivo) }
                    Box(Modifier.size(30.dp).bam(ten = "Hình trong hình") { if (KhungNho.vao?.invoke() != true) e.baoLa("Không bật được hình trong hình") }, Alignment.Center) { Hinh(H.PIP, Color.White, 20) }
                    val x = LocalXoay.current; Box(Modifier.size(30.dp).bam(ten = "Xoay video ngang") { x() }, Alignment.Center) { Hinh(H.NGANG, Color.White, 20) } } } } } } }
internal val LocalXoay = staticCompositionLocalOf { {} }

/** Xoay ngang: video bên trái, danh sách hẹp bên phải, chạm danh sách thì nổi rộng ra, chạm video thì thu lại */
@Composable private fun Ngang(e: Phat, W: Dp, H0: Dp, nguon: Boolean, datNguon: (Boolean) -> Unit, chon: (String) -> Unit, noi: Boolean, datNoi: (Boolean) -> Unit, mo: (Bang) -> Unit, thoat: () -> Unit, den: () -> Unit, manh: @Composable (Modifier) -> Unit) { val m = LocalMP.current; val tai = WindowInsets.safeDrawing.asPaddingValues(); val hd = androidx.compose.ui.unit.LayoutDirection.Ltr; val sal = tai.calculateLeftPadding(hd); val sar = tai.calculateRightPadding(hd); val sat = tai.calculateTopPadding(); val pad = 8.dp
    val w = minOf(650.dp, (H0 - pad * 2) * 16 / 9, W - sal - sar - 150.dp - pad * 2); val lw = w + pad * 2 + sal; val trai by animateDpAsState(if (noi) W - 380.dp - sar else lw, tween(200), label = "noi")
    CompositionLocalProvider(LocalXoay provides thoat) { Box(Modifier.fillMaxSize()) {
        manh(Modifier.align(Alignment.BottomStart).padding(start = pad + sal, bottom = pad).size(w, w * 9 / 16))
        Column(Modifier.width(lw)) { Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(.6f to m.nen.copy(alpha = .95f), 1f to m.nen.copy(alpha = 0f))).padding(start = 8.dp + sal, end = 12.dp, top = 4.dp + sat, bottom = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Row(Modifier.height(36.dp).background(m.tam, CircleShape).border(1.dp, m.chinh, CircleShape).bam(ten = "Thoát quay ngang", lam = thoat).padding(start = 9.dp, end = 12.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { Hinh(H.DONG, m.chinh, 16); Chu("Thoát", m.chu, 14, dam = 700, font = Archivo) }
            TenApp(e, 18); NutXanh(H.SAU, "Video sau") { e.buoc(1) }; NutNguon(nguon) { datNguon(!nguon) }; ChuDang(e, null, Modifier.weight(1f), den) }
            Column(Modifier.background(m.dau).padding(start = 8.dp + sal, end = 12.dp)) { BangNguon(e, nguon, chon) } }
        if (noi) Box(Modifier.width(trai).fillMaxHeight().pointerInput(Unit) { detectTapGestures { datNoi(false) } })
        Column(Modifier.offset(x = trai).width(W - trai).fillMaxHeight().background(m.nen).drawBehind { drawRect(m.vien, size = Size(1.dp.toPx(), size.height)) }.padding(end = sar)) {
            Box { ThanhTab(e, Modifier.background(m.dau).padding(start = 12.dp, end = 12.dp, top = 12.dp + sat, bottom = 8.dp)); if (!noi) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { datNoi(true) } }) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(m.neon))
            Box(Modifier.weight(1f)) { DanhSach(e, Modifier.fillMaxSize(), 10.dp, noi, mo); if (!noi) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { datNoi(true) } }) } } } } }
