@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.duo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.ui.common.DuoLogo
import cn.xfangfang.biliduo.ui.navigation.Screen
import cn.xfangfang.biliduo.ui.navigation.railItems
import kotlinx.coroutines.launch

private val RailBg: Color @Composable get() = DuoTheme.colors.run { if (isDark) surface2 else surface3 }
private val RailText: Color @Composable get() = DuoTheme.colors.secondary
private val RailPink: Color @Composable get() = DuoTheme.colors.pinkInk

/**
 * Remembers that the rail, not the destination page, owns focus after a
 * navigation. The destination may request focus on its first card while data
 * loads; [locked] makes the rail reclaim it until the user presses a key or
 * touches the page.
 */
@Stable
class DuoRailFocusState {
    var pendingRoute by mutableStateOf<String?>(null)
        private set
    var locked by mutableStateOf(false)
        private set
    var focusedRoute by mutableStateOf<String?>(null)
        private set

    val railHasFocus: Boolean get() = focusedRoute != null

    fun onItemFocus(route: String, focused: Boolean) {
        if (focused) {
            focusedRoute = route
        } else if (focusedRoute == route) {
            focusedRoute = null
        }
    }

    fun beginNavigation(route: String) {
        // Secondary pages (settings, history, ...) keep the rail visible but
        // have no selected rail item. Locking focus there used to leave the
        // gate stuck when the route was not in railItems.
        if (railItems.none { it.route == route }) {
            release()
            return
        }
        pendingRoute = route
        locked = true
        DuoPageFocusGate.railLocked = true
    }

    fun release() {
        locked = false
        pendingRoute = null
        DuoPageFocusGate.railLocked = false
    }

    fun reset() {
        release()
        focusedRoute = null
    }

    internal fun consume(route: String) {
        if (pendingRoute == route) pendingRoute = null
    }
}

@Composable
fun rememberDuoRailFocusState(): DuoRailFocusState = remember { DuoRailFocusState() }

@Composable
fun DuoRail(
    currentRoute: String?,
    focusState: DuoRailFocusState,
    onNavigate: (Screen) -> Unit,
    onToggleTheme: () -> Unit,
    showUpdateBadge: Boolean = false,
    onUpdateClick: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val itemFocuses = remember(railItems.size) { List(railItems.size) { FocusRequester() } }
    val themeFocus = remember { FocusRequester() }
    val updateFocus = remember { FocusRequester() }

    DisposableEffect(focusState) {
        onDispose { focusState.reset() }
    }

    LaunchedEffect(currentRoute, focusState.pendingRoute, focusState.locked) {
        val pending = focusState.pendingRoute ?: return@LaunchedEffect
        if (!focusState.locked || pending != currentRoute) return@LaunchedEffect
        val index = railItems.indexOfFirst { it.route == currentRoute }
        if (index < 0) {
            // Route left the rail; never keep the lock/pending marker stuck.
            focusState.consume(pending)
            focusState.release()
            return@LaunchedEffect
        }
        // Let NavHost compose the destination first, then take focus back from
        // any initial-content request. Frame-based instead of an arbitrary
        // 16ms sleep keeps the ring immediate on fast devices.
        withFrameNanos { }
        if (focusState.locked && focusState.pendingRoute == pending) {
            if (runCatching { itemFocuses[index].requestFocus() }.isFailure) {
                withFrameNanos { }
                runCatching { itemFocuses[index].requestFocus() }
            }
            focusState.consume(pending)
        }
    }

    Column(
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(RailBg)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DuoLogo(
            modifier = Modifier.padding(bottom = 10.dp),
            size = 40.dp,
        )
        railItems.forEachIndexed { index, screen ->
            val selected = currentRoute == screen.route
            val pressSource = remember { MutableInteractionSource() }
            val itemColor by animateColorAsState(
                targetValue = if (selected) RailPink else RailText,
                animationSpec = tween(DuoMotion.STATE_MS),
                label = "railItemColor",
            )
            val itemBg by animateColorAsState(
                targetValue = when {
                    !selected -> Color.Transparent
                    DuoTheme.colors.isDark -> DuoTheme.colors.selectionFill
                    else -> DuoTheme.colors.surface1
                },
                animationSpec = tween(DuoMotion.STATE_MS),
                label = "railItemBg",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .focusRequester(itemFocuses[index])
                    .focusProperties {
                        if (index == railItems.lastIndex) down = themeFocus
                    }
                    .onFocusChanged { focus ->
                        focusState.onItemFocus(screen.route, focus.isFocused)
                        if (!focus.isFocused && selected && focusState.locked) {
                            scope.launch {
                                // Reclaim in the same frame instead of waiting:
                                // a delayed reclaim leaves the old rail item
                                // highlighted after the destination is shown.
                                if (focusState.locked && currentRoute == screen.route) {
                                    runCatching { itemFocuses[index].requestFocus() }
                                }
                            }
                        }
                    }
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .duoPressEffect(pressSource)
                    .clip(RoundedCornerShape(8.dp))
                    .background(itemBg)
                    .duoClickable(enabled = true, interactionSource = pressSource) {
                        // Touch/click does not move focus on its own. Focus the
                        // tapped rail item first so the ring never lags on the
                        // previously selected item while the page transitions.
                        runCatching { itemFocuses[index].requestFocus() }
                        focusState.beginNavigation(screen.route)
                        onNavigate(screen)
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = screen.icon,
                    contentDescription = screen.label,
                    tint = itemColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = screen.label,
                    color = itemColor,
                    fontSize = 9.sp,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .focusRequester(themeFocus)
                .focusProperties {
                    up = itemFocuses.lastOrNull() ?: FocusRequester.Cancel
                    down = if (showUpdateBadge) updateFocus else FocusRequester.Cancel
                }
                .duoFocusRing(RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .duoClickable(onClick = onToggleTheme)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val dark = DuoTheme.colors.isDark
            Icon(
                imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (dark) "切换浅色模式" else "切换深色模式",
                tint = DuoTheme.colors.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (dark) "浅色" else "深色",
                color = DuoTheme.colors.secondary,
                fontSize = 9.sp,
            )
        }
        if (showUpdateBadge) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(24.dp)
                    .focusRequester(updateFocus)
                    .focusProperties {
                        up = themeFocus
                        down = FocusRequester.Cancel
                    }
                    .duoFocusRing(RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(DuoTheme.colors.pinkInk)
                    .duoClickable(onClick = onUpdateClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "有新版本",
                    color = Color.White,
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
