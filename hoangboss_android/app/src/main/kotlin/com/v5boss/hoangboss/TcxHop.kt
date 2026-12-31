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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.YearMonth

class Lich2(val dau: LocalDate?, val xoa: Boolean)

/** khung của mọi hộp: ngay dưới chỗ bấm 5 điểm, hết chỗ thì lên trên, luôn nằm gọn trong trang và trên bàn phím */
@Composable fun HopNoi(p: Trang) { val h = p.t.hop ?: return; key(h) { val hep = if (h.loai == "infor") 0f else 8f
    Layout({ Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { NoiDung(p, h) } }, Modifier.fillMaxSize()) { ms, cs -> val d = p.matDo; val le = (8 * d).toInt(); val cao = cs.maxHeight - (p.ban * d).toInt()
        val m = ms[0].measure(androidx.compose.ui.unit.Constraints(0, cs.maxWidth - 2 * le, 0, max(cao - 2 * le, 100)))
        val x = (h.neo.left * d).toInt().coerceIn(le, max(le, cs.maxWidth - m.width - le)); val duoi = ((h.neo.bottom + 5) * d).toInt(); val tren = ((h.neo.top - 5) * d).toInt() - m.height
        val y = if (duoi + m.height <= cao - le) duoi else if (tren >= le) tren else max(le, cao - le - m.height)
        p.oHop = Rect(x / d, y / d, (x + m.width) / d, (y + m.height) / d); layout(cs.maxWidth, cs.maxHeight) { m.place(x, y) } } } }

private fun Modifier.nenHop(le: Float = 10f, bo: Float = 0f, vien: String = "#B9CABC") = quang(mau("#1D3A2438"), bo.dp, 26.dp, 10.dp, Color.White).background(Color.White, RoundedCornerShape(bo.dp)).vien1(vien, bo = bo).padding(le.dp)
@Composable fun NutH(ten: String, kieu: String = "", md: Modifier = Modifier, cao: Float = 38f, co: Number = 15, bat: Boolean = true, lam: () -> Unit) = Box(md.height(cao.dp).graphicsLayer { alpha = if (bat) 1f else .45f }.bam(.97f, ten, bat, lam = lam).background(mau(when (kieu) { "c" -> "#40944D"; "dd" -> "#C2362F"; "on" -> "#2F8F42"; else -> "#FFFFFF" })).then(if (kieu in listOf("c", "dd", "on")) Modifier else Modifier.vienT("#CFE3D1")).padding(horizontal = (if (cao > 30) 11 else 9).dp), Alignment.Center) { Ct(ten, when (kieu) { "c", "dd", "on" -> "#FFFFFF"; "td" -> "#C2362F"; else -> "#1F2923" }, co) }
@Composable private fun Tieu(t: String, md: Modifier = Modifier) = Ct(t, "#1F2923", 12.5, md, dongMax = 4, dong = 17)
@Composable private fun Phu(t: String) = Ct(t, "#66736A", 12.5, dongMax = 4, dong = 17)
@Composable private fun Cot(rong: Float? = null, khe: Float = 7f, nd: @Composable ColumnScope.() -> Unit) = Column(Modifier.then(if (rong != null) Modifier.width(rong.dp) else Modifier.width(IntrinsicSize.Max)).nenHop(), Arrangement.spacedBy(khe.dp), content = nd)

@Composable private fun NoiDung(p: Trang, h: Hop) { val t = p.t; val so = t.so; val r = h.r
    when (h.loai) {
        "hoi" -> { val q = h.a as Hoi; Cot { Column { Tieu(q.tieu); if (q.phu.isNotEmpty()) Phu(q.phu) }; Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { q.nut.forEach { n -> NutH(n.ten, n.kieu, Modifier.weight(max(1f, p.but.rong(n.ten, 15f) + 22))) { t.tat(); n.lam() } } } } }
        "tb" -> { LaunchedEffect(Unit) { delay(5000); if (t.hop === h) t.tat() }; Cot { Tieu(h.a as String) } }
        "dong1" -> { LaunchedEffect(Unit) { delay(5000); if (t.hop === h) t.tat() }; Cot { Tieu(h.a as String); NutH("Hoàn tác", "", Modifier.fillMaxWidth()) { t.tat(); t.hoanTac() } } }
        "fx" -> Column(Modifier.width(146.dp).nenHop(0f, vien = "#3F9A50")) { val co = so.loai(r!!); LOAI.forEach { l -> Row(Modifier.fillMaxWidth().height(30.dp).bam(1f, l.ma) { t.tat(); if (l.ma != co) t.doi { so.doiLoai(r, l.ma) } }.background(mau(l.nen)).padding(start = 8.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ct(l.ma, l.chu, 12.5, Modifier.width(50.dp)); Ct(l.ten, l.chu, 12.5, Modifier.weight(1f)); if (l.ma == co) Ct("✓", l.chu, 12.5) } } }
        "lich" -> { val q = h.a as Lich2; Cot(222f) { LichThang(q.dau, so.NAY) { t.tat(); h.f(Lich.s(it)) }; NutH("Hôm nay", "", Modifier.fillMaxWidth()) { t.tat(); h.f(Lich.s(so.NAY)) }; if (q.xoa) NutH("Xoá hẹn", "td", Modifier.fillMaxWidth()) { t.tat(); h.f("") } } }
        "tien" -> { val (e, j) = h.a as Pair<*, *>; BangTien(e as Long, j as Long, { t.tat() }) { a, b -> t.tat(); if (a != e || b != j) h.f(a to b) } }
        "infor" -> Infor(p, r!!)
        "chinhCo" -> { @Suppress("UNCHECKED_CAST") val q = h.a as Pair<Int, Int>; val oX = if (t.vung == null) listOf(r!! to t.cot()[q.second]).filter { it.second in "DEFHB" && t.giaTri(it.first, it.second).isNotEmpty() } else t.oXoaDuoc()
            Column(Modifier.width(IntrinsicSize.Max).nenHop(0f, vien = "#3F9A50")) { Box(Modifier.fillMaxWidth().height(28.dp).background(doc2("#2F8F42", "#1F7330")).padding(horizontal = 8.dp), Alignment.CenterStart) { Ct(if (t.coVung()) { val v = t.vung!!; "${abs(v[2] - v[0]) + 1} hàng, ${abs(v[3] - v[1]) + 1} cột" } else "Cột ${CHU_COT[t.o]}, hàng ${q.first + 17}", "#FFFFFF", 13) }
                @Composable fun hang(ten: String, m: String, nen: String, lam: () -> Unit) = Box(Modifier.fillMaxWidth().height(36.dp).bam(1f, ten, lam = lam).background(mau(nen)).drawBehind { drawRect(mau("#C9E3CD"), size = Size(size.width, 1.dp.toPx())) }.padding(horizontal = 14.dp), Alignment.Center) { Ct(ten, m, 14) }
                if (!t.coVung()) hang("Chèn hàng dưới", "#1F2923", "#FFFFFF") { t.tat(); t.chenDuoi(r!!) } else hang("Chụp vùng này", "#1F2923", "#FFFFFF") { t.tat(); p.chupVung(h.neo) }
                if (oX.isNotEmpty()) hang("Xoá trắng ${oX.size} ô", "#FFFFFF", "#D93F3F") { t.tat(); t.xoaTrang(oX) }; hang("Huỷ", "#1F2923", "#FFFFFF") { t.tat(); t.vung = null } } }
        "anh" -> HopAnh(p, r!!, h.a as Uri)
        "daxoa" -> DaXoa(p, r!!)
        "menu" -> Menu(p, h.neo)
        "sync" -> Cot(264f) { Tieu("Đồng bộ với web"); when (t.tt) { "on" -> Phu("Đang chạy, lần gần nhất ${t.ttLuc}"); "dang" -> Phu("Đang đồng bộ…"); "dung" -> { Phu("${t.ttChu}, đang dừng chờ Boss"); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Đúng rồi, cứ đồng bộ", "dd", Modifier.weight(1.6f), co = 13) { t.tat(); t.cuDongBo() }; NutH("Hoàn tác", "", Modifier.weight(1f), co = 13) { t.tat(); t.hoanTac() } } }; else -> Phu(t.ttChu) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(mau("#DCE9DE"))); Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Tieu("Mật khẩu web", Modifier.weight(1f)); NutH("Đặt lại…", "", cao = 28f, co = 13) { t.hop = Hop("mkweb", h.neo) } } }
        "mkweb" -> MkWeb(p)
        "bk" -> { var ds by remember { mutableStateOf<List<SaoLuu.Ban>?>(null) }; LaunchedEffect(Unit) { ds = kotlinx.coroutines.withContext(t.nen) { t.sao.ke() } }; Cot(220f, 3f) { Tieu("Mở bản dự phòng"); val l = ds; if (l != null && l.isEmpty()) Phu("Chưa có bản nào"); l?.forEach { b -> var hoi by remember { mutableStateOf(false) }
            Muc("${b.luc} · ${b.so} khách") { hoi = !hoi }; if (hoi) { Tieu("Thay bảng đang mở bằng bản này?"); Phu("Bảng hiện tại được cất thành bản dự phòng trước."); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Thay", "dd", Modifier.weight(1f)) { t.tat(); t.moBan(b.ten) }; NutH("Huỷ", "", Modifier.weight(1f)) { hoi = false } } } } } }
        "vien" -> Vien(p); "nut16" -> ChinhNut(p, h.a as String)
        "cot" -> Cot(200f, 3f) { Tieu("Ẩn cột"); TEN_COT.forEach { (k, ten) -> if (k != "D") { val an = k in t.an; Row(Modifier.fillMaxWidth().height(34.dp).bam(1f, ten) { t.an = if (an) t.an - k else t.an + k; t.vung = null; if (t.o in t.an) t.o = "D"; t.luuCai(); t.ve() }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ct("${CHU_COT[k]} · $ten", if (an) "#9AA39C" else "#1F2923", 14, Modifier.weight(1f)); Ct(if (an) "Đang ẩn" else "✓", if (an) "#C2362F" else "#2F8F42", 13) } } } }
        "khoaP" -> KhoaMk(p)
        "nhapxl" -> { val k = h.a as Excel.So; Cot(280f) { Tieu(if (k.sua.isEmpty() && k.them.isEmpty()) "File này không có gì khác với bảng" else "Nhập Excel: sửa ${k.sua.size} khách, thêm ${k.them.size} khách mới"); if (k.sai > 0) Phu("Bỏ qua ${k.sai} chỗ thiếu tên, tiền hay ngày vay"); if (k.sua.isEmpty() && k.them.isEmpty()) NutH("Đóng", "", Modifier.fillMaxWidth()) { t.tat() } else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Nhập", "c", Modifier.weight(1f)) { t.tat(); t.doi { Excel.ap(so, k) } }; NutH("Huỷ", "", Modifier.weight(1f)) { t.tat() } } } }
        "gio" -> GioHen(p, r!!)
        "set" -> HopLap(p)
    } }
@Composable private fun Muc(ten: String, nen: String = "", chu: String = "#1F2923", lam: () -> Unit) = Box(Modifier.fillMaxWidth().height(40.dp).bam(1f, ten, lam = lam).then(if (nen.isEmpty()) Modifier else Modifier.background(mau(nen))).padding(horizontal = 8.dp), Alignment.CenterStart) { Ct(ten, chu, 15) }

// ── ⋯
@Composable private fun Menu(p: Trang, neo: Rect) { val t = p.t; fun qua(l: String, a: Any? = null) { t.hop = Hop(l, neo, a = a) }
    Column(Modifier.width(242.dp).nenHop().verticalScroll(rememberScrollState()), Arrangement.spacedBy(7.dp)) {
        Muc("Đồng bộ với web…") { qua("sync") }; Muc("Hoàn tác") { t.tat(); t.hoanTac() }; Muc("Tải lại") { t.tat(); t.taiLai() }; Muc("Thêm khách mới") { t.tat(); t.themKhach()?.let { r -> t.nenLam { delay(120); p.mo(Hop("infor", p.oHang(r.id, "D"), r)) } } }; Muc("Ẩn cột…") { qua("cot") }; Muc("Viền ô chọn") { qua("vien") }
        Muc("Chỉnh nút hàng 16") { t.hop = Hop("nut16", Rect(98f, 386f, 471f, 420f), a = "fx") }; Muc("Chụp vùng ô đang chọn") { t.tat(); p.chupVung(neo) }
        Muc("Xuất Excel", "#2F8F42", "#FFFFFF") { t.tat(); if (t.so.H.isEmpty()) t.canBao("Chưa có khách để xuất") else t.nenLam { val H = t.so.H.map { it.ban() }; val b = kotlinx.coroutines.withContext(t.nen) { Excel.xuat(H, t.so) }; p.raFile("TCX_${t.gioTen()}.xlsm", "application/vnd.ms-excel.sheet.macroEnabled.12", b) } }; Muc("Nhập Excel") { t.tat(); p.vaoFile() }
        Muc("Mở bản dự phòng") { qua("bk") }; Muc("Lưu bản sao dữ liệu ra Tải về") { t.tat(); if (t.so.H.isEmpty()) t.canBao("Chưa có dữ liệu để lưu") else p.raFile("TCX_${t.gioTen()}.json", "application/json", t.chuJson().toByteArray()) }; Muc("Đăng xuất") { t.tat(); t.dangXuat() } } }

// ── lịch
@Composable fun LichThang(dau: LocalDate?, nay: LocalDate, chon: (LocalDate) -> Unit) { var th by remember { mutableStateOf(YearMonth.from(dau ?: nay)) }
    Column(Modifier.width(202.dp)) { Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(34.dp, 30.dp).bam(1f, "Tháng trước") { th = th.minusMonths(1) }, Alignment.Center) { Ct("◀", "#1F2923", 12.5) }; Ct("Tháng ${th.monthValue} · ${th.year}", "#1F2923", 12.5, Modifier.weight(1f), can = TextAlign.Center); Box(Modifier.size(34.dp, 30.dp).bam(1f, "Tháng sau") { th = th.plusMonths(1) }, Alignment.Center) { Ct("▶", "#1F2923", 12.5) } }
        Row(Modifier.padding(top = 7.dp), Arrangement.spacedBy(1.dp)) { listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach { Ct(it, "#66736A", 12.5, Modifier.width(28.dp), can = TextAlign.Center, dong = 20) } }
        val lui = th.atDay(1).dayOfWeek.value - 1; for (h in 0 until (lui + th.lengthOfMonth() + 6) / 7) Row(Modifier.padding(top = 1.dp), Arrangement.spacedBy(1.dp)) { for (c in 0 until 7) { val n = h * 7 + c - lui + 1; if (n !in 1..th.lengthOfMonth()) Spacer(Modifier.size(28.dp, 26.dp)) else { val d = th.atDay(n); val goc = d == dau; val hn = d == nay
            Box(Modifier.size(28.dp, 26.dp).bam(1f, Lich.s(d)) { chon(d) }.then(if (goc) Modifier.background(mau("#40944D")) else Modifier).then(if (hn) Modifier.vienT("#40944D", 1.5f) else Modifier), Alignment.Center) { Ct("$n", if (goc) "#FFFFFF" else if (hn) "#D0240A" else "#1F2923", 12.5) } } } } } }

// ── bảng tiền: lãi tuần = 10 % số tiền tới khi sửa tay
class HaiTien(e: Long, j: Long, luonTuTinh: Boolean) { var E by mutableLongStateOf(e); var J by mutableLongStateOf(if (luonTuTinh && j == 0L) Math.round(e / 10.0) else j); var dang by mutableStateOf("E"); var tay = j > 0 && j != Math.round(e / 10.0)
    fun q() = if (dang == "E") E else J; val nac get() = if (dang == "E") 1000000L else 100000L; val cong get() = if (dang == "E") longArrayOf(-500000, -100000, 100000, 500000) else longArrayOf(-50000, -10000, 10000, 50000)
    fun dat(k: String, v0: Long) { val v = v0.coerceIn(0, 99999999); if (k == "J") { J = v; tay = true } else { E = v; if (!tay) J = Math.round(v / 10.0) } } }
/** ô tiền: gõ tắt 7000 là 7.000.000, lãi 250 là 250.000 · đang gõ thì để nguyên chữ */
@Composable private fun OTien(q: HaiTien, k: String, co: Number, m: String, md: Modifier, vaoLuon: Boolean, xong: () -> Unit) { var go by remember { mutableStateOf<String?>(null) }; val v = if (k == "E") q.E else q.J; val chu = go ?: if (v == 0L) "" else tien(v)
    OGo(chu, md, m, co, can = TextAlign.End, so = true, max = 10, chonHet = true, vaoLuon = vaoLuon, focus = { if (it) q.dang = k; go = null }, xong = xong) { n -> val x = n.filter { it.isDigit() }.take(8).toLongOrNull() ?: 0; go = if (x == 0L) "" else tien(x); q.dat(k, if (x > 0 && x < (if (k == "E") 100000 else 10000)) x * 1000 else x) }
    LaunchedEffect(v) { val g = go; if (g != null) { val x = soNguyen(g); if (v != x && v != x * 1000) go = null } } }
@Composable private fun BangTien(e: Long, j: Long, huy: () -> Unit, luu: (Long, Long) -> Unit) { val q = remember { HaiTien(e, j, true) }; fun xong() = luu(q.E, q.J)
    Column(Modifier.width(260.dp).nenHop(), Arrangement.spacedBy(6.dp)) {
        listOf("E" to "Số tiền", "J" to "Lãi tuần").forEach { (k, ten) -> val on = q.dang == k; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Row(Modifier.width(204.dp).height(30.dp).background(mau("#F3FAF5")).vienT(if (on) "#14904A" else "#A8D5B5", if (on) 2f else 1f).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { Ct(ten, "#59636E", 12); OTien(q, k, 12, "#1F2328", Modifier.weight(1f), k == "E", ::xong) }
            if (k == "E") Box(Modifier.size(30.dp).bam(.96f, "Huỷ", lam = huy).background(mau("#F9DCDC")), Alignment.Center) { Ct("✕", "#C0392B", 12, dam = 600) } } }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(4.dp)) { for (i in 1..6) { val on = q.q() == i * q.nac; Box(Modifier.weight(1f).height(26.dp).bam(.96f) { q.dat(q.dang, i * q.nac) }.background(mau(if (on) "#14904A" else "#F0F3F1")), Alignment.Center) { Ct(if (q.dang == "E") "${i}tr" else "${i * 100}", if (on) "#FFFFFF" else "#3B6D11", 12, dam = 600) } } }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(5.dp)) { q.cong.forEach { c -> Box(Modifier.weight(1f).height(26.dp).bam(.96f) { q.dat(q.dang, q.q() + c) }.background(mau(if (c < 0) "#F9DCDC" else "#DDF1E3")), Alignment.Center) { Ct((if (c > 0) "+" else "−") + abs(c) / 1000, if (c < 0) "#C0392B" else "#14904A", 12, dam = 600) } }; Box(Modifier.size(34.dp, 26.dp).bam(.96f, "Lưu", lam = ::xong).background(mau("#14904A")), Alignment.Center) { Ct("✓", "#FFFFFF", 12, dam = 600) } } } }

// ── Infor
@Composable private fun Infor(p: Trang, r: Khach) { val t = p.t; val so = t.so; val q = remember { HaiTien(r.E, r.J, false) }; val fm = LocalFocusManager.current
    var D by remember { mutableStateOf(r.D) }; var I by remember { mutableStateOf(r.I) }; var K by remember { mutableStateOf(r.K) }; var L by remember { mutableStateOf(r.L) }; var B by remember { mutableStateOf(Lich.ng(r.B)) }; var ngMoi by remember { mutableStateOf("") }; var kM by remember { mutableStateOf(r.C) }; var vg by remember { mutableStateOf(so.laVang(r)) }; var lich by remember { mutableStateOf(false) }
    val ok1 = I.isEmpty() || I.length == 10 || I == r.I; val ok2 = B.isBlank() || B == Lich.ng(r.B) || so.doc(B) != null; val hg = remember { t.hang().indexOfFirst { it.id == r.id } }
    fun luu() { if (!ok1 || !ok2) return; val d = ngMoi.ifEmpty { if (B.isNotBlank() && B != Lich.ng(r.B)) Lich.s(so.doc(B)!!) else r.B }; t.tat(); t.doi { r.C = kM; if (!vg) r.vang = 0; if (D.isNotBlank()) so.doiTen(r, D.trim()); r.E = q.E; r.J = q.J; r.I = I; r.K = K.trim(); r.L = L.trim(); if (d.isNotEmpty() && d != r.B) so.doiVay(r, d); so.laiTay.clear() } }
    @Composable fun ong(ten: String) { Ct(ten, "#1F2923", 14) }
    val O = Modifier.height(24.dp).background(mau("#F0F5F0"))
    Column(Modifier.width(370.dp).quang(mau("#000000A0"), 0.dp, 20.dp, nen = Color.White).background(Color.White).border(2.dp, Color.Black).padding(2.dp)) {
        Row(Modifier.fillMaxWidth().height(32.dp).background(doc2("#2A8A3D", "#1B6A2C")).padding(horizontal = 6.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            Box(Modifier.size(26.dp, 24.dp).background(Color.White), Alignment.Center) { Ct(if (hg < 0) "" else "${hg + 17}", "#1E7A34", 14, dam = 600) }; Box(Modifier.weight(1f).height(24.dp).background(Color.White).padding(horizontal = 6.dp), Alignment.CenterStart) { OGo(D, Modifier.fillMaxWidth(), "#1F2421", 14, 600, max = 15, goiY = "Tên", nut = ImeAction.Next, vaoLuon = r.D.isEmpty(), xong = { fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) }) { D = it } }
            Box(Modifier.size(1.dp, 15.dp).background(Color.White.copy(alpha = .75f))); Box(Modifier.size(90.dp, 24.dp).background(Color.White).then(if (ok1) Modifier else Modifier.vienT("#D3231B", 1.5f)), Alignment.Center) { OGo(I, Modifier.fillMaxWidth(), "#1F2421", 14, can = TextAlign.Center, so = true, max = 10, goiY = "SĐT", xong = ::luu) { v -> I = v.filter { it.isDigit() }.take(10) } }
            Box(Modifier.size(25.dp).bam(.9f, "Xoá SĐT") { I = "" }, Alignment.Center) { Hinh(HT.TAY, Color.White, 17, khung = 16f) }; Ct("INFOR", "#FFE680", 13) }
        Row(Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { ong("Ghi chú:"); Box(O.weight(1f).padding(horizontal = 6.dp), Alignment.CenterStart) { OGo(K, Modifier.fillMaxWidth(), "#1F2923", 14, max = 23, xong = ::luu) { K = it } }; Box(Modifier.height(28.dp).bam(1f, "Chọn ngày vay") { fm.clearFocus(); lich = !lich }, Alignment.Center) { ong("Ngày vay:") }
            Box(O.width(46.dp).then(if (ok2) Modifier else Modifier.vienT("#D3231B", 1.5f)), Alignment.Center) { OGo(B, Modifier.fillMaxWidth(), "#1F2923", 14, can = TextAlign.Center, so = true, max = 5, goiY = "dd/mm", chonHet = true, xong = ::luu) { ngMoi = ""; B = locNgay(B, it).take(5) } }; Box(Modifier.height(28.dp).bam(1f, "Today") { ngMoi = Lich.s(so.NAY); B = Lich.ng(so.NAY); lich = false }.padding(horizontal = 2.dp), Alignment.Center) { Ct("Today", "#1E7A34", 14) } }
        if (lich) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), Alignment.Center) { LichThang(so.doc(ngMoi.ifEmpty { if (B == Lich.ng(r.B)) r.B else B }), so.NAY) { ngMoi = Lich.s(it); B = Lich.ng(it); lich = false } }
        Column(Modifier.fillMaxWidth().background(mau("#F3FAF4")).drawBehind { val d = 1.dp.toPx(); drawRect(mau("#A6D5AE"), size = Size(size.width, d)); drawRect(mau("#A6D5AE"), Offset(0f, size.height - d), Size(size.width, d)) }.padding(6.dp, 5.dp), Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth()) { Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { listOf("E" to "Số tiền", "J" to "Lãi tuần").forEach { (k, ten) -> val on = q.dang == k; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { Row(Modifier.weight(1f).height(26.dp).background(Color.White).vienT(if (on) "#2F8F42" else "#A9D3B0", if (on) 2f else 1f).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { Ct(ten, "#4C5A50", 14); OTien(q, k, 14, "#1F2923", Modifier.weight(1f), k == "E" && r.D.isNotEmpty(), ::luu) }; Box(Modifier.size(34.dp, 26.dp).bam(.96f, "$ten về 0") { q.dang = k; q.dat(k, 0) }.background(mau("#F8DEDC")), Alignment.Center) { Ct("0", "#B23A31", 14, dam = 600) } } } }
                Column(Modifier.padding(start = 6.dp).drawBehind { drawRect(mau("#A6D5AE"), size = Size(1.dp.toPx(), size.height)) }.padding(start = 7.dp), Arrangement.spacedBy(3.dp)) { listOf(listOf("K1", "K2"), listOf("K3", "K4")).forEach { h -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { h.forEach { k -> val l = loaiCua(k); val on = !vg && kM == k; Box(Modifier.size(32.dp, 26.dp).bam(.96f, k) { kM = k; vg = false }.background(mau(if (on) l.nen else "#FFFFFF")).then(if (on) Modifier else Modifier.vienT("#C9CFC9")), Alignment.Center) { Ct(k, if (on) l.chu else "#444444", 14, dam = 600) } } } } } }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { for (i in 1..6) { val on = q.q() == i * q.nac; Box(Modifier.weight(1f).height(26.dp).bam(.96f) { q.dat(q.dang, i * q.nac) }.background(mau(if (on) "#CFE8D3" else "#EEF1EC")), Alignment.Center) { Ct(if (q.dang == "E") "${i}tr" else "${i * 100}", "#3F6B20", 14, dam = 600) } } }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { q.cong.forEach { c -> Box(Modifier.weight(1f).height(26.dp).bam(.96f) { q.dat(q.dang, q.q() + c) }.background(mau(if (c < 0) "#F8DEDC" else "#DDF0DF")), Alignment.Center) { Ct((if (c > 0) "+" else "−") + abs(c) / 1000, if (c < 0) "#B23A31" else "#2F8F42", 14, dam = 600) } }; Box(Modifier.size(34.dp, 26.dp).bam(.96f, "Lưu ✓", lam = ::luu).background(mau("#2F8F42")), Alignment.Center) { Ct("✓", "#FFFFFF", 14, dam = 600) } } }
        Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { ong("Ghi chú:"); Box(O.weight(1f).padding(horizontal = 6.dp), Alignment.CenterStart) { OGo(L, Modifier.fillMaxWidth(), "#1F2923", 14, max = 40, xong = ::luu) { L = it } }
            Box(Modifier.size(45.dp, 38.dp).bam(.96f, "HUỶ") { t.tat() }.vienT("#E58B86"), Alignment.Center) { Ct("HUỶ", "#D3231B", 14, dam = 600) }; Box(Modifier.size(43.dp, 38.dp).graphicsLayer { alpha = if (ok1 && ok2) 1f else .45f }.bam(.96f, "LƯU", lam = ::luu).background(mau("#40944D")), Alignment.Center) { Ct("LƯU", "#FFFFFF", 14, dam = 600) } } } }

// ── hộp sau khi chụp: 4 nút mở Zalo, gửi Zalo, gửi Mess, Copy
@Composable fun NutAnh(ten: String, nen: String, m: String, bat: Boolean = true, w: Float = 40f, lam: () -> Unit, nd: @Composable () -> Unit) = Box(Modifier.size(w.dp, 32.dp).graphicsLayer { alpha = if (bat) 1f else .4f }.bam(.95f, ten, bat, lam = lam).background(mau(nen), RoundedCornerShape(6.dp)), Alignment.Center) { nd() }
@Composable private fun HopAnh(p: Trang, r: Khach, u: Uri) { val t = p.t; val fb = t.so.fbCua(r); var da by remember { mutableStateOf(false) }; fun kq(b: Boolean, app: String) { if (b) t.tat() else t.canBao("Máy chưa có $app") }
    Column(Modifier.width(178.dp).nenHop(4f, 9f), Arrangement.spacedBy(3.dp)) { Row(Modifier.fillMaxWidth().padding(start = 3.dp), verticalAlignment = Alignment.CenterVertically) { Ct(r.D, "#1F2923", 12.5, Modifier.weight(1f)); Box(Modifier.size(26.dp, 22.dp).bam(.9f, "Đóng") { t.tat() }, Alignment.Center) { Hinh(HT.X, mau("#C2362F"), 13, khung = 16f) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { NutAnh("Zalo: chép ảnh rồi mở chat", "#E5F0FF", "", lam = { GuiKhach.chepAnh(p.ctx, u); kq(GuiKhach.moZalo(p.ctx, r.I), "Zalo") }) { Ct("Zalo", "#1D5FE0", 12.5, dam = 600) }; NutAnh("Gửi Zalo", "#1F69FF", "", lam = { kq(GuiKhach.guiAnh(p.ctx, u, GuiKhach.ZALO), "Zalo") }) { Hinh(HT.GUI, Color.White, 15) }
            NutAnh("Gửi Mess", "#EDE6FF", "", lam = { if (fb.isNotEmpty()) GuiKhach.chepAnh(p.ctx, u); kq(GuiKhach.guiAnh(p.ctx, u, GuiKhach.MESS), "Messenger") }) { Hinh(HT.MESS, mau("#7A3FF2"), 18) }; NutAnh("Copy ảnh", if (da) "#2F8F42" else "#E6F4E9", "", lam = { da = GuiKhach.chepAnh(p.ctx, u); if (da) t.nenLam { delay(500); if (t.hop?.a === u) t.tat() } }) { if (da) Ct("✓", "#FFFFFF", 14, dam = 600) else Hinh(HT.CHEP, mau("#2F7A3B"), 16, khung = 16f) } } } }

@Composable private fun DaXoa(p: Trang, r: Khach) { val t = p.t; val a = remember { p.ve.rongXoa(r) }; val w = max(a.sum() + 2, 190f); var da by remember { mutableStateOf(false) }; fun u() = GuiKhach.tepAnh(p.ctx, p.ve.anhXoa(r))
    Column(Modifier.nenHop(7f), Arrangement.spacedBy(7.dp)) { Ve(a.sum() + 2, 51f) { p.ve.veXoa(it, r, a) }
        Row(Modifier.width(w.dp), Arrangement.spacedBy(5.dp)) { NutH("Zalo", "", Modifier.weight(1f), 36f, 14) { if (!GuiKhach.guiAnh(p.ctx, u(), GuiKhach.ZALO)) t.canBao("Máy chưa có Zalo") }; NutH("Mess", "", Modifier.weight(1f), 36f, 14) { if (!GuiKhach.guiAnh(p.ctx, u(), GuiKhach.MESS)) t.canBao("Máy chưa có Messenger") }; NutH(if (da) "✓" else "Copy", if (da) "on" else "", Modifier.weight(1f), 36f, 14) { da = GuiKhach.chepAnh(p.ctx, u()) }; NutH("✕", "", Modifier.width(40.dp), 36f, 14) { t.tat() } } } }

// ── mật khẩu web (theo TCX.app)
@Composable private fun MkWeb(p: Trang) { val t = p.t; var a by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }; var loi by remember { mutableStateOf("") }; var dang by remember { mutableStateOf(false) }; var xong by remember { mutableStateOf(false) }
    Cot(280f) { Tieu("Đặt lại mật khẩu web"); if (xong) Phu("Đã đổi. Mở web gõ mật khẩu mới, máy khác đang nhớ số cũ thì gõ lại.") else {
        listOf(0, 1).forEach { i -> Box(Modifier.fillMaxWidth().height(34.dp).background(mau("#F0F5F0")).padding(horizontal = 8.dp), Alignment.CenterStart) { OGo(if (i == 0) a else b, Modifier.fillMaxWidth(), "#1F2923", 15, so = true, max = 10, goiY = if (i == 0) "Mật khẩu mới, 6–10 chữ số" else "Gõ lại lần nữa", vaoLuon = i == 0) { v -> loi = ""; val s = v.filter { it.isDigit() }.take(10); if (i == 0) a = s else b = s } } }
        if (loi.isNotEmpty()) Ct(loi, "#C2362F", 12.5, dongMax = 3, dong = 17) else Phu(if (dang) "Đang đổi…" else "Dùng chung cho TCX trắng và vàng. Nên đủ 10 số khó đoán.")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Đổi mật khẩu", "c", Modifier.weight(1.4f), bat = !dang) { if (a.length !in 6..10) loi = "Mật khẩu phải là 6–10 chữ số" else if (a != b) loi = "Hai lần gõ không giống nhau" else { dang = true; t.doiMk(a) { e -> dang = false; if (e == null) xong = true else loi = e } } }; NutH("Huỷ", "", Modifier.weight(1f), bat = !dang) { t.tat() } } } } }

// ── viền ô chọn
@Composable private fun Vien(p: Trang) { val t = p.t; var n by remember { mutableIntStateOf(0) }; n; val v = t.vien; fun doi(f: () -> Unit) { f(); n++; t.luuCai(); t.ve() }
    @Composable fun hang(ten: String, nd: @Composable RowScope.() -> Unit) = Row(Modifier.fillMaxWidth().height(28.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ct(ten, "#1F2923", 12.5, Modifier.width(60.dp)); nd() }
    key(n) { Cot(306f, 8f) { Tieu("Viền ô chọn"); hang("Độ dày") { NutH("−", "", cao = 28f, co = 13) { doi { v.w = max(.5f, v.w - .5f) } }; Ct((if (v.w % 1f == 0f) "${v.w.toInt()}" else "${v.w}".replace('.', ',')) + " pt", "#1F2923", 12.5, Modifier.width(46.dp), can = TextAlign.Center); NutH("+", "", cao = 28f, co = 13) { doi { v.w = min(5f, v.w + .5f) } } }
        hang("Nét") { NutH("Liền", if (!v.dut) "on" else "", cao = 28f, co = 13) { doi { v.dut = false } }; NutH("Đứt", if (v.dut) "on" else "", cao = 28f, co = 13) { doi { v.dut = true } } }
        hang("Viền hiện") { listOf('T' to "Trên", 'B' to "Dưới", 'L' to "Trái", 'R' to "Phải").forEach { (c, ten) -> NutH(ten, if (c in v.canh) "on" else "", cao = 28f, co = 13) { doi { v.canh = if (c in v.canh) v.canh.replace("$c", "") else v.canh + c } } } }
        hang("Màu") { MauTron(listOf("#000000", "#FFFFFF", "#E5262B", "#FF9F1C", "#FFE14D", "#22C04A", "#1E6BE0", "#8A3FD1"), v.mau, 24f) { doi { v.mau = it } } } } } }
@Composable private fun MauTron(l: List<String>, co: String, w: Float, chon: (String) -> Unit) = l.forEach { m -> Box(Modifier.size(w.dp).bam(.94f, m) { chon(m) }.background(mau(m), CircleShape).then(if (m == co) Modifier.vien1("#2F8F42", 4f, w / 2).vien1("#FFFFFF", 2f, w / 2) else Modifier.vienT("#0000002E", bo = w / 2))) }

// ── chỉnh nút hàng 16
@Composable private fun ChinhNut(p: Trang, dang0: String) { val t = p.t; var dang by remember { mutableStateOf(dang0) }; var n by remember { mutableIntStateOf(0) }; n; val f = p.k.f; val g = p.nut16(dang)
    fun doi(l: (Nut16) -> Unit) { val q = t.nut16.getOrPut(dang) { val x = GOC16.first { it.ten == dang }; Nut16(dang, x.x, x.y, x.w, x.h, x.c, x.m) }; l(q); n++; t.luuCai(); t.ve() }
    Cot(376f) { Tieu("Chỉnh nút hàng 16"); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) { listOf("fx" to "FX", "cam" to "Cam3", "del" to "DEL", "n" to "N+", "sD" to "Ngày", "tc" to "Tổng tiền", "sG" to "$7", "sH" to "Hẹn").forEach { (k, ten) -> Box(Modifier.weight(p.but.rong(ten, 12.5f) + 12).height(28.dp).bam(.96f, "Nút $ten") { dang = k }.background(if (dang == k) doc2("#3FA650", "#1F7A31") else doc2("#FFFFFF", "#ECEFED")).then(if (dang == k) Modifier else Modifier.vienT("#00000024")), Alignment.Center) { Ct(ten, if (dang == k) "#FFFFFF" else "#1F2923", 12.5) } } }
        @Composable fun so(ten: String, v: Float, md: Modifier, buoc: (Float) -> Unit) = Row(md.height(32.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ct(ten, "#1F2923", 12.5, Modifier.width(46.dp)); NutH("−", "", cao = 28f, co = 13) { buoc(v - 1) }; Ct("${Math.round(v)}", "#1F2923", 13, Modifier.width(34.dp), can = TextAlign.Center); NutH("+", "", cao = 28f, co = 13) { buoc(v + 1) } }
        Row { so("Trái", g.x * f, Modifier.weight(1f)) { v -> doi { it.x = (v / f).coerceIn(0f, 460f) } }; so("Trên", g.y, Modifier.weight(1f)) { v -> doi { it.y = v.coerceIn(46f, p.H - 40) } } }; Row { so("Rộng", g.w * f, Modifier.weight(1f)) { v -> doi { it.w = (v / f).coerceIn(20f, 300f) } }; so("Cao", g.h, Modifier.weight(1f)) { v -> doi { it.h = v.coerceIn(18f, 80f) } } }; so("Cỡ chữ", g.c, Modifier) { v -> doi { it.c = v.coerceIn(8f, 30f) } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Ct("Màu chữ", "#1F2923", 12.5, Modifier.width(52.dp)); MauTron(listOf("#16321D", "#FFFFFF", "#FFF04A", "#C4161C", "#0B33C9", "#1E7A34", "#E87400", "#8A3FD1"), g.m, 24f) { m -> doi { it.m = m } } }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Nút này về gốc", "", Modifier.weight(1.2f), co = 14) { t.nut16.remove(dang); n++; t.luuCai(); t.ve() }; NutH("Tất cả về gốc", "", Modifier.weight(1.1f), co = 14) { t.nut16.clear(); n++; t.luuCai(); t.ve() }; NutH("Xong", "c", Modifier.weight(.8f), co = 14) { t.tat() } } } }

// ── hẹn giờ nhắn lại trong hôm nay
@Composable private fun GioHen(p: Trang, r: Khach) { val t = p.t; val so = t.so; val cu = so.gioHen(r); val pn = so.phutNay(); var g by remember { mutableIntStateOf(if (cu.isNotEmpty()) cu.take(2).toInt() else -1) }
    @Composable fun o(ten: String, on: Boolean, lam: () -> Unit) = Box(Modifier.size(42.dp, 34.dp).bam(.95f, ten, lam = lam).background(mau(if (on) "#2F8F42" else "#F0F5F0")), Alignment.Center) { Ct(ten, if (on) "#FFFFFF" else "#1F2923", 15) }
    val xin = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    Cot(216f + 20 + 12) { Tieu("Hẹn ${r.D}" + if (cu.isNotEmpty()) ", đang hẹn $cu" else ""); val gs = (0..23).filter { it * 60 + 55 > pn }; if (gs.isEmpty()) Phu("Hôm nay hết giờ hẹn rồi") else Phu("Giờ")
        gs.chunked(5).forEach { l -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { l.forEach { x -> o(p2(x), g == x) { g = x } } } }
        if (g >= 0) { Phu("Phút"); (0..55 step 5).filter { g * 60 + it > pn }.chunked(5).forEach { l -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { l.forEach { m -> val b = "${p2(g)}:${p2(m)}"; o(p2(m), b == cu) { if (android.os.Build.VERSION.SDK_INT >= 33) xin.launch(android.Manifest.permission.POST_NOTIFICATIONS); t.datMai(r, b); t.tat(); t.nho = 0 } } } } }
        if (cu.isNotEmpty()) NutH("Bỏ hẹn", "dd", Modifier.fillMaxWidth()) { t.datMai(r, null); t.tat() } } }
