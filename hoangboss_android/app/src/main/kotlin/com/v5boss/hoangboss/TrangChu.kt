package com.v5boss.hoangboss

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import java.util.Calendar

enum class App(val ten: String, val hinh: Int, val nen: Color) {
    TCX("TCX", R.drawable.ic_tcx, mau("#F2F8F3")), REMIX("remiX", R.drawable.ic_remix, mau("#111013")),
    VIDEX("videX", R.drawable.ic_video, mau("#0E1210")), CAMERAX("cameraX", R.drawable.ic_camera, Color.Black)
}

private val THU = listOf("Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy")
fun p2(n: Int) = n.toString().padStart(2, '0')

/** Trang chủ Hoàng Boss: ảnh trái, giờ + ngày + 4 icon phải, nền đen (index.html của hoangboss.com) */
@Composable
fun TrangChu(luc: () -> Calendar = { Calendar.getInstance() }, mo: (App) -> Unit) {
    var d by remember { mutableStateOf(luc()) }
    LaunchedEffect(Unit) { while (true) { d = luc(); delay(1000) } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val W = maxWidth.value; val H = maxHeight.value; val rong = W >= 700
        val anh = if (rong) minOf(W * .44f, H * .76f, 560f) else minOf(W * .40f, H * .76f)
        val khe = if (rong) (W * .07f).coerceIn(40f, 110f) else W * .046f
        val gio = if (rong) minOf(W * .11f, H * .28f).coerceIn(72f, 136f) else minOf(W * .175f, H * .40f)
        val hang = if (rong) (H * .04f).coerceIn(16f, 36f) else 14f
        val ngay = (W * .034f).coerceIn(12f, 18f); val chu = (W * .027f).coerceIn(9f, 13f)
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(khe.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Image(painterResource(R.drawable.boss), "Hoàng Boss", Modifier.size(anh.dp).clip(CircleShape))
            Column(if (rong) Modifier.widthIn(max = 400.dp).weight(1f, false) else Modifier.weight(1f)) {
                Chu("${p2(d[Calendar.HOUR_OF_DAY])}:${p2(d[Calendar.MINUTE])}", Color.White, gio, Modifier.offset(x = (-gio * .05f).dp), dam = 200, dong = gio, so = true, cach = (-.03).em, tran = TextOverflow.Visible)
                Chu("${THU[d[Calendar.DAY_OF_WEEK] - 1]}, ${p2(d[Calendar.DAY_OF_MONTH])}/${p2(d[Calendar.MONTH] + 1)}/${d[Calendar.YEAR]}", mau("#B4B4B4"), ngay, Modifier.padding(top = if (rong) 10.dp else 6.dp).bam { d = luc() }, dam = 400, dong = ngay * 1.4f)
                Spacer(Modifier.height(hang.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(mau("#333333"))); Spacer(Modifier.height(if (rong) (H * .035f).coerceIn(14f, 28f).dp else 14.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(if (rong) 8.dp else (W * .02f).dp)) {
                    App.entries.forEach { a ->
                        Column(Modifier.weight(1f).bam(.92f, a.ten) { mo(a) }, Arrangement.spacedBy(if (rong) 8.dp else 5.dp), Alignment.CenterHorizontally) {
                            BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) { val c = minOf(maxWidth, 68.dp); Image(painterResource(a.hinh), null, Modifier.size(c).clip(RoundedCornerShape(c * .225f))) }
                            Chu(a.ten, Color.White, chu, dam = 400, dong = chu * 1.4f, tran = TextOverflow.Visible)
                        }
                    }
                }
            }
        }
    }
}
