package com.edgemind.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.edgemind.BuildConfig
import com.edgemind.ui.components.EMIcons
import com.edgemind.ui.components.EMTabBar
import com.edgemind.ui.components.TabItem
import com.edgemind.ui.screens.AssistantScreen
import com.edgemind.ui.screens.ModelsScreen
import com.edgemind.ui.screens.SettingsScreen
import com.edgemind.ui.screens.WriteScreen
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EdgeMindTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // transparent system bars; icon color follows light/dark automatically
        setContent {
            EdgeMindTheme {
                var gallery by rememberSaveable { mutableStateOf(BuildConfig.DEBUG && intent.getBooleanExtra("gallery", false)) }
                if (gallery) GalleryScreen() else App(intent.getIntExtra("tab", 0)) { gallery = true }
            }
        }
    }

    @Composable
    private fun App(startTab: Int, openGallery: () -> Unit) {
        var tab by rememberSaveable { mutableIntStateOf(startTab) }
        val haze = remember { HazeState() }
        val tabs = listOf(
            TabItem("Write", EMIcons.Write), TabItem("Assistant", EMIcons.Bell),
            TabItem("Models", EMIcons.Cube), TabItem("Settings", EMIcons.Sliders),
        )
        Box(Modifier.fillMaxSize().background(EM.colors.bg)) {
            // Quiet iOS-like tab change: fade with a hint of scale, no sliding.
            AnimatedContent(tab, Modifier.fillMaxSize().hazeSource(haze), label = "tab", transitionSpec = {
                (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(260), initialScale = 0.985f)) togetherWith fadeOut(tween(120))
            }) { t ->
                when (t) {
                    0 -> WriteScreen()
                    1 -> AssistantScreen()
                    2 -> ModelsScreen()
                    else -> SettingsScreen(openGallery)
                }
            }
            EMTabBar(tabs, tab, { tab = it }, haze, Modifier.align(Alignment.BottomCenter))
        }
    }
}
