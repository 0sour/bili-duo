@file:OptIn(ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.local.SingleScreenHost
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import kotlinx.coroutines.flow.first
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoPageFocusGate
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.restoreDuoPageFocusLater
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPersonUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ProfileBg: Color @Composable get() = DuoTheme.colors.bg
private val ProfileSurface: Color @Composable get() = DuoTheme.colors.surface1
private val ProfileSurface2: Color @Composable get() = DuoTheme.colors.surface2
private val ProfileText: Color @Composable get() = DuoTheme.colors.text
private val ProfileSecondary: Color @Composable get() = DuoTheme.colors.secondary
private val ProfileTertiary: Color @Composable get() = DuoTheme.colors.tertiary
private val ProfilePink: Color @Composable get() = DuoTheme.colors.pinkInk
private val ProfileOnPink: Color @Composable get() = DuoTheme.colors.onPink
private val ProfileOutline: Color @Composable get() = DuoTheme.colors.outline
private val ProfileError: Color @Composable get() = DuoTheme.colors.error

@Composable
fun ProfileScreen(
    onLoginClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onWatchLaterClick: () -> Unit = {},
    onMessagesClick: () -> Unit = {},
    onPrivateMessagesClick: () -> Unit = {},
    onMyFollowsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onFollowingClick: () -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    messageUnread: Int = 0,
    onTopPerson: (TopPersonUi) -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    session: DuoSessionViewModel? = null,
    displaySwapped: Boolean = false,
    displaySwapAvailable: Boolean = false,
    onToggleDisplaySwap: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by profileStateWithLifecycleEvents(viewModel)
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    val menuFocuses = remember { List(9) { FocusRequester() } }
    // Returning from a secondary page (history/messages/...) should put the
    // ring back on the entry that opened it, not on 观看历史.
    var lastMenuIndex by rememberSaveable { mutableStateOf(-1) }
    // While the return-to-Profile focus restore is in flight, the default
    // first-row focus must not paint a ring on 观看历史; otherwise the user
    // sees the ring jump 观看历史 → the entry they actually opened.
    var focusRestorePending by remember { mutableStateOf(lastMenuIndex >= 0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val swapFocus = remember { FocusRequester() }
    val singleModeFocus = remember { FocusRequester() }
    val singleHostFocus = remember { FocusRequester() }
    val logoutFocus = remember { FocusRequester() }
    val menuScroll = rememberScrollState()
    val menuScope = rememberCoroutineScope()
    var restoreLogoutFocus by remember { mutableStateOf(false) }
    // The preview always lives on the video screen; the lists and forms live
    // on the control screen. Both swap together with the layout.
    val videoScreen = if (displaySwapped) "下屏" else "上屏"
    val controlScreen = if (displaySwapped) "上屏" else "下屏"
    val context = LocalContext.current
    fun bringAppToFront() {
        context.getSystemService(android.app.ActivityManager::class.java)
            ?.appTasks
            ?.firstOrNull()
            ?.moveToFront()
    }

    RegisterDuoPrimaryFocus("profile_primary", menuFocuses[0])

    LaunchedEffect(Unit) {
        val index = lastMenuIndex
        if (index in menuFocuses.indices) {
            // Saveable state survives the trip to a secondary page; the rail
            // lock still wins when the user returns through the rail.
            // NavHost focuses the first focusable of the entering destination
            // while the pop transition runs; non-target rows are `canFocus =
            // false` until this restore lands so 观看历史 never takes focus or
            // scrolls the menu back to the top.
            lifecycleOwner.lifecycle.currentStateFlow.first {
                it == Lifecycle.State.STARTED || it == Lifecycle.State.RESUMED
            }
            if (DuoPageFocusGate.railLocked) {
                focusRestorePending = false
                return@LaunchedEffect
            }
            val epoch = DuoFocusController.interactionEpoch()
            val target = menuFocuses[index]
            if (!requestDuoFocusWhenReady(target, epoch, maxFrames = 4)) {
                lifecycleOwner.lifecycle.currentStateFlow.first {
                    it == Lifecycle.State.RESUMED
                }
                if (!DuoPageFocusGate.railLocked) {
                    requestDuoFocusWhenReady(target, epoch, maxFrames = 4)
                }
            }
            // Never leave every row unfocusable if the opener disappeared or
            // the rail took over during the transition.
            focusRestorePending = false
        }
    }

    LaunchedEffect(
        state.isLoggedIn,
        state.uname,
        state.face,
        state.mid,
        state.level,
        state.isVip,
        displaySwapped,
    ) {
        if (state.isLoggedIn) {
            onTopPerson(
                TopPersonUi(
                    eyebrow = "PROFILE / 我的",
                    name = state.uname.ifBlank { "哔哩哔哩用户" },
                    subtitle = buildString {
                        append("UID ${state.mid}")
                        if (state.level > 0) append(" · Lv${state.level}")
                        if (state.isVip) append(" · 大会员")
                    },
                    description = if (state.error != null) {
                        "资料刷新失败，稍后重试。"
                    } else {
                        "账号已登录。观看历史、收藏与关注会在${controlScreen}同步展示。"
                    },
                    badge = if (state.isVip) "大会员" else "已登录",
                    avatarUrl = state.face,
                    glyph = TopGlyph.PERSON,
                )
            )
        } else if (!state.isLoading) {
            onTopAmbient(
                TopAmbientUi(
                    eyebrow = "PROFILE / 我的",
                    title = "登录后，\n${videoScreen}就是你的主页。",
                    subtitle = "头像、昵称、等级与观看数据会显示在这里；二维码、验证码和密码表单都在${controlScreen}操作。",
                    glyph = TopGlyph.LOGIN,
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        // Only the first visit defaults to 观看历史. When returning from a
        // secondary page the restore effect owns focus; an unconditional
        // request here used to bounce the ring back to the first row.
        if (lastMenuIndex < 0) {
            requestDuoFocusWhenReady(menuFocuses[0], DuoFocusController.interactionEpoch())
        }
    }

    LaunchedEffect(showLogoutConfirm) {
        if (!showLogoutConfirm && restoreLogoutFocus) {
            restoreLogoutFocus = false
            restoreDuoPageFocusLater(logoutFocus, menuScope)
        }
    }
    // B is routed by InputRouter -> DuoSessionViewModel; while an in-screen
    // card is open it must close the card instead of popping the whole screen.
    LaunchedEffect(showLogoutConfirm, session) {
        when {
            showLogoutConfirm -> session?.setBackInterceptor {
                showLogoutConfirm = false
                true
            }
            else -> session?.setBackInterceptor(null)
        }
    }
    DisposableEffect(session) {
        onDispose { session?.setBackInterceptor(null) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "我的",
                    color = ProfileText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                if (state.isLoading && state.isLoggedIn) {
                    CircularProgressIndicator(
                        color = ProfilePink,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            ProfileHeader(
                state = state,
                logoutFocus = logoutFocus,
                focusEnabled = !focusRestorePending,
                onLoginClick = onLoginClick,
                onLogoutClick = {
                    restoreLogoutFocus = true
                    showLogoutConfirm = true
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(menuScroll)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                // Swap / single-screen / host live in one compact row so they
                // no longer push the menu list down; A or tap toggles each.
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (displaySwapAvailable) {
                        ProfileQuickButton(
                            icon = Icons.Outlined.SwapVert,
                            title = "交换上下屏",
                            status = if (displaySwapped) "视频在下" else "视频在上",
                            focusRequester = swapFocus,
                            focusEnabled = !focusRestorePending,
                            modifier = Modifier
                                .weight(1f)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    right = singleModeFocus
                                    down = menuFocuses[0]
                                },
                            onClick = onToggleDisplaySwap,
                        )
                    }
                    ProfileQuickButton(
                        icon = Icons.Outlined.Smartphone,
                        title = "单屏模式",
                        status = when {
                            !AppSettings.singleScreen -> "关闭"
                            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM ->
                                "仅下屏显示"
                            else -> "仅上屏显示"
                        },
                        focusRequester = singleModeFocus,
                        focusEnabled = !focusRestorePending,
                        modifier = Modifier
                            .weight(1f)
                            .focusProperties {
                                left = if (displaySwapAvailable) {
                                    swapFocus
                                } else {
                                    FocusRequester.Cancel
                                }
                                right = singleHostFocus
                                down = menuFocuses[0]
                            },
                        onClick = {
                            if (AppSettings.singleScreen) {
                                val inBottomHost =
                                    AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
                                AppSettings.singleScreen = false
                                if (inBottomHost) bringAppToFront()
                            } else {
                                AppSettings.singleScreen = true
                            }
                        },
                    )
                    ProfileQuickButton(
                        icon = Icons.Outlined.SwapHoriz,
                        title = "单屏屏幕",
                        status = when {
                            !AppSettings.singleScreen ->
                                if (AppSettings.singleScreenHost == SingleScreenHost.BOTTOM) {
                                    "下屏 · 待开启"
                                } else {
                                    "上屏 · 待开启"
                                }
                            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM ->
                                "下屏显示"
                            else -> "上屏显示"
                        },
                        focusRequester = singleHostFocus,
                        focusEnabled = !focusRestorePending,
                        modifier = Modifier
                            .weight(1f)
                            .focusProperties {
                                left = singleModeFocus
                                right = FocusRequester.Cancel
                                down = menuFocuses[0]
                            },
                        onClick = {
                            val target =
                                if (AppSettings.singleScreenHost == SingleScreenHost.BOTTOM) {
                                    SingleScreenHost.TOP
                                } else {
                                    SingleScreenHost.BOTTOM
                                }
                            val needsFront = AppSettings.singleScreen &&
                                target == SingleScreenHost.TOP &&
                                AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
                            AppSettings.singleScreenHost = target
                            if (needsFront) bringAppToFront()
                        },
                    )
                }
                Spacer(Modifier.height(6.dp))
                val entries = listOf(
                    ProfileMenuEntry("观看历史", Icons.Outlined.History, onHistoryClick),
                    ProfileMenuEntry("稍后再看", Icons.Outlined.WatchLater, onWatchLaterClick),
                    ProfileMenuEntry(
                        label = "消息",
                        icon = Icons.Outlined.Email,
                        onClick = onMessagesClick,
                        badge = if (messageUnread > 0) {
                            if (messageUnread > 99) "99+" else "$messageUnread"
                        } else {
                            null
                        },
                    ),
                    ProfileMenuEntry("私信", Icons.Outlined.Chat, onPrivateMessagesClick),
                    ProfileMenuEntry("追番追剧", Icons.Outlined.Bookmarks, onMyFollowsClick),
                    ProfileMenuEntry("我的收藏", Icons.Outlined.FavoriteBorder, onFavoritesClick),
                    ProfileMenuEntry("我的关注", Icons.Outlined.PersonAdd, onFollowingClick),
                    ProfileMenuEntry("我的下载", Icons.Outlined.FileDownload, onDownloadsClick),
                    ProfileMenuEntry("设置", Icons.Outlined.Settings, onSettingsClick),
                )
                entries.forEachIndexed { index, entry ->
                    val isRestoreTarget = index == lastMenuIndex
                    ProfileMenuRow(
                        entry = entry.copy(
                            onClick = {
                                lastMenuIndex = index
                                entry.onClick()
                            },
                        ),
                        // Hide the wrong default focus (first row) while the
                        // restore is in flight; only the target may paint.
                        showFocus = !focusRestorePending || isRestoreTarget,
                        // Block non-target rows from taking focus at all during
                        // the pop transition: NavHost requests the first
                        // focusable on entry, which would also scroll the menu
                        // back to the top before the restore lands.
                        canTakeFocus = !focusRestorePending || isRestoreTarget,
                        onFocusedChange = { focused ->
                            if (focused && isRestoreTarget) {
                                focusRestorePending = false
                            }
                        },
                        modifier = Modifier
                            .focusRequester(menuFocuses[index])
                            .then(
                                if (index == 0) {
                                    Modifier.focusProperties { up = singleHostFocus }
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (index == entries.lastIndex) {
                                    // The ring is drawn outside the row. Keep a
                                    // bottom gutter and pull the last row up so
                                    // the ring is never clipped by the scroll
                                    // viewport's bottom edge.
                                    Modifier.onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            menuScope.launch {
                                                withFrameNanos { }
                                                menuScroll.animateScrollTo(menuScroll.maxValue)
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                    )
                    if (index != entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 44.dp, end = 10.dp)
                                .height(1.dp)
                                .background(ProfileOutline),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (!state.isLoggedIn) {
                Text(
                    text = "登录后可在云端同步收藏、关注与观看进度",
                    color = ProfileTertiary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }

        if (showLogoutConfirm) {
            LogoutConfirmOverlay(
                onCancel = { showLogoutConfirm = false },
                onConfirm = {
                    showLogoutConfirm = false
                    viewModel.logout()
                },
            )
        }
    }
}

/**
 * Collects [ProfileViewModel.state] and refreshes it on ON_RESUME. The login
 * screen sits on the same back stack, so returning to Profile must re-read the
 * session instead of keeping a remembered logged-out state.
 */
@Composable
private fun profileStateWithLifecycleEvents(viewModel: ProfileViewModel): State<ProfileUiState> {
    val state = viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

private data class ProfileMenuEntry(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val badge: String? = null,
)

@Composable
private fun ProfileHeader(
    state: ProfileUiState,
    logoutFocus: FocusRequester,
    focusEnabled: Boolean = true,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(ProfileSurface2),
            contentAlignment = Alignment.Center,
        ) {
            if (state.isLoggedIn && state.face.isNotEmpty()) {
                AsyncImage(
                    model = state.face,
                    contentDescription = "头像",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = if (state.isLoggedIn) ProfileSecondary else ProfileTertiary,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when {
                    !state.isLoggedIn -> "未登录"
                    state.uname.isNotBlank() -> state.uname
                    else -> "哔哩哔哩用户"
                },
                color = ProfileText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            if (state.isLoggedIn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "UID ${state.mid}",
                        color = ProfileSecondary,
                        fontSize = 11.sp,
                    )
                    if (state.level > 0) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ProfilePink.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "Lv${state.level}",
                                color = ProfilePink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    if (state.isVip) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(DuoPalette.Warning.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "大会员",
                                color = DuoPalette.Warning,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                if (state.error != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "资料刷新失败，稍后重试",
                        color = ProfileTertiary,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            } else {
                Text(
                    text = "登录后同步历史与收藏",
                    color = ProfileSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        if (state.isLoggedIn) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(logoutFocus)
                    .focusProperties { if (!focusEnabled) canFocus = false }
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, ProfileOutline, RoundedCornerShape(8.dp))
                    .duoClickable(onClick = onLogoutClick)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "退出登录", color = ProfileError, fontSize = 11.sp)
            }
        } else {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .focusProperties { if (!focusEnabled) canFocus = false }
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(ProfilePink)
                    .duoClickable(onClick = onLoginClick)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "登录",
                    color = ProfileOnPink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ProfileQuickButton(
    icon: ImageVector,
    title: String,
    status: String,
    focusRequester: FocusRequester,
    focusEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    val quickBg by animateColorAsState(
        targetValue = if (focused) ProfileSurface2 else ProfileSurface,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "profileQuickBg",
    )
    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusProperties { if (!focusEnabled) canFocus = false }
            .onFocusChanged { focused = it.isFocused }
            .duoClickable(enabled = focusEnabled, interactionSource = pressSource, onClick = onClick)
            .padding(vertical = 7.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .duoFocusRing(RoundedCornerShape(10.dp), focused = focused)
                .duoPressEffect(pressSource, focusEnabled)
                .clip(RoundedCornerShape(10.dp))
                .background(quickBg)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ProfilePink,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = title,
                    color = ProfileText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = status,
                color = ProfileTertiary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    entry: ProfileMenuEntry,
    modifier: Modifier = Modifier,
    showFocus: Boolean = true,
    canTakeFocus: Boolean = true,
    onFocusedChange: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused && showFocus
    val pressSource = remember { MutableInteractionSource() }
    val menuBg by animateColorAsState(
        targetValue = if (active) ProfileSurface else Color.Transparent,
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "profileMenuBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { if (!canTakeFocus) canFocus = false }
            .height(48.dp)
            .duoFocusRing(RoundedCornerShape(8.dp), focused = active)
            .duoPressEffect(pressSource, canTakeFocus)
            .clip(RoundedCornerShape(8.dp))
            .background(menuBg)
            .onFocusChanged {
                focused = it.isFocused
                onFocusedChange(it.isFocused)
            }
            .duoClickable(enabled = canTakeFocus, interactionSource = pressSource, onClick = entry.onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = entry.icon,
            contentDescription = null,
            tint = if (active) ProfilePink else ProfileSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = entry.label,
            color = ProfileText,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        entry.badge?.let { badge ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ProfilePink)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    color = ProfileOnPink,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ProfileTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun LogoutConfirmOverlay(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    var confirmSelected by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestPageFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.66f))
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        confirmSelected = false
                        true
                    }
                    Key.DirectionRight -> {
                        confirmSelected = true
                        true
                    }
                    Key.DirectionUp, Key.DirectionDown -> true
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (confirmSelected) onConfirm() else onCancel()
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(focusRequester)
            .focusable(),
    ) {
        // Scrim: tap outside cancels.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel,
                ),
        )
        Column(
            modifier = Modifier
                .width(320.dp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(16.dp))
                .background(ProfileSurface2)
                .border(1.dp, ProfileOutline, RoundedCornerShape(16.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(20.dp),
        ) {
            Text(
                text = "退出登录",
                color = ProfileText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "退出后本地历史保留，云端同步停止",
                color = ProfileSecondary,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                    text = "取消",
                    selected = !confirmSelected,
                    danger = false,
                    modifier = Modifier.weight(1f),
                    onClick = onCancel,
                )
                DialogButton(
                    text = "退出",
                    selected = confirmSelected,
                    danger = true,
                    modifier = Modifier.weight(1f),
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    selected: Boolean,
    danger: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val background = when {
        danger && selected -> ProfileError.copy(alpha = 0.18f)
        danger -> ProfileError.copy(alpha = 0.10f)
        selected -> ProfileSurface
        else -> ProfileSurface.copy(alpha = 0.55f)
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = when {
                    selected && danger -> ProfileError
                    selected -> ProfileText
                    else -> ProfileOutline
                },
                shape = RoundedCornerShape(8.dp),
            )
            .duoClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (danger) ProfileError else ProfileText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
