package com.v5boss.hoangboss

import android.content.Context
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** hình của TCX, lấy đúng nét của bản web */
object HT {
    val NGUON = listOf(Net("M12 3v9M6.6 6.6a7.6 7.6 0 1 0 10.8 0", 2.4f))
    val CAM = listOf(Net("M2.5 4.6h2.1l1.1-1.6h4.6l1.1 1.6h2.1a1 1 0 0 1 1 1v6.4a1 1 0 0 1-1 1h-11a1 1 0 0 1-1-1V5.6a1 1 0 0 1 1-1z", 1.5f), Net(tron(8, 8.3, 2.2), 1.5f))
    val SET = listOf(Net("M13 3L4 14h7l-1 7 9-11h-7l1-7z", 0f, true)); val CHAM = listOf(Net(tron(3.5, 8, 1.3)), Net(tron(8, 8, 1.3)), Net(tron(12.5, 8, 1.3)))
    val NHEN = listOf(Net("M13.5 10.5L7.5 4.5L4.5 8.5M19.5 10.5L25.5 4.5L28.5 8.5M13 13L5.5 11.5L1.5 15.5M20 13L27.5 11.5L31.5 15.5M13 16L6.5 18.5L4.5 23.5M20 16L26.5 18.5L28.5 23.5M14 18.5L10.5 23.5L10.5 28.5M19 18.5L22.5 23.5L22.5 28.5", 1.9f), Net("M12.2 18a4.3 6.5 0 1 0 8.6 0a4.3 6.5 0 1 0 -8.6 0z"), Net(tron(16.5, 9.3, 3.4)))
    val X = listOf(Net("M4 4L12 12M12 4L4 12", 1.8f)); val CHEP = listOf(Net(khung(5, 5, 9, 9, 2), 1.6f), Net("M3 11V3.5A1.5 1.5 0 0 1 4.5 2H11", 1.6f)); val GUI = listOf(Net("M22 2L11 13", 2.4f), Net("M22 2L15 22l-4-9-9-4z", 2.4f))
    val TAY = listOf(Net("M9.6 2.6l3.8 3.8-6.6 6.6H4.9L2.6 10.7a.9.9 0 0 1 0-1.2zM6 6.2l3.8 3.8M4.9 13h8.5", 1.3f)); val LUI = listOf(Net("M15 5l-7 7 7 7", 2.4f))
    val GIU = listOf(Net(khung(4, 5, 16, 11, 2), 2f), Net("M2 19h20", 2f)); val NGU = listOf(Net("M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z", 2f)); val WIFI = listOf(Net("M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5h.01M4 3l16 18", 2f)); val TAT = listOf(Net("M12 3v9M6.4 6.4a8 8 0 1 0 11.2 0", 2f))
    val KHOA = listOf(Net("M5.9 10V6.1a4.1 4.1 0 0 1 8.2 0V10", 2.2f, mau = mau("#DDE2E5")), Net(khung(3, 8.6, 14, 10.4, 2), mau = mau("#F5B921")), Net("M4.4 10h11.2", .8f, mau = mau("#FFF6CFCC")), Net(tron(10, 13, 1.7), mau = mau("#3A2300")), Net("M9.3 13.6h1.4l.5 3.2H8.8z", mau = mau("#3A2300")))
    val MESS = listOf(Net("M12 2C6.4 2 2 6.1 2 11.4c0 2.9 1.3 5.4 3.4 7.1V22l3.2-1.8c1 .3 2.2.5 3.4.5 5.6 0 10-4.1 10-9.4S17.6 2 12 2z"), Net("M6 14.3l4.9-5.2 2.5 2.6 4.6-2.6-4.9 5.2-2.5-2.6z", mau = Color.White))
}

/** chữ của TCX (V5chu), cỡ theo điểm trang */
@Composable fun Ct(t: String, m: String, co: Number = 15, md: Modifier = Modifier, dam: Int = 400, can: TextAlign = TextAlign.Start, dongMax: Int = 1, dong: Number? = null, cach: Float = 0f) = Chu(t, mau(m), co.toFloat() * 1.01f, md, dam = dam, font = V5chu, dong = dong, can = can, dongMax = dongMax, so = true, cach = if (cach == 0f) androidx.compose.ui.unit.TextUnit.Unspecified else androidx.compose.ui.unit.TextUnit(cach, androidx.compose.ui.unit.TextUnitType.Sp), tran = if (dongMax > 1) TextOverflow.Clip else TextOverflow.Ellipsis)
fun Modifier.o(x: Float, y: Float, w: Float, h: Float) = offset(x.dp, y.dp).size(w.dp, h.dp)
fun doc2(a: String, b: String) = Brush.verticalGradient(listOf(mau(a), mau(b)))
/** vẽ bằng bút của bảng, đơn vị là điểm trang */
@Composable fun Ve(w: Float, h: Float, m: Modifier = Modifier, f: (android.graphics.Canvas) -> Unit) = Canvas(m.size(w.dp, h.dp)) { drawIntoCanvas { val c = it.nativeCanvas; c.save(); c.scale(density, density); f(c); c.restore() } }
fun Modifier.vien1(m: String, day: Float = 1f, bo: Float = 0f) = drawBehind { val d = day.dp.toPx(); drawRoundRect(mau(m), Offset(-d / 2, -d / 2), Size(size.width + d, size.height + d), CornerRadius(if (bo > 0) (bo + day / 2).dp.toPx() else 0f), Stroke(d)) }
fun Modifier.vienT(m: String, day: Float = 1f, bo: Float = 0f) = drawBehind { val d = day.dp.toPx(); drawRoundRect(mau(m), Offset(d / 2, d / 2), Size(size.width - d, size.height - d), CornerRadius(if (bo > 0) (bo - day / 2).dp.toPx() else 0f), Stroke(d)) }

/** ô gõ chữ: không viền, không đổi chỗ · doi nhận chữ vừa gõ và trả chữ nên hiện */
@Composable fun OGo(v: String, md: Modifier, m: String, co: Number = 14, dam: Int = 400, can: TextAlign = TextAlign.Start, so: Boolean = false, max: Int = 200, goiY: String = "", chonHet: Boolean = false, vaoLuon: Boolean = false, kin: Boolean = false, tro: String = "#1E7A34", nut: ImeAction = ImeAction.Done, focus: (Boolean) -> Unit = {}, xong: () -> Unit = {}, doi: (String) -> Unit) {
    var f by remember { mutableStateOf(TextFieldValue(v, TextRange(v.length))) }; if (f.text != v) f = TextFieldValue(v, TextRange(v.length)); val fr = remember { FocusRequester() }; var dang by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (vaoLuon) { delay(20); runCatching { fr.requestFocus() } } }
    LaunchedEffect(dang) { if (dang && chonHet) { delay(60); f = f.copy(selection = TextRange(0, f.text.length)) } }
    BasicTextField(f, { n -> if (n.text == f.text) f = n else if (n.text.length <= max(max, f.text.length)) { f = n; doi(n.text) } }, md.focusRequester(fr).onFocusChanged { if (it.isFocused != dang) { dang = it.isFocused; focus(it.isFocused) } }, singleLine = true,
        textStyle = kieu(mau(m), co.toFloat() * 1.01f, dam, V5chu, can = can, so = true), cursorBrush = SolidColor(mau(tro)), visualTransformation = if (kin) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (kin) KeyboardType.Password else if (so) KeyboardType.Number else KeyboardType.Text, imeAction = nut), keyboardActions = KeyboardActions(onDone = { xong() }, onNext = { xong() }, onSearch = { xong() }),
        decorationBox = { trong -> Box(contentAlignment = when (can) { TextAlign.Center -> Alignment.Center; TextAlign.End, TextAlign.Right -> Alignment.CenterEnd; else -> Alignment.CenterStart }) { if (v.isEmpty() && goiY.isNotEmpty()) Ct(goiY, "#8A958C", co); trong() } })
}

/** chỗ dùng chung của mọi phần trên trang TCX */
class Trang(val t: Tcx, val ctx: Context) {
    val but = But(ctx); val ve = VeTcx(but, t.so); var k by mutableStateOf(Kho16(480f, Kho16.GOC_K, emptyMap())); var W by mutableFloatStateOf(480f); var H by mutableFloatStateOf(1036f); var ban by mutableFloatStateOf(0f)   // ban = bàn phím cao bao nhiêu
    val ds = LazyListState(); var phu by mutableStateOf(""); var oHop = Rect.Zero; private var vuaTat: Triple<String, Rect, Long>? = null; val z1 = ArrayList<Cho>(); val z2 = ArrayList<Cho>()
    var raFile: ((String, String, ByteArray) -> Unit) = { _, _, _ -> }; var vaoFile: () -> Unit = {}
    val HL: Float get() = H - 36
    fun nay() = android.os.SystemClock.uptimeMillis()
    fun mo(h: Hop) { val v = vuaTat; vuaTat = null; if (v != null && v.first == h.loai && v.second == h.neo && nay() - v.third < 700) return; oHop = Rect.Zero; t.hop = h }
    /** chạm ra ngoài hộp: hộp đóng, cú chạm vẫn ăn vào chỗ đó · bấm lại đúng nút vừa mở thì chỉ đóng */
    fun chamNgoai(x: Float, y: Float) { val h = t.hop ?: return; if (oHop == Rect.Zero || oHop.inflate(2f).contains(Offset(x, y))) return; if (h.loai == "set") t.lap.dongHop(); vuaTat = Triple(h.loai, h.neo, nay()); t.tat() }
    fun hoi(neo: Rect, tieu: String, vararg n: NutHoi, phu: String = "") = mo(Hop("hoi", neo, null, Hoi(tieu, n.toList(), phu)))
    fun suaTai(khoa: String, o: Rect, dau: String, m: String, can: Int = 0, so: Boolean = false, max: Int = 200, loc: (String, String) -> String = { _, n -> n }, xong: (String) -> Unit) { t.tat(); phu = khoa; t.sua = SuaO(o, dau, m, "", 14f, can, false, so, max, loc) { v -> phu = ""; t.sua = null; if (v != dau) xong(v) } }
    fun oHang(id: Int, c: String): Rect { val i = t.hang().indexOfFirst { it.id == id }; val v = ds.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }; val (x, w) = k.oCot(c); val d = matDo; val y = 423f + if (v != null) v.offset / d else 0f; return Rect(x, y, x + w, y + 30) }
    var matDo = 1f; var goc = Offset.Zero                               // góc trang trong cửa sổ, tính theo điểm
}
class NutHoi(val ten: String, val kieu: String = "", val lam: () -> Unit = {})
class Hoi(val tieu: String, val nut: List<NutHoi>, val phu: String = "")
val LTrang = staticCompositionLocalOf<Trang> { error("") }

/** ba dấu chấm cột → tên cột như Excel của web */
val CHU_COT = mapOf("D" to "A", "E" to "B", "F" to "C", "G" to "D", "H" to "E", "I" to "F", "B" to "G", "u" to "H")
val TEN_COT = mapOf("D" to "Tên", "E" to "Tiền", "F" to "Ngày đóng", "G" to "Số ngày", "H" to "Hẹn", "B" to "Ngày vay", "u" to "Mã UUID")
/** vị trí gốc của nút hàng 16, tính theo trang rộng 466 */
val GOC16 = listOf(Nut16("fx", 376f, 386f, 36f, 34f, 15f, "#16321D"), Nut16("cam", 416f, 386f, 44f, 34f, 15f, "#16321D"), Nut16("del", 188f, 386f, 38f, 34f, 15f, "#C4161C"), Nut16("n", 334f, 386f, 38f, 34f, 15f, "#1E7A34"), Nut16("sD", 4f, 386f, 92f, 34f, 15f, "#16321D"), Nut16("tc", 102f, 386f, 82f, 34f, 15f, "#0B33C9"), Nut16("sG", 230f, 386f, 34f, 34f, 15f, "#1E7A34"), Nut16("sH", 268f, 386f, 48f, 34f, 15f, "#0B33C9"))

@Composable
fun ManTcx(t: Tcx = Tcx.lay(LocalContext.current), nha: () -> Unit) {
    val ctx = LocalContext.current; val p = remember(t) { Trang(t, ctx) }; val lo = LocalLifecycleOwner.current; val fm = LocalFocusManager.current
    LaunchedEffect(t) { t.mo() }
    DisposableEffect(lo) { val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_START) t.nhip() else if (e == Lifecycle.Event.ON_STOP) t.nghi() }; lo.lifecycle.addObserver(o); onDispose { lo.lifecycle.removeObserver(o); t.nghi(); t.lap.dongHop() } }
    NapFile(p)
    BackHandler { when { t.sua != null -> fm.clearFocus(); t.hop != null -> { if (t.hop?.loai == "set") t.lap.dongHop(); t.tat() }; t.suaMau.isNotEmpty() -> t.suaMau = ""; t.moTim -> { t.moTim = false; t.timTen("") }; t.nho != 0 -> t.nho = 0; t.nhen -> t.nhen = false; else -> t.veNha(nha) } }
    val vaoBang = t.man == "xong"
    Box(Modifier.fillMaxSize().background(mau(if (vaoBang) "#A5DBAE" else "#F2F8F3"))) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)).clipToBounds()) {
            val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val d0 = LocalDensity.current; val ime = WindowInsets.ime.getBottom(d0); val nav = WindowInsets.navigationBars.getBottom(d0)
            val lan = t.lan; val an = t.an; p.k = remember(lan, w, h, an) { Kho16.tinh(p.but, t, w, h) }; p.W = p.k.W; p.H = h * p.W / w; p.matDo = w / p.W; p.ban = max(0, ime - nav) / p.matDo
            CompositionLocalProvider(LocalDensity provides Density(p.matDo, 1f), LTrang provides p) {
                if (vaoBang) TrangBang(p, nha) else DangNhap(t, p.W, p.H, nha)
                CheMan(p)
            }
        }
    }
}

@Composable private fun TrangBang(p: Trang, nha: () -> Unit) { val t = p.t; val fm = LocalFocusManager.current; val W = p.W; val H = p.H
    LaunchedEffect(t.cuon) { val (id, kieu) = t.cuon ?: return@LaunchedEffect; t.cuon = null; val i = if (id < 0) 0 else t.hang().indexOfFirst { it.id == id }; if (i < 0) return@LaunchedEffect
        if (kieu == 0) p.ds.scrollToItem(i) else { val L = p.ds.layoutInfo; val v = L.visibleItemsInfo.firstOrNull { it.index == i }; val cao = L.viewportEndOffset; if (v == null || v.offset < 0 || v.offset + v.size > cao) p.ds.scrollToItem(i, -(cao - (30 * p.matDo).toInt()).coerceAtLeast(0)) } }
    LaunchedEffect(t.toiHen) { val m = t.toiHen; if (m.isNotEmpty()) { t.toiHen = ""; t.so.H.firstOrNull { t.so.khoaMai(it) == m }?.let { t.tat(); t.toiHang(it.id); t.moKh = setOf(it.id); val n = t.so.nhomCua(it); if (n.isNotEmpty()) { t.moNhom = setOf("g7", "g14", "nay", n); t.nhen = true } } } }
    Box(Modifier.fillMaxSize().onGloballyPositioned { val b = it.localToWindow(Offset.Zero); p.goc = Offset(b.x / p.matDo, b.y / p.matDo) }.background(mau("#D8F0DB")).pointerInput(p) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); val c = e.changes.firstOrNull() ?: continue; if (c.pressed && !c.previousPressed) { val x = c.position.x / p.matDo; val y = c.position.y / p.matDo; val s = t.sua; if (s != null && !s.o.contains(Offset(x, y))) fm.clearFocus(); p.chamNgoai(x, y); if (t.bao.isNotEmpty()) t.bao = "" } } } }) {
        BangKhach(p); HaiKhu(p); Hang16(p); DuoiCung(p); ThanhTren(p, nha); OSua(p); BangNhen(p); BangNho(p); ThaTo(p); HopNoi(p)
        if (t.bao.isNotEmpty()) Box(Modifier.offset(0.dp, 50.dp).fillMaxWidth(), Alignment.TopCenter) { Ct(t.bao, "#FFFFFF", 14, Modifier.widthIn(max = (W - 32).dp).background(mau("#B3261E")).padding(12.dp, 8.dp), dongMax = 3, dong = 19) }
    }
}

// ── thanh trên
@Composable fun NutK(x: Float, w: Float, a: String, b: String, ring: String, ten: String, giu: (() -> Unit)? = null, lam: () -> Unit, nd: @Composable BoxScope.() -> Unit) = Box(Modifier.o(x, 3.5f, w, 38f).bam(.97f, ten, giu = giu, lam = lam).vien1(ring).background(doc2(a, b)).drawBehind { drawRect(Color.White.copy(alpha = .28f), size = Size(size.width, 1.dp.toPx())) }, Alignment.Center, content = nd)
@Composable private fun ThanhTren(p: Trang, nha: () -> Unit) { val t = p.t; val W = p.W; val lan = t.lan; val tho = remember(lan) { t.so.nhenTho() }
    fun neo(x: Float, w: Float) = Rect(x, 3.5f, x + w, 41.5f)
    Box(Modifier.o(0f, 0f, W, 46f).background(doc2("#A5DBAE", "#8FCF9A")).drawBehind { drawRect(mau("#5FB06E"), Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }) {
        NutK(3f, 40f, "#EE5A4E", "#C62A20", "#9E1F17", "Về trang chủ", lam = { t.veNha(nha) }) { Hinh(HT.NGUON, Color.White, 19) }
        NutK(46f, 43f, "#5D6660", "#2C332F", "#00000026", "Chụp khu 1", lam = { t.chon()?.let { p.hoiChup(it, neo(46f, 43f)) } }) { Row(verticalAlignment = Alignment.CenterVertically) { Hinh(HT.CAM, Color.White, 19, khung = 16f); Ct("1", "#FFFFFF", 15, Modifier.padding(start = 3.dp)) } }
        NutK(92f, 40f, "#5D6660", "#2C332F", "#00000026", "Che màn hình", { p.mo(Hop("khoaP", neo(92f, 40f))) }, { t.tat(); t.che = true; t.luuCai() }) { Hinh(HT.KHOA, Color.White, 20, khung = 20f) }
        val wd = 112f; val xd = (132 + W - 130 - wd) / 2
        NutK(xd, wd, "#3FA455", "#1E7A34", "#14602A", "Đóng 1 tuần", lam = { val r = t.chon(); val x = r?.let { t.dong1(it) }; if (x == null) p.mo(Hop("tb", neo(xd, wd), a = "Hàng này không đóng tuần được")) else if (x.first.isNotEmpty()) p.mo(Hop("dong1", neo(xd, wd), r, "✓ ${r.D}: ${x.first} đến ${x.second}")) }) { Ct("Đóng 1 tuần", "#FFFFFF", 15, dam = 600) }
        NutK(W - 130, 40f, "#3FA455", "#1E7A34", "#14602A", "Điều khiển Lap", lam = { p.mo(Hop("set", neo(W - 130, 40f))); if (t.hop?.loai == "set") t.lap.moHop() }) { Hinh(HT.SET, mau("#FFD45C"), 19) }
        NutK(W - 87, 40f, "#FFFFFF", "#ECEFED", "#00000024", "Menu", lam = { p.mo(Hop("menu", neo(W - 87, 40f))) }) { Hinh(HT.CHAM, mau("#1C6E2D"), 19, khung = 16f); if (t.tt == "dung" || t.tt == "loi") Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(7.dp).background(mau(if (t.tt == "dung") "#C4161C" else "#E59A00"), CircleShape)) }
        val nx = W - 44; val sang = if (tho) rememberInfiniteTransition(label = "n").animateFloat(.55f, 1f, infiniteRepeatable(tween(1300, easing = EaseInOut), RepeatMode.Reverse), label = "n") else null
        NutK(nx, 40f, if (tho) "#3A1416" else "#FFFFFF", if (tho) "#170607" else "#ECEFED", if (tho) "#5A1A1D" else "#00000024", "Bảng nhện", lam = { t.tat(); t.nho = 0; t.nhen = !t.nhen; if (t.nhen) t.moNhom = null }) {
            if (sang != null) Box(Modifier.size(36.dp).graphicsLayer { alpha = (sang.value - .5f) * 2 }.background(Brush.radialGradient(listOf(mau("#FF1F2C8C"), mau("#FF1F2C00"))))); Hinh(HT.NHEN, mau(if (tho) "#FFB3B6" else "#1F2328"), 21, if (sang != null) Modifier.graphicsLayer { alpha = sang.value } else Modifier, khung = 33f) }
    }
}

// ── khu 1, khu 2
@Composable private fun HaiKhu(p: Trang) { val t = p.t; val so = t.so; val k = p.k; val lan = t.lan; val r = t.chon(); val phu = p.phu; val x2 = k.x0 + k.rong1
    val n2 = remember(lan, t.anTran) { if (r == null || t.anTran) 6 else max(6, so.dayKhu2(r).size) }; val h2 = 66f + 44 * n2; val hien = min(h2, p.H - 53 - 6)
    Ve(k.rong1, 330f, Modifier.offset(k.x0.dp, 53.dp).cham(p, p.z1)) { c -> lan; p.z1.clear(); p.ve.khu1(c, 0f, 0f, r, k.k, p.z1, phu = phu) }
    Ve(k.rong2, hien, Modifier.offset(x2.dp, 53.dp).graphicsLayer { if (h2 > 330) shadowElevation = 0f }.clipToBounds().cham(p, p.z2)) { c -> lan; p.z2.clear(); p.ve.khu2(c, 0f, 0f, r, k.k, p.z2, anTran = t.anTran, phu = phu) }
    Ve(k.rong1 + k.rong2, 330f, Modifier.offset(k.x0.dp, 53.dp)) { c -> p.but.vien(c, 0f, 0f, k.rong1 + k.rong2, 330f, "#3F9A50"); p.but.duong(c, k.rong1, 0f, k.rong1, 330f, "#3F9A50", 1f, false) }
}
private fun Modifier.cham(p: Trang, l: List<Cho>) = pointerInput(p, l) { detectTapGestures { q -> val o = Offset(q.x / p.matDo, q.y / p.matDo); val dx = if (l === p.z2) p.k.x0 + p.k.rong1 else p.k.x0; l.firstOrNull { it.o.contains(o) }?.let { p.bamKhu(it, it.o.translate(dx, 53f)) } } }

fun Trang.hoiChup(r: Khach, neo: Rect) = hoi(neo, "Chụp ${r.D.ifEmpty { "khách này" }}", NutHoi("Chụp vừa đủ", "c") { chup(neo, r, ve.anh1(r, k.k, true)) }, NutHoi("Chụp hết") { chup(neo, r, ve.anh1(r, k.k, false)) })
fun Trang.chup(neo: Rect, r: Khach, b: android.graphics.Bitmap) { t.nenLam { val u = runCatching { kotlinx.coroutines.withContext(t.nen) { GuiKhach.tepAnh(ctx, b) } }.getOrNull(); if (u == null) t.canBao("Không chụp được") else { t.tat(); mo(Hop("anh", neo, r, u)) } } }
fun Trang.bamKhu(q: Cho, o: Rect) { val r = t.chon() ?: return; val so = t.so; val tuan = if (q.i >= 0 && q.z in "gskvde") so.hangTuan(r).getOrNull(q.i) else null; val ngay = tuan?.ngayDu
    fun lich(dau: String, xoa: Boolean, f: (String) -> Unit) = mo(Hop("lich", o, r, Lich2(so.doc(dau), xoa)) { f(it as String) })
    when (q.z) {
        "ten1" -> hoiChup(r, o); "ten2" -> { t.tat(); chup(o, r, ve.anh2(r, k.k)) }; "het" -> t.hetDay()
        "K" -> suaTai("K", o, r.K, "#FFE680", -1, max = 23) { v -> t.doi { r.K = v.trim() } }; "L" -> suaTai("L", o, r.L, "#FFFFFF", -1, max = 40) { v -> t.doi { r.L = v.trim() } }
        "I" -> suaTai("I", o, r.I, "#FFFFFF", 1, true, 10, { _, n -> n.filter { it.isDigit() } }) { v -> if (v.isNotEmpty() && v.length != 10) t.canBao("SĐT phải đủ 10 số") else t.doi { r.I = v; so.xepLai() } }
        "vay" -> lich(r.B, false) { v -> t.doi { so.doiVay(r, v) } }; "tien" -> mo(Hop("tien", o, r, r.E to r.J) { x -> val (e, j) = x as Pair<*, *>; t.doi { r.E = e as Long; r.J = j as Long; so.laiTay.clear() } })
        "hen" -> lich(r.H, r.H.isNotEmpty()) { v -> t.doi { r.H = v } }; "i" -> mo(Hop("infor", o, r))
        "t" -> t.toiHang(q.i); "l" -> { val x = so.R(q.i) ?: return; suaTai("l${q.i}", o, tien(so.lai(x)), "#C4161C", 0, true, 11, ::locTien) { v -> so.laiTay[x.id] = soNguyen(v); t.ve() } }
        "g" -> suaTai("g${q.i}", o, ngay?.let { Lich.ng(it) } ?: "", "#1F2923", 0, true, 5, ::locNgay) { v -> if (v.isBlank()) t.doi { so.ghiGop(r, q.i) { it.ngay = "" } } else { val d = Lich.go(v, ngay, so.NAY); if (d == null) t.canBao("Ngày không đúng, gõ dạng 25/12") else t.doi { so.ghiGop(r, q.i) { it.ngay = Lich.s(d) } } } }
        "s" -> { val c = r.gop.getOrNull(q.i)?.tien ?: 0; suaTai("s${q.i}", o, if (c != 0L) tien(c) else "", "#1F2923", 0, true, 11, ::locTien) { v -> var n = soNguyen(v); if (n in 1 until 100000) n *= 1000; t.doi { so.luuGop(r, q.i, n) } } }
        "k" -> { t.tat(); if (so.bamKy(r, q.i) { t.nhoLai() }) { t.ve(); t.luu() } }
        "v" -> if (ngay != null) hoi(o, "Đổi ngày vay: ${Lich.ng(r.B)} → ${Lich.ng(ngay)}", NutHoi("Đổi", "c") { t.doi { so.doiVay(r, Lich.s(ngay)) } }, NutHoi("Huỷ"), phu = r.D)
        "d" -> if (ngay != null) hoi(o, "Đóng lãi tới ${Lich.ng(ngay)}?", NutHoi("Đóng lãi", "c") { t.doi { r.F = Lich.s(ngay); r.H = "" } }, NutHoi("Huỷ"), phu = r.D)
        "e" -> if (ngay != null) { if (ngay > so.NAY) { t.tat(); t.doi { r.H = Lich.s(ngay) } } else if (ngay > (so.doc(r.F) ?: ngay) && r.J > 0) suaTai("e${q.i}", o, "", "#C4161C", 0, true, 11) { v -> t.doi { so.traLai(r, goTra(v)); so.laiTay.clear() } } }
    } }
fun locTien(c: String, m: String): String { val n = m.filter { it.isDigit() }.take(9).toLongOrNull() ?: 0; return if (n == 0L) "" else tien(n) }
fun locNgay(c: String, m: String): String { val s = m.filter { it.isDigit() || it == '/' }; return if (m.length > c.length && Regex("""^\d{2}$""").matches(s)) "$s/" else s }

/** sửa tại chỗ: chữ nằm đúng chỗ chữ cũ, không viền, không nền */
@Composable private fun OSua(p: Trang) { val s = p.t.sua ?: return; key(s) { val fm = LocalFocusManager.current; var v by remember { mutableStateOf(s.dau) }; var roi by remember { mutableStateOf(false) }; var het by remember { mutableStateOf(false) }; fun xong() { if (!het) { het = true; s.xong(v) } }
    DisposableEffect(Unit) { onDispose { xong() } }
    Box(Modifier.o(s.o.left, s.o.top, s.o.width, s.o.height).padding(horizontal = if (s.can == 0) 0.dp else 2.dp).padding(bottom = 1.dp), Alignment.Center) { OGo(v, Modifier.fillMaxWidth(), s.mau, s.co, can = when (s.can) { -1 -> TextAlign.Start; 1 -> TextAlign.End; else -> TextAlign.Center }, so = s.so, max = s.max, chonHet = s.can == 0, vaoLuon = true, tro = s.mau, focus = { if (it) roi = true else if (roi) xong() }, xong = { fm.clearFocus() }) { v = s.loc(v, it) } } } }

// ── hàng nút 16
fun Trang.nut16(id: String): Nut16 = t.nut16[id] ?: GOC16.first { it.ten == id }
fun Trang.oNut(id: String): Rect { val n = nut16(id); val f = k.f; return Rect(n.x * f, n.y, n.x * f + n.w * f, n.y + n.h) }
@Composable private fun Hang16(p: Trang) { val t = p.t; val so = t.so; val lan = t.lan; val nd = so.NAY
    GOC16.forEach { g -> val n = p.nut16(g.ten); val o = p.oNut(g.ten); val dang = t.hop?.loai == "nut16" && t.hop?.a == g.ten
        Box(Modifier.o(o.left, o.top, o.width, o.height).then(if (g.ten == "tc") Modifier else Modifier.bam(.97f, g.ten) { p.bam16(g.ten) }).background(Color.White, RoundedCornerShape(5.5.dp)).vien1(n.m + "66", bo = 5.5f).then(if (dang) Modifier.vien1("#2F8F42", 2f, 5.5f) else Modifier), Alignment.Center) {
            val c = n.c * k16(p)
            when (g.ten) { "sD" -> Ct("${Lich.thu(nd)}/${p2(nd.dayOfMonth)}/${p2(nd.monthValue)}/${p2(nd.year % 100)}", n.m, c); "tc" -> { val vg = t.vung; Ct(remember(lan, vg) { t.chuTong() }, n.m, c, Modifier.padding(horizontal = 1.dp)) }; "del" -> Ct("DEL", n.m, c); "sG" -> Ct("$7", n.m, c); "sH" -> Ct("Hẹn", n.m, c); "n" -> Ct("N+", n.m, c); "fx" -> Ct("FX", n.m, c)
                else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { Hinh(HT.CAM, mau(n.m), 15, khung = 16f); Ct("3", n.m, c) } } } } }
private fun k16(p: Trang) = 1f
private fun Trang.bam16(id: String) { val r = t.chon(); val o = oNut(id); when (id) { "sD" -> { t.tat(); t.xep("D") }; "sG" -> { t.tat(); t.xep("G") }; "sH" -> { t.tat(); t.xep("H") }; "n" -> { t.tat(); t.themDay() }; "fx" -> if (r != null) mo(Hop("fx", o, r))
    "del" -> if (r != null) hoi(o, "Xoá: ${r.D.ifEmpty { "Tên khách" }}?", NutHoi("Tạm Thời", "td") { t.xoaHang(r, true) }, NutHoi("Xoá luôn", "dd") { t.xoaHang(r, false); mo(Hop("daxoa", o, r)) }, NutHoi("Huỷ"))
    "cam" -> if (r != null) { t.tat(); if (t.coVung()) chupVung(o) else { t.gomSdt(r); chup(o, r, ve.anh3(r, k.c, Lich.ng(t.so.NAY))) } } } }
fun Trang.chupVung(o: Rect) { val v = t.vung ?: return t.canBao("Giữ một ô rồi kéo để chọn vùng cần chụp"); val l = t.hang().subList(min(v[0], v[2]), max(v[0], v[2]) + 1); val c = LinkedHashMap<String, Float>(); t.cot().subList(min(v[1], v[3]), max(v[1], v[3]) + 1).forEach { c[it] = k.c[it]!! }; chup(o, l[0], ve.anhVung(l.toList(), c)) }

// ── bảng khách
@Composable private fun BangKhach(p: Trang) { val t = p.t; val lan = t.lan; val ds = remember(lan) { t.hang() }; val k = p.k; val W = k.W - 12; val chon = t.so.chon; val v = t.vung; val view = LocalView.current; val gs = t.so.gomS
    Box(Modifier.o(k.x0, 423f, W, p.HL - 423).background(Color.White).chamBang(p, view)) {
        LazyColumn(Modifier.fillMaxSize(), p.ds) { itemsIndexed(ds, key = { _, r -> r.id }) { i, r ->
            val vg = if (v != null && i in min(v[0], v[2])..max(v[0], v[2])) intArrayOf(min(v[1], v[3]), max(v[1], v[3]), if (i == min(v[0], v[2])) 1 else 0, if (i == max(v[0], v[2])) 1 else 0) else null
            Ve(W, 30f, Modifier.semantics { contentDescription = "hàng ${r.D}" }) { c -> lan; p.ve.hang(c, r, k.c, if (r.id == chon && v == null) t.o else null, t.vien, gs != null && gs.size > 1 && r.id in gs, vung = vg) } } }
    }
    Ve(k.W, p.H - 383, Modifier.offset(0.dp, 383.dp)) { c -> p.but.vien(c, k.x0 - .5f, .5f, W + 1, p.H - 383 - 6, "#3F9A50") }
}
/** chạm một cái = chọn ô, hai cái = mở việc của ô, giữ = chỉnh hàng, giữ rồi kéo = chọn vùng */
private fun Modifier.chamBang(p: Trang, view: android.view.View) = pointerInput(p) {
    var truoc = 0L; var oTruoc = -1 to -1; val t = p.t
    fun o(q: Offset): Pair<Int, Int> { val i = p.ds.layoutInfo.visibleItemsInfo.lastOrNull { it.offset <= q.y }; val r = i?.index ?: -1; return (if (i != null && q.y < i.offset + i.size) r else -1) to p.k.cotTai(q.x / p.matDo + p.k.x0) }
    awaitEachGesture {
        val dangCuon = p.ds.isScrollInProgress; val d = awaitFirstDown(false, PointerEventPass.Initial); val a = o(d.position); var di = false; var tha = false
        val giu = try { withTimeout(viewConfiguration.longPressTimeoutMillis) { while (true) { val e = awaitPointerEvent(PointerEventPass.Final); val c = e.changes.firstOrNull { it.id == d.id }; if (c == null || !c.pressed) { tha = true; break }; if ((c.position - d.position).getDistance() > viewConfiguration.touchSlop || e.changes.count { it.pressed } > 1) { di = true; break } } }; false } catch (e: PointerEventTimeoutCancellationException) { true }
        if (di || a.first < 0) return@awaitEachGesture
        if (tha) { if (dangCuon) return@awaitEachGesture; val h = d.uptimeMillis - truoc < 420 && oTruoc == a; truoc = if (h) 0 else d.uptimeMillis; oTruoc = a; p.chamO(a.first, a.second, h); return@awaitEachGesture }
        if (giu) { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); val l = t.hang(); val r = l.getOrNull(a.first) ?: return@awaitEachGesture; val c = t.cot().getOrNull(a.second) ?: return@awaitEachGesture; t.tat(); t.nho = 0; t.chonO(r, c); t.dangKeo = true; var b = a
            try { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); val q = e.changes.firstOrNull { it.id == d.id } ?: break; e.changes.forEach { it.consume() }; if (!q.pressed) break
                val n = o(q.position.copy(y = q.position.y.coerceIn(0f, size.height - 1f))); if (n.first >= 0 && n != b) { b = n; t.vung = intArrayOf(a.first, a.second, b.first, b.second) }; val le = 24 * p.matDo; val cu = if (q.position.y < le) -10 * p.matDo else if (q.position.y > size.height - le) 10 * p.matDo else 0f; if (cu != 0f) p.ds.dispatchRawDelta(cu) } } finally { t.dangKeo = false }
            if (b == a) t.vung = null; p.mo(Hop("chinhCo", p.oHang(l[b.first].id, t.cot()[b.second]), r, b)) }
    }
}
private fun Trang.chamO(i: Int, j: Int, hai: Boolean) { val r = t.hang().getOrNull(i) ?: return; val c = t.cot().getOrNull(j) ?: return; val o = oHang(r.id, c); val so = t.so
    if (!hai) { val moNho = c == "G" && so.kn(r) < 4 && so.G(r) != null && t.nho != r.id; t.chonO(r, c); t.nho = if (moNho) r.id else 0; if (c == "u") t.xepTen(r); return }
    t.nho = 0; when (c) { "D" -> mo(Hop("infor", o, r)); "E" -> mo(Hop("tien", o, r, r.E to r.J) { x -> val (e, l) = x as Pair<*, *>; t.doi { r.E = e as Long; r.J = l as Long; so.laiTay.clear() } })
        "B" -> mo(Hop("lich", o, r, Lich2(so.doc(r.B), false)) { v -> t.doi { so.doiVay(r, v as String) } }); "F" -> mo(Hop("lich", o, r, Lich2(so.doc(r.F), false)) { v -> t.doi { r.F = v as String; so.laiTay.clear() } }); "H" -> mo(Hop("lich", o, r, Lich2(so.doc(r.H), r.H.isNotEmpty())) { v -> t.doi { r.H = v as String } })
        "G" -> if (so.kn(r) <= 2) hoi(o, "Đóng 1 tuần cho ${r.D}?", NutHoi("Đóng", "c") { t.dong1(r) }, NutHoi("Huỷ")) } }

// ── hàng dưới cùng
@Composable private fun DuoiCung(p: Trang) { val t = p.t; val so = t.so; val lan = t.lan; val y = p.H - 36; val fm = LocalFocusManager.current; val len = if (t.moTim) max(0f, p.ban - 6) else 0f
    Row(Modifier.o(6f, y - len, p.W - 12, 30f).background(mau("#E3F4E5")).drawBehind { drawRect(mau("#A6D5AE"), size = Size(size.width, 1.dp.toPx())) }.padding(start = 9.dp, end = 5.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        val v = t.vung
        if (v != null) { val q = remember(lan, v) { t.tinhVung() }; Ct("Đếm ${q.d}", "#2C4A34", 14, dam = 500); if (q.m > 0) { Ct("Tổng ${tien(q.S)}", "#2C4A34", 14, Modifier.padding(start = 6.dp)); Ct("TB ${tien(q.S / q.m)}", "#2C4A34", 14, Modifier.padding(start = 6.dp)) } }
        else { val dem = remember(lan) { so.H.groupingBy { so.loai(it) }.eachCount() }; LOAI.filter { it.ma !in listOf("K5", "K6") || so.loc == it.ma }.forEach { l -> val on = so.loc == l.ma; Box(Modifier.height(18.dp).then(if (on) Modifier.vien1("#1F2421", 3.5f).vien1("#FFFFFF", 1.5f) else Modifier).background(mau(l.nen)).then(if (on) Modifier else Modifier.vienT("#9CCFA5")).bam(1f, "Lọc ${l.ma}") { t.locLoai(l.ma) }.padding(horizontal = 6.dp), Alignment.Center) { Ct("${l.ma} ${dem[l.ma] ?: 0}", l.chu, 14) } } }
        if (!t.moTim) Ct("${so.H.size} hàng", "#2C4A34", 14, Modifier.padding(start = 2.dp)); Spacer(Modifier.weight(1f))
        if (t.moTim) Box(Modifier.size(148.dp, 22.dp).background(Color.White).vienT("#40944D").padding(horizontal = 6.dp), Alignment.CenterStart) { OGo(so.tim, Modifier.fillMaxWidth(), "#1F2923", 13, goiY = "Tìm tên, SĐT", vaoLuon = true, nut = ImeAction.Search, xong = { fm.clearFocus() }, focus = { if (!it && so.tim.isEmpty()) t.moTim = false }) { t.timTen(it); t.cuon = -1 to 0 } }
        else Box(Modifier.height(28.dp).widthIn(min = 40.dp).bam(1f, "Tìm") { t.moTim = true }.padding(horizontal = 5.dp), Alignment.CenterEnd) { val i = remember(lan, so.chon) { t.hang().indexOfFirst { it.id == so.chon } }; Ct(if (i < 0) "Tìm" else "${CHU_COT[t.o]}${i + 17}", "#2C4A34", 14) } }
}

// ── đăng nhập
@Composable private fun DangNhap(t: Tcx, W: Float, H: Float, nha: () -> Unit) { var so by remember { mutableStateOf("") }; var phim by remember { mutableStateOf(false) }; var kieuChu by remember { mutableStateOf(false) }
    if (t.man == "cho") return; fun go(c: String) { if (!t.dnCho) { t.dnLoi = ""; if (so.length < 40) so += c } }; fun vao() { t.vao(so) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.TopCenter).offset(y = (if (phim) max(40f, H * .1f) else H * .264f).dp).width(320.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_tcx), null, Modifier.size(76.dp).clip(RoundedCornerShape(17.dp))); Ct("Tài Chính Xanh", "#1B6B34", 20, Modifier.padding(top = 15.dp), 600); Ct("0961.390.340", "#5F8A6C", 14, Modifier.padding(top = 6.dp), cach = 1f)
            Box(Modifier.padding(top = 24.dp).fillMaxWidth().height(46.dp).background(Color.White, RoundedCornerShape(12.dp)).vienT("#CDE7D3", bo = 12f).then(if (kieuChu) Modifier else Modifier.bam(1f, "Mật khẩu", giu = { kieuChu = true; phim = false }) { phim = true }).padding(horizontal = 14.dp), Alignment.Center) {
                if (kieuChu) OGo(so, Modifier.fillMaxWidth(), "#1F2923", 18, can = TextAlign.Center, kin = true, vaoLuon = true, xong = { vao() }) { t.dnLoi = ""; so = it } else if (so.isEmpty()) Ct("Mật khẩu", "#8A958C", 16) else Ct("•".repeat(so.length), "#1F2923", 22, cach = 2f) }
            Box(Modifier.height(34.dp).padding(top = 8.dp), Alignment.Center) { Ct(if (t.dnCho) "Đang mở sổ…" else t.dnLoi, if (t.dnCho) "#1B6B34" else "#C4161C", 14) }
            if (phim) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { listOf("123", "456", "789", "⌫0✓").forEach { h -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { h.forEach { c -> val ok = c == '✓'
                Box(Modifier.weight(1f).height(52.dp).bam(.96f, if (c == '⌫') "Xoá số" else if (ok) "Vào" else "$c") { when (c) { '⌫' -> so = so.dropLast(1); '✓' -> vao(); else -> go("$c") } }.background(if (ok) mau("#2F8F42") else Color.White, RoundedCornerShape(12.dp)).vienT(if (ok) "#2F8F42" else "#CDE7D3", bo = 12f), Alignment.Center) { if (c == '⌫') Hinh(HT.LUI, mau("#1B6B34"), 22) else Ct("$c", if (ok) "#FFFFFF" else "#1B6B34", 22, dam = 600) } } } }
                Ct("Gõ chữ", "#5F8A6C", 14, Modifier.align(Alignment.CenterHorizontally).bam { kieuChu = true; phim = false }.padding(12.dp, 6.dp)) }
        }
        Box(Modifier.align(Alignment.BottomStart).padding(16.dp).size(52.dp).bam(.94f, "Về trang chủ", lam = nha).background(mau("#2E9E4F"), CircleShape), Alignment.Center) { Hinh(HT.LUI, Color.White, 24) }
    }
}
