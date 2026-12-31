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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.LocalTime

private fun tam(a: String, b: String) = listOf(Net("M12 1.6L22.8 20.4H1.2z", 1.6f, true, mau(a)), Net("M12 7.6v6.4", 2.6f, mau = mau(b)), Net(tron(12, 17.4, 1.6), mau = mau(b)))
/** bảng nhện: khách phải nhắn hôm nay, trượt vào từ mép phải, bắt đầu ngay sau cột số ngày */
@Composable fun BangNhen(p: Trang) { val t = p.t; val x = p.k.phaiG
    AnimatedVisibility(t.nhen, Modifier.offset(x.dp, 53.dp).size((p.W - x).dp, (p.H - 58).dp).clipToBounds(), enter = slideInHorizontally(tween(260)) { it }, exit = slideOutHorizontally(tween(200)) { it }) { val so = t.so; val lan = t.lan
        LaunchedEffect(Unit) { while (true) { delay(20000); t.ve() } }
        Column(Modifier.fillMaxSize().background(Color.White).vienT("#3F9A50").pointerInput(Unit) { detectTapGestures { } }) {
            val nhom = remember(lan) { NHOM.map { it to so.nhom(it.khoa) } }; val mo = t.moNhom ?: setOf("g7", "g14", "nay"); val co = nhom.filter { it.second.isNotEmpty() }.map { it.first.khoa }.toSet(); val kl = remember(lan) { so.khongLai() }
            fun doiHet() { t.moNhom = if (co.any { it in mo }) emptySet() else co; t.moKh = emptySet() }
            Row(Modifier.fillMaxWidth().height(46.dp).bam(1f, "Thu gọn hoặc mở hết", lam = ::doiHet).background(doc2("#2F9443", "#1D7430")).padding(start = 7.dp), verticalAlignment = Alignment.CenterVertically) { Ct("${so.H.count { it.C == "K1" }} dây xanh K1", "#FFFFFF", 15, Modifier.weight(1f), 600); Box(Modifier.size(44.dp, 46.dp).bam(.9f, "Đóng bảng nhện") { t.nhen = false }, Alignment.Center) { Ct("✕", "#FFFFFF", 15) } }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                val k1 = so.H.filter { it.C == "K1" }; val viec = so.viec()
                Column(Modifier.padding(horizontal = 4.dp, vertical = 3.dp)) { listOf("Tổng vốn:" to tien(k1.sumOf { it.E }), "Tổng lãi:" to tien(k1.sumOf { it.J }), "${Lich.thu(so.NAY)}, ${Lich.ng(so.NAY)}" to if (viec.isEmpty()) "hết việc" else "còn ${viec.size} dây", "Lãi cần thu:" to tien(so.laiTuanTron(viec))).forEach { (a, b) -> Row(Modifier.fillMaxWidth().height(28.dp).padding(start = 7.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Ct(a, "#59636E", 15, Modifier.weight(1f)); Ct(b, "#1F2328", 15) } } }
                if (kl.isNotEmpty()) { val moKl = "klai" in mo; DauNhom("Không thu lãi", kl.size, tien(kl.sumOf { it.E }), "#FFFFFF", Modifier.background(doc2("#B23A31", "#8A2219"))) { t.moNhom = if (moKl) mo - "klai" else mo + "klai" }
                    AnimatedVisibility(moKl, enter = expandVertically(), exit = shrinkVertically()) { Column { kl.forEach { r -> Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 6.dp).height(44.dp).bam(1f, "Khách ${r.D}") { t.toiHang(r.id) }.drawBehind { drawRect(mau("#D9B8B5"), Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Ct(r.D, "#D9534A", 15, Modifier.weight(1f)); Ct(tien(r.E), "#1F2328", 15) } } } } }
                nhom.forEach { (n, l) -> if (l.isNotEmpty()) { val moN = n.khoa in mo; val con = l.filter { so.conLam(it) }
                    DauNhom(n.ten, con.size, tien(so.laiTuanTron(con)), if (moN) "#FFFFFF" else n.mau, Modifier.background(mau(if (moN) n.mau else n.mau + "24")), if (n.canh != null) tam(n.canh, n.dau!!) else null, if (moN) "#FFFFFF" else "#1F2328") { t.moNhom = if (moN) mo - n.khoa else mo + n.khoa }
                    AnimatedVisibility(moN, enter = expandVertically(), exit = shrinkVertically()) { Column(Modifier.padding(bottom = 4.dp)) { l.forEach { r -> KhachNhen(p, r) } } } } }
                if (viec.isEmpty()) Ct("Hôm nay hết việc.", "#59636E", 15, Modifier.padding(11.dp)); Spacer(Modifier.height(30.dp)) } } } }
@Composable private fun DauNhom(ten: String, n: Int, so: String, m: String, nen: Modifier, tam: List<Net>? = null, mTien: String = m, lam: () -> Unit) = Row(Modifier.fillMaxWidth().height(45.dp).bam(1f, "Nhóm $ten", lam = lam).background(Color.White).then(nen).drawBehind { drawRect(Color.White, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(start = 11.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    if (tam != null) Hinh(tam, Color.White, 14).also { Spacer(Modifier.width(4.dp)) }; Ct(ten, m, 15, dam = 600); Ct("($n)", m, 15, Modifier.padding(start = 4.dp).weight(1f)); Ct(so, mTien, 15) }
@Composable private fun KhachNhen(p: Trang, r: Khach) { val t = p.t; val so = t.so; val mo = r.id in t.moKh; val con = so.conLam(r); val g = so.gioHen(r)
    Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 6.dp).height(44.dp).bam(1f, "Khách ${r.D}") { t.toiHang(r.id); t.moKh = if (mo) emptySet() else setOf(r.id); t.suaMau = "" }.drawBehind { drawRect(mau("#46A04F"), Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Ct(r.D, if (con) "#1F2328" else "#9AA39C", 15, Modifier.weight(1f)); Ct(if (g.isNotEmpty()) g else if (!con) "✓" else "", "#7C8A80", 14) }
    AnimatedVisibility(mo, enter = expandVertically(), exit = shrinkVertically()) { Column(Modifier.fillMaxWidth().padding(start = 11.dp, end = 6.dp, top = 1.dp, bottom = 5.dp).background(mau("#F6FAF6")).padding(6.dp)) { NoiNhan(p, r, "Hẹn") } } }
/** câu nhắn của khách và Zalo, Mess, Copy, Mai, Hẹn, $7 · giữ câu nhắn để sửa mẫu câu */
@Composable private fun NoiNhan(p: Trang, r: Khach, tenHen: String) { val t = p.t; val so = t.so; val lan = t.lan; val l = remember(lan) { so.tinNhen(r) }; val chu = l.joinToString("\n") { it.chu }; var da by remember(chu) { mutableStateOf(false) }; var neo by remember { mutableStateOf(Rect.Zero) }; val fb = so.fbCua(r)
    if (l.isNotEmpty()) { l.forEach { q -> val khoa = "${r.id}|${q.khoa}"
        if (t.suaMau == khoa) { val mk = so.mauCau(r, q.khoa) ?: q.khoa; var v by remember { mutableStateOf(so.mau[mk] ?: MAU[mk] ?: "") }
            Ct("Mẫu: ${TENMAU[mk] ?: ""}", "#59636E", 12, dongMax = 2, dong = 16); OGo(v, Modifier.fillMaxWidth().padding(vertical = 3.dp), "#1B6B34", 14, max = 160, vaoLuon = true, xong = { t.doi { if (v.isBlank() || v == MAU[mk]) so.mau.remove(mk) else so.mau[mk] = v }; t.suaMau = "" }) { v = it }; if (v.isNotBlank()) Ct(so.xemMau(r, v), "#1F2328", 14, dongMax = 4, dong = 20)
            Row(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(5.dp)) { NutH("Lưu", "c", cao = 34f, co = 14) { t.doi { if (v.isBlank() || v == MAU[mk]) so.mau.remove(mk) else so.mau[mk] = v }; t.suaMau = "" }; NutH("Về gốc", "", cao = 34f, co = 14) { t.doi { so.mau.remove(mk) }; t.suaMau = "" }; NutH("Huỷ", "", cao = 34f, co = 14) { t.suaMau = "" } } }
        else Ct(q.chu, "#1F2328", 15, Modifier.fillMaxWidth().bam(1f, "Câu nhắn", giu = { t.suaMau = khoa }) { da = GuiKhach.chepChu(p.ctx, chu) }, dongMax = 4, dong = 21) }
        Row(Modifier.padding(top = 5.dp, bottom = 6.dp), Arrangement.spacedBy(5.dp)) { NutAnh("Zalo: chép câu rồi mở chat", "#1F69FF", "", w = 56f, lam = { GuiKhach.chepChu(p.ctx, chu); if (!GuiKhach.moZalo(p.ctx, r.I)) t.canBao("Máy chưa có Zalo") }) { Ct("Zalo", "#FFFFFF", 14, dam = 600) }; NutAnh("Mess: chép câu rồi mở chat", "#EDE6FF", "", w = 44f, lam = { GuiKhach.chepChu(p.ctx, chu); if (!GuiKhach.moMess(p.ctx, fb)) t.canBao("Máy chưa có Messenger") }) { Hinh(HT.MESS, mau("#7A3FF2"), 20) }; NutAnh("Copy câu nhắn", if (da) "#2F8F42" else "#E6F4E9", "", w = 44f, lam = { da = GuiKhach.chepChu(p.ctx, chu) }) { if (da) Ct("✓", "#FFFFFF", 14, dam = 600) else Hinh(HT.CHEP, mau("#2F7A3B"), 17, khung = 16f) } } }
    val cho = so.dangCho(r) && so.gioHen(r).isEmpty(); Row(horizontalArrangement = Arrangement.spacedBy((if (tenHen == "Hẹn") 4 else 7).dp)) {
        NutMai("Mai", cho, 56f) { t.datMai(r, if (cho) null else "1"); t.nho = 0 }; NutMai(so.gioHen(r).ifEmpty { tenHen }, so.gioHen(r).isNotEmpty(), if (tenHen == "Hẹn") 58f else 76f, Modifier.onGloballyPositioned { val d = p.matDo; val b = it.localToWindow(Offset.Zero); neo = Rect(b.x / d, b.y / d, (b.x + it.size.width) / d, (b.y + it.size.height) / d) }) { p.mo(Hop("gio", neo.translate(-p.goc.x, -p.goc.y), r)) }
        Box(Modifier.size(56.dp, 38.dp).bam(.96f, "Đóng 1 tuần cho ${r.D}") { if (t.dong1(r) == null) t.canBao("Hàng này không đóng tuần được") }.background(doc2("#52B05C", "#38903F"), RoundedCornerShape(5.5.dp)), Alignment.Center) { Ct("$7", "#FFFFFF", 15) } } }
@Composable private fun NutMai(ten: String, on: Boolean, w: Float, md: Modifier = Modifier, lam: () -> Unit) = Box(md.size(w.dp, 38.dp).bam(.96f, ten, lam = lam).background(mau(if (on) "#CFE8D3" else "#FFFFFF"), RoundedCornerShape(5.5.dp)).vienT("#A6D5AE", bo = 5.5f), Alignment.Center) { Ct(ten, "#2F7A37", 15) }

/** bảng nhỏ kế cột số ngày của hàng đang chọn */
@Composable fun BangNho(p: Trang) { val t = p.t; val r = t.so.R(t.nho) ?: return; if (t.nhen) return; val lan = t.lan; val i = remember(lan) { t.hang().indexOf(r) }; val v = p.ds.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }; if (v == null) { LaunchedEffect(Unit) { t.nho = 0 }; return }; val y = 423f + v.offset / p.matDo
    Layout({ Box(Modifier.width(210.dp).quang(mau("#00000038"), 0.dp, 24.dp, 8.dp, Color.White).background(Color.White).vien1("#B5DCB9").pointerInput(Unit) { detectTapGestures { } }.padding(8.dp)) { Column { NoiNhan(p, r, "Hẹn giờ") } } }, Modifier.fillMaxSize()) { ms, cs -> val m = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = cs.maxWidth)); val d = p.matDo; val day = ((p.H - p.ban - 8) * d).toInt(); layout(cs.maxWidth, cs.maxHeight) { m.place(((p.k.phaiG + 4).coerceAtMost(p.W - 6 - 210) * d).toInt(), (y * d).toInt().coerceIn(0, max(0, day - m.height))) } } }

/** 12 giờ trưa trở đi, lần mở đầu trong ngày: nhện thả tơ, chào rồi mở bảng */
@Composable fun ThaTo(p: Trang) { val t = p.t; var hien by remember { mutableStateOf(false) }; var noi by remember { mutableStateOf(false) }; val y by animateFloatAsState(if (hien) 0f else -110f, tween(850, easing = EaseOutBack), label = "to")
    LaunchedEffect(Unit) { delay(1200); val d = Lich.s(t.so.NAY); if (t.so.gioNay().hour >= 12 && t.cai.getString("nhen12", "") != d && t.hop == null && t.sua == null && !t.che) { t.cai.edit().putString("nhen12", d).apply(); hien = true; delay(900); noi = true; delay(2500); noi = false; hien = false; if (t.hop == null && t.sua == null) { t.moNhom = null; t.nhen = true } } }
    if (hien || y > -109f) { val x = min(p.W - 24 - 42, p.W - 88); Canvas(Modifier.offset(x.dp, y.dp).size(84.dp, 110.dp)) { val d = density; val c = Offset(42 * d, 62 * d); val k = 84f / 150 * d; drawLine(mau("#9CCFA5"), Offset(c.x, 0f), c, 1.2f * d)
        listOf(30, 60, 120, 150).forEach { a -> listOf(1, -1).forEach { b -> val g = a * Math.PI / 180; val vx = (Math.sin(g) * b).toFloat(); val vy = -Math.cos(g).toFloat(); fun o(m: Float, n: Float): Offset { return Offset(c.x + (vx * m - vy * n * b) * k, c.y + (vy * m + vx * n * b) * k) }; val m = o(40f, 6f); val f = o(70f, 0f); drawLine(mau("#46A04F"), o(10f, 0f), m, 3 * k); drawLine(mau("#46A04F"), m, f, 3 * k); drawCircle(mau("#6fd97e"), 3.6f * k, m); drawCircle(mau("#6fd97e"), 3.6f * k, f) } }
        drawRoundRect(mau("#15171A"), Offset(c.x - 11 * k, c.y - 26 * k), Size(22 * k, 52 * k), CornerRadius(11 * k)); drawCircle(mau("#6fd97e"), 7.5f * k, Offset(c.x, c.y - 15 * k)); drawCircle(mau("#D9FFE3"), 4 * k, Offset(c.x, c.y - 15 * k)); drawCircle(mau("#6fd97e"), 2.6f * k, Offset(c.x, c.y + 16 * k)) }
        if (noi) { val n = t.so.con().size; Box(Modifier.offset((x - 214).dp, 47.dp).width(210.dp).quang(mau("#00000038"), 0.dp, 20.dp, 6.dp, Color.White).background(Color.White).padding(10.dp, 8.dp)) { Ct("${t.so.gioNay().hour} giờ rồi Boss. " + if (n > 0) "Hôm nay còn $n khách phải nhắn." else "Hôm nay hết việc.", "#1F2923", 13, dongMax = 3, dong = 18) } } } }

// ── ⚡ điều khiển Lap
private val LENH = linkedMapOf("giu" to "GIỮ", "ngu" to "NGỦ", "wifiTat" to "WIFI", "tatMay" to "TẮT"); private val XONG = mapOf("ngu" to "Đã khoá", "wifiTat" to "Đã tắt wifi", "tatMay" to "Đã tắt", "giu" to "GIỮ")
private fun gp(l: Long) = java.time.Instant.ofEpochMilli(l).atZone(java.time.ZoneId.systemDefault()).toLocalTime().toString().take(5)
@Composable fun HopLap(p: Trang) { val L = p.t.lap; L.nhip; val on = L.on(); val lap = L.lap; val khoa = lap.optBoolean("khoa")
    Column(Modifier.width(312.dp).quang(mau("#00000033"), 0.dp, 24.dp, 8.dp, Color.White).background(Color.White).vienT("#B5DCB9").padding(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Hinh(HT.SET, mau("#D99A06"), 19); Ct("Lap · ", "#1F2328", 15, Modifier.padding(start = 5.dp), 600); Ct(L.loi.ifEmpty { if (on) if (khoa) "Đang khoá" else "Đang mở" else "Không thấy TCX" }, if (L.loi.isEmpty() && on) if (khoa) "#C77700" else "#1E7A34" else "#8A958C", 15, dam = 600); if (lap.optLong("luc") > 0 && L.loi.isEmpty()) Ct(" · " + gp(lap.optLong("luc")), "#59636E", 15) }
        Spacer(Modifier.height(10.dp)); LENH.keys.chunked(2).forEach { h -> Row(Modifier.padding(bottom = 7.dp), Arrangement.spacedBy(7.dp)) { h.forEach { NutLap(L, it, on, Modifier.weight(1f)) } } }
        Column(Modifier.graphicsLayer { alpha = if (L.coMenu()) 1f else .45f }.drawBehind { drawRect(mau("#DCE9DE"), size = Size(size.width, 1.dp.toPx())) }.padding(top = 5.dp)) { listOf("zalo" to "Menu Zalo", "mess" to "Menu Mess", "zaloA" to "Zalo Auto", "messA" to "Mess Auto").forEach { (w, ten) -> HangMenu(L, w, ten) } } } }
@Composable private fun NutLap(L: LapTop, l: String, on: Boolean, md: Modifier) { L.nhip; val o = L.nut[l]; val n = System.currentTimeMillis(); val lap = L.lap; val bat = l == "giu" && on && lap.optBoolean("giu") && o?.b != "loi"; val m = if (l == "tatMay") "#C0392B" else "#1B6B34"; val hinh = when (l) { "giu" -> HT.GIU; "ngu" -> HT.NGU; "wifiTat" -> HT.WIFI; else -> HT.TAT }; val mC = if (bat) "#FFFFFF" else m
    @Composable fun ruot(chu: String, nho: String = "", mn: String = mC) { Hinh(hinh, mau(mC), 25); Ct(chu, mC, 18, Modifier.padding(top = 4.dp), 600); if (nho.isNotEmpty()) Ct(nho, mn, 13, dongMax = 2, can = TextAlign.Center) }
    Column(md.height(104.dp).graphicsLayer { alpha = if (!on && o == null) .45f else 1f }.background(if (bat) doc2("#3FA455", "#1E7A34") else SolidColor(Color.White)).vienT(if (l == "tatMay") "#F0B8B0" else "#CFE3D4").then(if (o?.b == "hoi") Modifier else Modifier.bam(.98f, LENH[l]) { L.cham(l) }), Arrangement.Center, Alignment.CenterHorizontally) {
        when { o?.b == "hoi" -> Row(Modifier.fillMaxSize()) { Box(Modifier.weight(1f).fillMaxHeight().bam(1f, "HỦY") { L.huy(l) }, Alignment.Center) { Ct("HỦY", "#59636E", 17, dam = 600) }; Box(Modifier.weight(1f).fillMaxHeight().bam(1f, "OK") { L.ok(l) }.background(mau(m)), Alignment.Center) { Ct("OK", "#FFFFFF", 18, dam = 600) } }
            o?.b == "loi" -> { Hinh(hinh, mau(mC), 25); Ct(o.chu, "#C0392B", 13, Modifier.padding(6.dp, 5.dp), dongMax = 2, can = TextAlign.Center, dong = 17) }; o?.b == "xong" -> ruot(XONG[l]!!, "lúc ${gp(o.gio)}")
            l == "giu" -> if (o?.b == "gui") ruot("GIỮ", "đang gửi") else if (!bat) ruot("GIỮ") else { val tu = L.giuTu(); if (tu == 0L) ruot("GIỮ", "đang bật") else { val s = max(0, (n - tu) / 1000); ruot("%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60), "GIỮ") } }
            o != null -> { val c = if (o.den > 0) ((o.den - n) / 1000f).coerceIn(0f, 10f) else 10f; Box(Modifier.size(58.dp), Alignment.Center) { Canvas(Modifier.fillMaxSize()) { val d = 4.dp.toPx(); val r = Size(size.width - d, size.height - d); drawArc(mau(m).copy(alpha = .18f), 0f, 360f, false, Offset(d / 2, d / 2), r, style = Stroke(d)); drawArc(mau(m), -90f, 36f * c, false, Offset(d / 2, d / 2), r, style = Stroke(d)) }; Ct("${kotlin.math.ceil(c).toInt()}", m, 22, dam = 600) }; Ct(if (o.b == "gui" && o.den == 0L) "đang gửi" else LENH[l]!!, m, 13, Modifier.padding(top = 4.dp)) }
            else -> ruot(LENH[l]!!) } } }
@Composable private fun HangMenu(L: LapTop, w: String, ten: String) { L.nhip; val m = L.menu(w); val bat = m.optBoolean("bat"); val loi = L.menuLoi[w]?.first; val mo = L.coMenu(); val c = LocalContext.current
    Row(Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Ct(ten, "#1B6B34", 15, Modifier.weight(1f).padding(start = 4.dp), 600)
        Box(Modifier.size(46.dp, 28.dp).bam(1f, "Bật tắt $ten", mo) { L.batTat(w) }.background(mau(if (bat) "#2E9E4F" else "#C5CEC7")).padding(3.dp), if (bat) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.size(22.dp).background(Color.White)) }; Spacer(Modifier.width(10.dp))
        Row(Modifier.size(119.dp, 32.dp).background(mau(if (bat) "#FFFFFF" else "#F0F2F0")).vienT(if (loi != null) "#E58B86" else if (bat) "#A9CFB2" else "#D3D9D4"), Arrangement.Center, Alignment.CenterVertically) { if (loi != null) Ct(loi, "#C0392B", 13) else listOf("tu", "den").forEachIndexed { i, k -> val g = m.optString(k, ""); if (i == 1) Ct("–", if (bat) "#1F2328" else "#9BA49D", 15, dam = 600)
            Box(Modifier.size(52.dp, 32.dp).bam(1f, "$ten ${if (i == 0) "từ" else "đến"}", mo) { val x = runCatching { LocalTime.parse(g) }.getOrDefault(LocalTime.of(8, 0)); android.app.TimePickerDialog(c, android.R.style.Theme_DeviceDefault_Light_Dialog, { _, a, b -> L.datGio(w, k, "${p2(a)}:${p2(b)}") }, x.hour, x.minute, true).show() }, Alignment.Center) { Ct(g.ifEmpty { "--:--" }, if (bat) "#1F2328" else "#9BA49D", 15, dam = 600) } } } } }
