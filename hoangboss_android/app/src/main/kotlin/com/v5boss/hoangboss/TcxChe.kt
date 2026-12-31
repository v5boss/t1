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
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer

/** mật khẩu màn che: chỉ giữ bản băm có muối trên máy này, không lên web · cách băm như TCX.app */
object KhoaChe {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    fun bam(muoi: String, chu: String): String { val g = (muoi + "|" + Normalizer.normalize(chu, Normalizer.Form.NFC)).toByteArray(); val d = MessageDigest.getInstance("SHA-256"); var x = d.digest(g); repeat(5000) { d.update(x); x = d.digest(g) }; return hex(x) }
    fun co(t: Tcx) = !t.cai.getString("cheMk", "").isNullOrEmpty()
    fun dung(t: Tcx, chu: String): Boolean { val k = (t.cai.getString("cheMk", "") ?: "").split(":"); return k.size == 2 && bam(k[0], chu) == k[1] }
    fun luu(t: Tcx, chu: String) { if (chu.isEmpty()) t.cai.edit().remove("cheMk").apply() else { val m = hex(ByteArray(12).also { SecureRandom().nextBytes(it) }); t.cai.edit().putString("cheMk", m + ":" + bam(m, chu)).apply() } }
}
private val THUMUC = listOf(Net("M3 3h5l1.5 2H13a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z")); private val GHIM = listOf(Net("M8 1a5 5 0 0 0-5 5c0 3.6 5 9 5 9s5-5.4 5-9a5 5 0 0 0-5-5z"), Net(tron(8, 6, 1.8), mau = Color.White))
/** màn che dữ liệu: trượt từ trên xuống phủ kín, giữa là thẻ Facebook · chưa cài mật khẩu thì chạm là mở, có mật khẩu thì gõ đúng mới mở */
@Composable fun CheMan(p: Trang) { val t = p.t; val y by animateFloatAsState(if (t.che) 0f else -1.05f, tween(600, easing = CubicBezierEasing(.22f, .8f, .24f, 1f)), label = "che"); if (y <= -1.04f) return
    var o by remember(t.che) { mutableStateOf<Offset?>(null) }; var mk by remember(t.che) { mutableStateOf("") }; val lac = remember { Animatable(0f) }; val sc = rememberCoroutineScope(); fun mo() { t.che = false; t.luuCai() }
    BackHandler(t.che) { o = null; mk = "" }
    Box(Modifier.fillMaxSize().graphicsLayer { translationY = y * size.height }.background(doc2("#E9EAEC", "#8E9196")).pointerInput(Unit) { detectTapGestures { q -> if (!KhoaChe.co(t)) mo() else { mk = ""; o = Offset(q.x / p.matDo, q.y / p.matDo) } } }) {
        val k = min(1f, min((p.W - 32) / 476f, (p.H - 32) / 400f)); val f = androidx.compose.ui.text.font.FontFamily.SansSerif
        CompositionLocalProvider(LocalDensity provides Density(p.matDo * k, 1f)) { Column(Modifier.align(Alignment.Center).width(476.dp).quang(mau("#00000066"), 12.dp, 34.dp, 10.dp, Color.White).background(Color.White, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))) {
            Row(Modifier.padding(16.dp, 8.dp)) { Chu("https://", mau("#5F6368"), 14, font = f, dam = 400); Chu("www.facebook.com", mau("#080809"), 14, font = f, dam = 400); Chu("/hoangboss0", mau("#5F6368"), 14, font = f, dam = 400) }; Image(painterResource(R.drawable.man_bia), null, Modifier.fillMaxWidth(), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
            Box(Modifier.fillMaxWidth().padding(bottom = 18.dp)) { Column(Modifier.padding(start = 146.dp, top = 14.dp, end = 10.dp), Arrangement.spacedBy(1.dp)) { val d = mau("#080809"); Chu("Hoàng Boss", d, 25, dam = 700, font = f, dong = 30); Chu("293 người theo dõi · 9 đang theo dõi", d, 13.5, dam = 600, font = f, dong = 19); Chu("TÀI CHÍNH CÁ NHÂN", d, 13.5, dam = 400, font = f, dong = 19); Chu("0961.390.340", d, 13.5, dam = 400, font = f, dong = 19); Row(verticalAlignment = Alignment.CenterVertically) { Hinh(THUMUC, d, 13.5, khung = 16f); Chu(" Người sáng tạo nội dung số · ", d, 13.5, dam = 600, font = f); Hinh(GHIM, d, 13.5, khung = 16f); Chu(" Hóc Môn", d, 13.5, dam = 600, font = f) } }
                Box(Modifier.offset(16.dp, (-6).dp).size(116.dp).background(Color.White, CircleShape).padding(6.dp)) { Image(painterResource(R.drawable.man_anh), null, Modifier.fillMaxSize().clip(CircleShape)) }; Box(Modifier.offset(20.dp, (-34).dp).height(33.dp).quang(mau("#00000033"), 17.dp, 8.dp, 1.dp, Color.White).background(Color.White, CircleShape).padding(horizontal = 12.dp), Alignment.Center) { Chu("TÀI CHÍNH $", mau("#080809"), 11, dam = 400, font = f) } } } }
        o?.let { q -> val w = 140f; val h = 38f; val len = p.H - p.ban; val yy = if (q.y + 12 + h + 10 > len) min(q.y - h - 12, len - h - 10) else q.y + 12
            Box(Modifier.offset(((q.x - w / 2).coerceIn(10f, p.W - w - 10) + lac.value).dp, max(10f, yy).dp).size(w.dp, h.dp).quang(Color.White.copy(alpha = .8f), 10.dp, 14.dp).background(mau("#0C0D0F"), RoundedCornerShape(10.dp)).vienT("#FFFFFF", 1.5f, 10f).padding(horizontal = 10.dp), Alignment.Center) {
                OGo(mk, Modifier.fillMaxWidth(), "#FFFFFF", 16, can = TextAlign.Center, kin = true, max = 40, goiY = "Mật khẩu", vaoLuon = true, tro = "#FFFFFF", xong = { if (mk.isNotEmpty() && !KhoaChe.dung(t, mk)) { mk = ""; sc.launch { for (x in listOf(-5f, 5f, -4f, 4f, 0f)) lac.animateTo(x, tween(55)) } } }) { v -> mk = v; if (KhoaChe.dung(t, v)) mo() } } } } }

/** giữ nút ổ khoá: cài, sửa, bỏ mật khẩu */
@Composable fun KhoaMk(p: Trang) { val t = p.t; val co = remember { KhoaChe.co(t) }; var cu by remember { mutableStateOf("") }; var a by remember { mutableStateOf("") }; var b by remember { mutableStateOf("") }; var sai by remember { mutableStateOf("") }
    Column(Modifier.width(236.dp).quang(mau("#1D3A2438"), 0.dp, 26.dp, 10.dp, Color.White).background(Color.White).vien1("#B9CABC").padding(10.dp), Arrangement.spacedBy(7.dp)) { Ct(if (co) "Sửa mật khẩu" else "Cài mật khẩu", "#1F2923", 13)
        @Composable fun o(v: String, goi: String, vao: Boolean, doi: (String) -> Unit) { Box(Modifier.fillMaxWidth().height(34.dp).background(mau("#F0F5F0")).padding(horizontal = 8.dp), Alignment.CenterStart) { OGo(v, Modifier.fillMaxWidth(), "#1F2923", 15, kin = true, max = 40, goiY = goi, vaoLuon = vao) { sai = ""; doi(it) } } }
        if (co) o(cu, "Mật khẩu cũ", true) { cu = it }; o(a, "Mật khẩu mới", !co) { a = it }; o(b, "Nhập lại", false) { b = it }; if (sai.isNotEmpty()) Ct(sai, "#C2362F", 12.5)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { NutH("Lưu", "c", Modifier.weight(1f), co = 14) { if (co && !KhoaChe.dung(t, cu)) sai = "Mật khẩu cũ chưa đúng" else if (a.isEmpty()) sai = "Chưa gõ mật khẩu mới" else if (a != b) sai = "Hai lần gõ không giống nhau" else { KhoaChe.luu(t, a); t.tat() } }; if (co) NutH("Bỏ", "dd", Modifier.weight(1f), co = 14) { if (!KhoaChe.dung(t, cu)) sai = "Mật khẩu cũ chưa đúng" else { KhoaChe.luu(t, ""); t.tat() } }; NutH("Huỷ", "", Modifier.weight(1f), co = 14) { t.tat() } } } }
