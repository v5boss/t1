package com.v5boss.hoangboss

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class UngDung : Application() {
    override fun onCreate() { super.onCreate(); ctx = this }
    companion object { lateinit var ctx: Context; val cai: SharedPreferences get() = ctx.getSharedPreferences("boss", 0) }
}

val Archivo = FontFamily(Font(R.font.archivo_500, FontWeight.W500), Font(R.font.archivo_700, FontWeight.W700), Font(R.font.archivo_900, FontWeight.W900))

fun mau(s: String): Color { val h = s.removePrefix("#"); val n = h.toLong(16)
    return if (h.length == 8) Color(((n and 0xff) shl 24 or (n shr 8)).toInt()) else Color((0xff000000 or n).toInt()) }   // RRGGBB hoặc RRGGBBAA như CSS

/** Chữ một kiểu gọi gọn, không giãn hàng thừa như CSS line-height. Cỡ chữ theo dp để khung không vỡ khi máy phóng chữ. */
@Composable
fun Chu(chu: String, mau: Color, co: Number, m: Modifier = Modifier, dam: Int = 500, font: FontFamily? = null, dong: Number? = null, can: TextAlign = TextAlign.Start, dongMax: Int = 1, so: Boolean = false, cach: TextUnit = TextUnit.Unspecified, tran: TextOverflow = TextOverflow.Ellipsis) {
    BasicText(chu, m, kieu(mau, co, dam, font, dong, can, so, cach), overflow = tran, maxLines = dongMax, softWrap = dongMax > 1)
}

@Composable
fun kieu(mau: Color, co: Number, dam: Int = 500, font: FontFamily? = null, dong: Number? = null, can: TextAlign = TextAlign.Start, so: Boolean = false, cach: TextUnit = TextUnit.Unspecified): TextStyle {
    val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale
    return TextStyle(color = mau, fontSize = (co.toFloat() / fs).sp, fontWeight = FontWeight(dam), fontFamily = font ?: FontFamily.Default, lineHeight = if (dong == null) TextUnit.Unspecified else (dong.toFloat() / fs).sp,
        textAlign = can, fontFeatureSettings = if (so) "tnum" else null, letterSpacing = cach,
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))
}

/** Bấm không loé nền. co = thu nhỏ khi đè, như :active{transform:scale} */
fun Modifier.bam(co: Float = 1f, ten: String? = null, bat: Boolean = true, giu: (() -> Unit)? = null, lam: () -> Unit): Modifier = composed {
    var de by remember { mutableStateOf(false) }
    val l by rememberUpdatedState(lam); val g by rememberUpdatedState(giu)
    scale(if (de && bat) co else 1f).semantics { role = Role.Button; if (ten != null) contentDescription = ten; onClick { l(); true } }
        .pointerInput(bat, giu != null) {
            if (bat) detectTapGestures(onPress = { de = true; tryAwaitRelease(); de = false }, onLongPress = if (g != null) { _ -> g?.invoke() } else null, onTap = { l() })
        }
}

/** Biết đang bị đè để đổi nền, không giành cú bấm */
fun Modifier.dangDe(doi: (Boolean) -> Unit) = pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false); doi(true); waitForUpOrCancellation(); doi(false) } }

/** Quầng sáng quanh khung bo góc (box-shadow 0 dy blur) */
fun Modifier.quang(mau: Color, bo: Dp, mo: Dp, dy: Dp = 0.dp, nen: Color = Color.Black) = drawBehind {
    drawIntoCanvas { c ->
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = nen.toArgb(); setShadowLayer(mo.toPx() / 1.6f, 0f, dy.toPx(), mau.toArgb()) }
        val r = bo.toPx().coerceAtMost(size.minDimension / 2); c.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, p)
    }
}

/** Một nét trong hình SVG: d = đường, net > 0 thì vẽ viền, do = tô */
class Net(d: String, val net: Float = 0f, val to: Boolean = net == 0f, val mau: Color? = null) { val p: Path = PathParser().parsePathString(d).toPath() }
fun tron(x: Number, y: Number, r: Number): String { val a = x.toFloat(); val b = y.toFloat(); val c = r.toFloat(); return "M${a - c} ${b}a$c $c 0 1 0 ${2 * c} 0a$c $c 0 1 0 ${-2 * c} 0z" }
fun khung(x: Number, y: Number, w: Number, h: Number, r: Number): String { val a = x.toFloat(); val b = y.toFloat(); val W = w.toFloat() - 2 * r.toFloat(); val H = h.toFloat() - 2 * r.toFloat(); val c = r.toFloat()
    return "M${a + c} ${b}h${W}a$c $c 0 0 1 $c ${c}v${H}a$c $c 0 0 1 ${-c} ${c}h${-W}a$c $c 0 0 1 ${-c} ${-c}v${-H}a$c $c 0 0 1 $c ${-c}z" }

@Composable
fun Hinh(net: List<Net>, mau: Color, co: Number, m: Modifier = Modifier, khung: Float = 24f) {
    Canvas(m.size(co.toFloat().dp)) {
        val k = size.width / khung
        withTransform({ scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) {
            net.forEach { n -> val c = n.mau ?: mau; if (n.to) drawPath(n.p, c, style = Fill); if (n.net > 0) drawPath(n.p, c, style = Stroke(n.net, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

object H {
    val NGUON = listOf(Net("M12 3v9M6.6 6.6a7.6 7.6 0 1 0 10.8 0", 2.4f))
    val NGUON2 = listOf(Net("M12 3v8", 2.2f), Net("M6.3 6.6a8 8 0 1 0 11.4 0", 2.2f))
    val SAU = listOf(Net("M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"))
    val THUMUC = listOf(Net("M10 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-8l-2-2Z"))
    const val SAO_D = "M12 17.3 18.2 21l-1.6-7L22 9.2l-7.2-.6L12 2 9.2 8.6 2 9.2 7.4 14l-1.6 7z"
    val SAO = listOf(Net(SAO_D)); val SAO_RONG = listOf(Net(SAO_D, 1.8f))
    val RAC = listOf(Net("M9 3h6l1 2h4v2H4V5h4l1-2Zm-3 6h12l-1 12H7L6 9Zm4 2v8h1.5v-8H10Zm2.5 0v8H14v-8h-1.5Z"))
    val RACSAU = listOf(Net("M4 5h16v3H4V5Zm1 4h14l-1 11H6L5 9Zm4.6 2.6L8.5 12.7l2.3 2.3-2.3 2.3 1.1 1.1 2.3-2.3 2.3 2.3 1.1-1.1-2.3-2.3 2.3-2.3-1.1-1.1-2.3 2.3-2.3-2.3Z"))
    val BUT = listOf(Net("M3 17.3V21h3.7L17.8 9.9l-3.7-3.7L3 17.3Zm17.7-10.2a1 1 0 0 0 0-1.4l-2.4-2.4a1 1 0 0 0-1.4 0l-1.8 1.8 3.7 3.7 1.9-1.7Z"))
    val DAU = listOf(Net("M9 16.2 4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z"))
    val PHAT = listOf(Net("M8 5v14l11-7z")); val DUNG = listOf(Net("M6 5h4v14H6zm8 0h4v14h-4z"))
    val ALBUM = listOf(Net(khung(3, 4, 18, 16, 4), 1.9f), Net(tron(8.6, 9.4, 1.7), 1.9f), Net("M4 17l4.8-4.4 3.4 3 3.6-3.8L21 16.5", 1.9f))
    val MOTTM = listOf(Net("M3 8a3 3 0 0 1 3-3h3.2l2.3 2.4H18a3 3 0 0 1 3 3V16a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3z", 1.9f), Net("M10.4 10.8l4 2.4-4 2.4z", 1f, true))
    private const val GOC = "M4 8V6.5A2.5 2.5 0 0 1 6.5 4H8M16 4h1.5A2.5 2.5 0 0 1 20 6.5V8M20 16v1.5a2.5 2.5 0 0 1-2.5 2.5H16M8 20H6.5A2.5 2.5 0 0 1 4 17.5V16"
    val QUETNHAC = listOf(Net(GOC, 1.9f), Net("M10.2 15V9l4.8-1v5.8", 1.9f), Net(tron(8.9, 15, 1.4), 1f, true), Net(tron(13.7, 13.8, 1.4), 1f, true))
    val QUETHINH = listOf(Net(GOC, 1.9f), Net("M9.8 8.8l5.4 3.2-5.4 3.2z", 1f, true))
    val MUITEN = listOf(Net("M9 5l7 7-7 7", 2.2f)); val LUI = listOf(Net("M15 5l-7 7 7 7", 2.4f))
    val LOA = listOf(Net("M4 9.5v5h3.5L12 18.5v-13L7.5 9.5z", 2f, true), Net("M15.5 9a4.2 4.2 0 0 1 0 6M18.2 6.3a8 8 0 0 1 0 11.4", 2f))
    val SANG = listOf(Net(tron(12, 12, 4), 2f, true), Net("M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4", 2f))
    val VIDEO = listOf(Net("M4 5h11a2 2 0 0 1 2 2v2.5l4-2.5v10l-4-2.5V17a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z"))
    val PIP = listOf(Net("M19 7h-8v6h8V7Zm2-4H3a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h18a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2Zm0 16H3V5h18v14Z"))
    val NGANG = listOf(Net("M7 14H5v5h5v-2H7v-3Zm-2-4h2V7h3V5H5v5Zm12 7h-3v2h5v-5h-2v3ZM14 5v2h3v3h2V5h-5Z"))
    val DONG = listOf(Net("M5 5l14 14M19 5L5 19", 3f))
    val BANHRANG = listOf(Net(tron(12, 12, 3), 2f), Net("M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z", 2f))
    val LATCAM = listOf(Net("M20 7h-3l-2-3H9L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2z", 2f), Net("M9 13.5a3 3 0 0 1 5.1-2.1M15 12.5a3 3 0 0 1-5.1 2.1", 2f), Net("M14.5 9.5v2h-2M9.5 15.5v-2h2", 2f))
    val NHA = listOf(Net("M4 11l8-7 8 7v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 19z", 2f))
    val CHUPLAI = listOf(Net("M2.2 9.6A10 10 0 0 1 20.8 7.3M21.6 2.9l-.5 4.7-4.7-.6M21.8 14.4A10 10 0 0 1 3.2 16.7M2.4 21.1l.5-4.7 4.7.6", 1.9f), Net("M15.9 9.6h-1.2l-.9-1.3h-3.6l-.9 1.3H8.1a1.2 1.2 0 0 0-1.2 1.2v4a1.2 1.2 0 0 0 1.2 1.2h7.8a1.2 1.2 0 0 0 1.2-1.2v-4a1.2 1.2 0 0 0-1.2-1.2z", 1.5f), Net(tron(12, 12.7, 1.6), 1.5f))
    val CHEP = listOf(Net(khung(9, 9, 12, 12, 2.5), 1.9f), Net("M5.5 15H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v.5", 1.9f))
    val XONG = listOf(Net("M4.5 12.5l5 5 10-11", 2.6f))
    val LUU = listOf(Net("M5 3h11l5 5v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", 1.9f), Net("M7 3v5h8V3M7 21v-7h10v7", 1.9f))
}
