package com.edgemind.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMMotion
import com.edgemind.ui.theme.EMShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

data class TabItem(val label: String, val icon: ImageVector)

/** Floating frosted-glass tab bar. Content behind it must use Modifier.hazeSource(state). */
@Composable
fun EMTabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, haze: HazeState, modifier: Modifier = Modifier) {
    val c = EM.colors
    val glass = HazeStyle(
        backgroundColor = c.bg,
        tint = HazeTint(c.surface.copy(alpha = if (c.isDark) 0.62f else 0.72f)),
        blurRadius = 24.dp,
        noiseFactor = 0.04f,
    )
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().height(64.dp)
            .shadow(if (c.isDark) 0.dp else 16.dp, EMShapes.pill, ambientColor = c.label.copy(alpha = 0.12f))
            .clip(EMShapes.pill)
            .hazeEffect(haze, glass)
            .border(0.5.dp, c.separator, EMShapes.pill)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, item ->
            val active = i == selected
            val fg by animateColorAsState(if (active) c.accentInk else c.label2, EMMotion.gentle(), label = "tabfg")
            val bg by animateColorAsState(if (active) c.accent.copy(alpha = if (c.isDark) 0.16f else 0.10f) else c.accent.copy(alpha = 0f), EMMotion.gentle(), label = "tabbg")
            val lift by animateDpAsState(if (active) 0.dp else 1.dp, EMMotion.spring(), label = "lift")
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(EMShapes.pill).background(bg)
                    // offset, not padding: the spring overshoots below 0dp, and negative padding crashed the app (v0.1.0).
                    .tappable(role = Role.Tab) { onSelect(i) }.offset(y = lift),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(item.icon, item.label, Modifier.size(22.dp), tint = fg)
                Text(item.label, style = EM.type.caption, color = fg)
            }
        }
    }
}
