package com.v5boss.hoangboss

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge(); KhungNho.vao = ::vaoKhungNho; mo(intent)
        setContent { Goc() }
    }

    /** Video chạy trong khung nhỏ nổi trên app khác */
    private fun vaoKhungNho(): Boolean { val e = Phat.PHIM; if (e.dang == null || !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        return runCatching { KhungNho.bat = true; enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational((e.tiLe.coerceIn(.42f, 2.38f) * 1000).toInt(), 1000)).build()) }.getOrDefault(false).also { if (!it) KhungNho.bat = false } }
    override fun onUserLeaveHint() { super.onUserLeaveHint(); if (dang == App.VIDEX && Phat.PHIM.chay && !roiDeChon) vaoKhungNho() }
    override fun onPictureInPictureModeChanged(b: Boolean, c: Configuration) { super.onPictureInPictureModeChanged(b, c); KhungNho.bat = b; if (!b && lifecycle.currentState == Lifecycle.State.CREATED) Phat.PHIM.nghi() }
    private var roiDeChon = false
    @Deprecated("") override fun startActivityForResult(i: Intent, m: Int, o: Bundle?) { roiDeChon = true; @Suppress("DEPRECATION") super.startActivityForResult(i, m, o) }
    override fun startActivity(i: Intent, o: Bundle?) { roiDeChon = true; super.startActivity(i, o) }
    override fun onResume() { super.onResume(); roiDeChon = false }
    private var dang by mutableStateOf<App?>(null)
    private fun mo(i: Intent?) { i?.getStringExtra("app")?.let { t -> App.entries.firstOrNull { it.name == t } }?.let { dang = it }; i?.getStringExtra("hen")?.let { Tcx.lay(this).toiHen = it } }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); mo(i) }

    @Composable
    private fun Goc() {
        var toi by remember { mutableStateOf<App?>(null) }; var che by remember { mutableStateOf(false) }; var nen by remember { mutableStateOf(Color.Black) }
        val mo by animateFloatAsState(if (che) 1f else 0f, tween(if (che) 210 else 300), label = "che")
        fun di(a: App?) { if (!che) { nen = a?.nen ?: Color.Black; toi = a; che = true } }
        LaunchedEffect(che) { if (che) { delay(230); dang = toi; WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = toi == App.TCX; isAppearanceLightNavigationBars = toi == App.TCX }; delay(40); che = false } }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when (dang) { null -> TrangChu { di(it) }; App.CAMERAX -> ManMayAnh { di(null) }; App.REMIX -> ManPhat(Phat.NHAC) { di(null) }; App.VIDEX -> ManPhat(Phat.PHIM) { di(null) }; else -> ManTcx { di(null) } }
            if (mo > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = mo }.background(nen))
        }
    }
}
