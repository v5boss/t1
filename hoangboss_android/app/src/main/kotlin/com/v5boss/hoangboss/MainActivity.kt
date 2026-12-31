package com.v5boss.hoangboss

import android.os.Bundle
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
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        setContent { Goc() }
    }

    @Composable
    private fun Goc() {
        var dang by remember { mutableStateOf<App?>(null) }; var toi by remember { mutableStateOf<App?>(null) }; var che by remember { mutableStateOf(false) }; var nen by remember { mutableStateOf(Color.Black) }
        val mo by animateFloatAsState(if (che) 1f else 0f, tween(if (che) 210 else 300), label = "che")
        fun di(a: App?) { if (!che) { nen = a?.nen ?: Color.Black; toi = a; che = true } }
        LaunchedEffect(che) { if (che) { delay(230); dang = toi; WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = toi == App.TCX; isAppearanceLightNavigationBars = toi == App.TCX }; delay(40); che = false } }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when (dang) { null -> TrangChu { di(it) }; App.CAMERAX -> ManMayAnh { di(null) }; else -> BackHandler { di(null) } }
            if (mo > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = mo }.background(nen))
        }
    }
}
