@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package cn.xfangfang.biliduo.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.content.ActivityNotFoundException
import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.xfangfang.biliduo.BuildConfig
import cn.xfangfang.biliduo.data.download.DownloadLocation
import cn.xfangfang.biliduo.data.download.DownloadManager
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.data.local.GamepadProbe
import cn.xfangfang.biliduo.data.local.GamepadStyle
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.data.local.SearchHistoryManager
import cn.xfangfang.biliduo.data.local.VideoPreference
import cn.xfangfang.biliduo.data.local.VideoPreferenceManager
import cn.xfangfang.biliduo.data.local.audioQualityLabel
import cn.xfangfang.biliduo.data.local.audioQualityOptions
import cn.xfangfang.biliduo.data.local.videoQualityLabel
import cn.xfangfang.biliduo.data.local.videoQualityOptions
import cn.xfangfang.biliduo.ui.common.DuoVipBadge
import cn.xfangfang.biliduo.data.local.videoSpeedLabel
import cn.xfangfang.biliduo.data.local.videoSpeedOptions
import cn.xfangfang.biliduo.data.local.videoSubtitleBackgroundLabel
import cn.xfangfang.biliduo.data.local.videoSubtitleBackgroundOptions
import cn.xfangfang.biliduo.data.local.videoSubtitleBottomOptions
import cn.xfangfang.biliduo.data.local.videoSubtitlePositionLabel
import cn.xfangfang.biliduo.data.local.videoSubtitleSizeLabel
import cn.xfangfang.biliduo.data.local.videoSubtitleSizeOptions
import cn.xfangfang.biliduo.data.model.DownloadInfo
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.ui.common.DuoConfirmOverlay
import cn.xfangfang.biliduo.ui.common.DuoChoiceHost
import cn.xfangfang.biliduo.ui.common.DuoChoiceOption
import cn.xfangfang.biliduo.ui.common.DuoChoiceRequest
import cn.xfangfang.biliduo.ui.common.LocalDuoChoiceController
import cn.xfangfang.biliduo.ui.common.dismissDuoChoice
import cn.xfangfang.biliduo.ui.common.rememberDuoChoiceController
import cn.xfangfang.biliduo.ui.common.DuoPageHeader
import cn.xfangfang.biliduo.ui.common.DuoPalette
import cn.xfangfang.biliduo.ui.duo.requestPageFocus
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.duoPressEffect
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabContent
import cn.xfangfang.biliduo.ui.duo.DuoAnimatedTabColumn
import cn.xfangfang.biliduo.ui.duo.RegisterDuoPrimaryFocus
import cn.xfangfang.biliduo.ui.duo.requestDuoFocusWhenReady
import cn.xfangfang.biliduo.ui.duo.restoreDuoPageFocusLater
import cn.xfangfang.biliduo.ui.duo.duoClickable
import cn.xfangfang.biliduo.ui.duo.duoTabCycling
import cn.xfangfang.biliduo.ui.theme.SunSchedule
import cn.xfangfang.biliduo.ui.theme.THEME_MANUAL
import cn.xfangfang.biliduo.ui.theme.themeModeLabels
import cn.xfangfang.biliduo.ui.theme.themeModeOptions
import cn.xfangfang.biliduo.ui.top.TopGlyph
import cn.xfangfang.biliduo.ui.top.TopPanelUi
import cn.xfangfang.biliduo.ui.update.UpdateErrorKind
import cn.xfangfang.biliduo.ui.update.UpdateUiState
import cn.xfangfang.biliduo.ui.update.UpdateViewModel
import cn.xfangfang.biliduo.ui.duo.duoFocusRing
import cn.xfangfang.biliduo.ui.player.PlayerUiState
import cn.xfangfang.biliduo.ui.player.PlayerViewModel
import coil.imageLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import cn.xfangfang.biliduo.ui.duo.DuoSlidingIndicator
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot

private data class SettingsCategory(
    val label: String,
    val icon: ImageVector,
)

private val settingsCategories = listOf(
    SettingsCategory("播放", Icons.Outlined.Bolt),
    SettingsCategory("手柄", Icons.Outlined.SportsEsports),
    SettingsCategory("网络", Icons.Outlined.Wifi),
    SettingsCategory("外观", Icons.Outlined.DarkMode),
    SettingsCategory("弹幕", Icons.Outlined.Subtitles),
    SettingsCategory("存储", Icons.Outlined.Storage),
    SettingsCategory("关于", Icons.Outlined.Info),
)

/**
 * The settings content is a closed focus loop: Left goes back to the
 * category rail and Up/Down stop at the list edges. Without this, focus
 * can fall through to the global app rail (e.g. Down from the last row).
 */
private fun settingsTopEdge(backFocus: FocusRequester) =
    Modifier.focusProperties { up = backFocus }

private const val REPOSITORY_URL = "https://github.com/0sour/bili-duo"
private const val ISSUES_URL = "https://github.com/0sour/bili-duo/issues"

private val danmakuOpacityOptions = listOf(0.3f, 0.5f, 0.7f, 0.9f, 1f)
private val danmakuSpeedOptions = listOf(0.7f, 1f, 1.4f, 1.8f)
private val danmakuSizeOptions = listOf(13f, 16f, 20f, 24f)
private val danmakuAreaOptions = listOf(0.3f, 0.55f, 0.8f, 1f)
private val danmakuMaxOptions = listOf(0, 30, 60, 100)

@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onTopPanel: (TopPanelUi) -> Unit = {},
    session: DuoSessionViewModel? = null,
    playerViewModel: PlayerViewModel? = null,
    updateViewModel: UpdateViewModel? = null,
    onOpenUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val videoPreferenceManager = remember {
        VideoPreferenceManager(
            context.getSharedPreferences("bili_prefs", android.content.Context.MODE_PRIVATE)
        )
    }
    var videoPreference by remember { mutableStateOf(videoPreferenceManager.load()) }
    var gamepadStyle by remember { mutableStateOf(GamepadStyleStore.current()) }
    fun updateVideoPreference(next: VideoPreference) {
        videoPreference = next
        videoPreferenceManager.save(next)
    }
    fun updateGamepadStyle(next: GamepadStyle) {
        gamepadStyle = next
        GamepadStyleStore.save(next)
    }
    var category by remember { mutableIntStateOf(0) }
    var danmakuSection by remember { mutableIntStateOf(0) }
    var danmakuContentFocused by remember { mutableStateOf(false) }
    var danmakuTabFocused by remember { mutableStateOf(false) }
    var wifiOnlyPlayback by remember { mutableStateOf(AppSettings.wifiOnlyPlayback) }
    var wifiOnlyDownload by remember { mutableStateOf(AppSettings.wifiOnlyDownload) }
    var autoDowngradeQuality by remember { mutableStateOf(AppSettings.autoDowngradeQuality) }
    var confirmClearDownloads by remember { mutableStateOf(false) }
    var confirmClearAllDownloads by remember { mutableStateOf(false) }
    var confirmClearSearchHistory by remember { mutableStateOf(false) }
    var confirmClearImageCache by remember { mutableStateOf(false) }
    var storageTick by remember { mutableIntStateOf(0) }
    val clearRowFocus = remember { FocusRequester() }
    val clearAllFocus = remember { FocusRequester() }
    val clearSearchFocus = remember { FocusRequester() }
    val clearCacheFocus = remember { FocusRequester() }
    val firstRowFocus = remember { FocusRequester() }
    val danmakuLiveTabFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val choiceController = rememberDuoChoiceController()
    val categoryFocus = remember { List(settingsCategories.size) { FocusRequester() } }
    val scrollState = rememberScrollState()

    RegisterDuoPrimaryFocus(
        "settings_primary",
        if (category == 4 && danmakuSection == 1) danmakuLiveTabFocus else firstRowFocus,
    )

    val playerUiFlow = playerViewModel?.uiState
    val playerUi: PlayerUiState? = if (playerUiFlow != null) {
        playerUiFlow.collectAsState().value
    } else {
        null
    }
    val downloadManager = remember { DownloadManager.getInstance(context) }
    val downloads = remember(storageTick) { downloadManager.getDownloads() }
    val completed = remember(downloads) {
        downloads.filter { it.status == DownloadInfo.STATUS_COMPLETED }
    }
    val storageBytes = remember(downloads) {
        downloads.sumOf { if (it.fileSize > 0) it.fileSize else it.totalSize.coerceAtLeast(0) }
    }
    val searchHistory = remember(storageTick) {
        SearchHistoryManager(
            context.getSharedPreferences("bili_prefs", android.content.Context.MODE_PRIVATE)
        ).load()
    }
    val downloadTree by DownloadLocation.treeUri.collectAsState()
    val downloadDir = downloadTree?.let {
        "系统目录 · ${DownloadLocation.displayName(it) ?: "已选择"}"
    } ?: "应用私有目录 / downloads"

    LaunchedEffect(
        category,
        wifiOnlyPlayback,
        wifiOnlyDownload,
        autoDowngradeQuality,
        videoPreference,
        gamepadStyle, GamepadStyleStore.swapHints,
        playerUi?.danmakuEnabled,
        playerUi?.danmakuOpacity,
        playerUi?.danmakuSpeed,
        downloads.size,
        storageBytes,
        AppSettings.themeMode,
        AppSettings.manualDark,
    ) {
        val meta = when (category) {
            1 -> Triple(TopGlyph.GAMEPAD, 0xFF9AA7FF, "实体按键位置固定，只切换固件映射。")
            2 -> Triple(TopGlyph.NETWORK, 0xFF00A1D6, "网络策略决定缓冲与流量。")
            3 -> Triple(TopGlyph.THEME, 0xFFB18CFF, "亮暗色、日出日落与侧栏快捷切换。")
            4 -> Triple(TopGlyph.DANMAKU, 0xFFFFB35C, "弹幕的密度、速度与屏蔽词。")
            5 -> Triple(TopGlyph.STORAGE, 0xFF6FD3A2, "本地缓存与已完成下载。")
            6 -> Triple(TopGlyph.ABOUT, 0xFFA9A9B4, "版本、许可证与开源仓库。")
            else -> Triple(TopGlyph.PLAY, 0xFFFB7299, "清晰度、倍速与后台行为。")
        }
        val wifi = AppSettings.isWifiConnected(context)
        val detail = when (category) {
            0 -> "默认 ${videoQualityLabel(videoPreference.quality)} · " +
                "${audioQualityLabel(videoPreference.audioQuality)} · " +
                "${videoSpeedLabel(videoPreference.speed)} · " +
                "字幕${if (videoPreference.subtitleEnabled) "开" else "关"}"
            1 -> "${gamepadStyle.label} · ${gamepadStyle.confirmLabel} 确认 / " +
                "${gamepadStyle.backLabel} 返回 / ${gamepadStyle.actionLabel} 刷新"
            2 -> "仅 WiFi 下载：${if (wifiOnlyDownload) "开" else "关"} · " +
                "自动降清晰度：${if (autoDowngradeQuality) "开" else "关"} · " +
                "当前 ${if (wifi) "WiFi" else "移动网络"}"
            3 -> "${themeModeLabels[AppSettings.themeMode] ?: "不自动切换"} · ${if (AppSettings.manualDark) "深色" else "浅色"}"
            4 -> if (playerUi == null) {
                "跟随播放控制台"
            } else {
                "弹幕：${if (playerUi.danmakuEnabled) "开" else "关"} · " +
                    "${(playerUi.danmakuOpacity * 100).toInt()}% · ${playerUi.danmakuSpeed}x"
            }
            5 -> "已下载 ${downloads.size} 项 · ${formatBytes(storageBytes)}"
            else -> "v${BuildConfig.VERSION_NAME} · MIT License"
        }
        onTopPanel(
            TopPanelUi(
                eyebrow = "SETTINGS / 设置",
                title = settingsCategories[category].label,
                subtitle = "第 ${category + 1} / ${settingsCategories.size} 个分类",
                description = meta.third,
                detail = detail,
                items = settingsCategories.map { it.label },
                activeIndex = category,
                glyph = meta.first,
                accent = meta.second,
            )
        )
    }
    // Entering the page lands on the first row. Category changes caused by
    // moving focus in the category rail must not steal focus back to content.
    LaunchedEffect(Unit) {
        requestDuoFocusWhenReady(firstRowFocus, DuoFocusController.interactionEpoch())
    }
    LaunchedEffect(category) {
        // A long category can leave the next one scrolled halfway down.
        scrollState.scrollTo(0)
    }
    fun selectCategory(index: Int, focusContent: Boolean) {
        category = index
        if (focusContent) {
            val epoch = DuoFocusController.interactionEpoch()
            val target = if (index == 4 && danmakuSection == 1) {
                danmakuLiveTabFocus
            } else {
                firstRowFocus
            }
            scope.launch { requestDuoFocusWhenReady(target, epoch) }
        }
    }
    // The bottom row also scrolls to the end so its focus ring is not clipped
    // by the scroll viewport (bring-into-view only guarantees the row bounds).
    val bottomEdgeModifier = Modifier
        .focusProperties { down = FocusRequester.Cancel }
        .onFocusChanged {
            if (it.isFocused) {
                scope.launch {
                    // Bring-into-view runs after the focus event and would
                    // cancel an immediate scroll; let it settle first.
                    withFrameNanos { }
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }
        }
    fun closeClearDownloads() {
        confirmClearDownloads = false
        restoreDuoPageFocusLater(clearRowFocus, scope)
    }

    fun closeClearAllDownloads() {
        confirmClearAllDownloads = false
        restoreDuoPageFocusLater(clearAllFocus, scope)
    }

    fun closeClearSearchHistory() {
        confirmClearSearchHistory = false
        restoreDuoPageFocusLater(clearSearchFocus, scope)
    }

    fun closeClearImageCache() {
        confirmClearImageCache = false
        restoreDuoPageFocusLater(clearCacheFocus, scope)
    }

    LaunchedEffect(
        confirmClearDownloads,
        confirmClearAllDownloads,
        confirmClearSearchHistory,
        confirmClearImageCache,
        choiceController.request,
        session,
    ) {
        if (choiceController.request != null) {
            session?.setBackInterceptor {
                dismissDuoChoice(choiceController, scope)
                true
            }
            return@LaunchedEffect
        }
        val close = when {
            confirmClearDownloads -> ({ closeClearDownloads() })
            confirmClearAllDownloads -> ({ closeClearAllDownloads() })
            confirmClearSearchHistory -> ({ closeClearSearchHistory() })
            confirmClearImageCache -> ({ closeClearImageCache() })
            else -> null
        }
        if (close != null) {
            session?.setBackInterceptor {
                close()
                true
            }
        } else {
            session?.setBackInterceptor(null)
        }
    }
    DisposableEffect(session) {
        onDispose { session?.setBackInterceptor(null) }
    }

    fun openRepository(url: String = REPOSITORY_URL) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            // Presentation context is not an Activity; NEW_TASK is required.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "未找到浏览器，无法打开链接", Toast.LENGTH_SHORT).show()
        }
    }

    CompositionLocalProvider(LocalDuoChoiceController provides choiceController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoPalette.Bg)
            .duoTabCycling(
                onPreviousTab = {
                    if (category == 4 && danmakuContentFocused) {
                        val next = (danmakuSection - 1 + 2) % 2
                        danmakuSection = next
                        val target = if (next == 0) firstRowFocus else danmakuLiveTabFocus
                        val epoch = DuoFocusController.interactionEpoch()
                        scope.launch { requestDuoFocusWhenReady(target, epoch) }
                    } else {
                        selectCategory(
                            (category - 1 + settingsCategories.size) % settingsCategories.size,
                            focusContent = true,
                        )
                    }
                },
                onNextTab = {
                    if (category == 4 && danmakuContentFocused) {
                        val next = (danmakuSection + 1) % 2
                        danmakuSection = next
                        val target = if (next == 0) firstRowFocus else danmakuLiveTabFocus
                        val epoch = DuoFocusController.interactionEpoch()
                        scope.launch { requestDuoFocusWhenReady(target, epoch) }
                    } else {
                        selectCategory(
                            (category + 1) % settingsCategories.size,
                            focusContent = true,
                        )
                    }
                },
            ),
    ) {
        DuoPageHeader(
            title = "设置",
            onBack = onBack,
            backModifier = Modifier
                .focusRequester(backFocus)
                .focusProperties { up = FocusRequester.Cancel }
                .onFocusChanged {
                    if (it.isFocused) danmakuContentFocused = false
                },
        )

        Row(Modifier.fillMaxSize()) {
            CategoryRail(
                selected = category,
                onSelect = { category = it },
                onEnter = { selectCategory(it, focusContent = true) },
                onFocus = {
                    danmakuContentFocused = false
                    danmakuTabFocused = false
                },
                focusRequesters = categoryFocus,
                backFocus = backFocus,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) {
                            return@onPreviewKeyEvent false
                        }
                        when (event.key) {
                            // Left returns to the settings category rail.
                            // Right has nowhere to go in most categories; swallow
                            // it so focus cannot leak into the global app rail.
                            // The Danmaku tab row is the exception: let Left/Right
                            // move between 视频弹幕 and 直播弹幕.
                            Key.DirectionLeft -> {
                                // The Danmaku section tabs use Left/Right to
                                // switch between 视频弹幕 and 直播弹幕. Every
                                // other row must return to the currently
                                // selected category, not the category that
                                // happens to sit next to the row vertically.
                                if (category == 4 && danmakuTabFocused) {
                                    false
                                } else {
                                    DuoFocusController.requestIfUninterrupted(
                                        categoryFocus[category],
                                        DuoFocusController.interactionEpoch(),
                                    )
                                    true
                                }
                            }
                            Key.DirectionRight -> category != 4
                            else -> false
                        }
                    }
                    .verticalScroll(scrollState)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DuoAnimatedTabColumn(tabKey = category) {
                when (category) {
                    0 -> PlaySettings(
                        preference = videoPreference,
                        onPreference = { updateVideoPreference(it) },
                        wifiOnlyPlayback = wifiOnlyPlayback,
                        onWifiOnlyPlayback = {
                            wifiOnlyPlayback = it
                            AppSettings.wifiOnlyPlayback = it
                        },
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                    )
                    1 -> GamepadSettings(
                        gamepadStyle = gamepadStyle,
                        onGamepadStyle = { updateGamepadStyle(it) },
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                    )
                    2 -> NetworkSettings(
                        autoDowngradeQuality = autoDowngradeQuality,
                        onAutoDowngradeQuality = {
                            autoDowngradeQuality = it
                            AppSettings.autoDowngradeQuality = it
                        },
                        wifiOnlyDownload = wifiOnlyDownload,
                        onWifiOnlyDownload = {
                            wifiOnlyDownload = it
                            AppSettings.wifiOnlyDownload = it
                        },
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                    )
                    3 -> AppearanceSettings(
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                    )
                    4 -> DanmakuSettings(
                        ui = playerUi,
                        section = danmakuSection,
                        onSectionChange = { danmakuSection = it },
                        firstFocus = firstRowFocus,
                        liveTabFocus = danmakuLiveTabFocus,
                        leftFocus = categoryFocus[4],
                        onContentFocusChanged = { danmakuContentFocused = it },
                        onTabFocusChanged = { danmakuTabFocused = it },
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                        onEnabled = { playerViewModel?.setDanmakuEnabled(it) },
                        onAllowOverlap = { playerViewModel?.setDanmakuAllowOverlap(it) },
                        onOpacity = { playerViewModel?.setDanmakuOpacity(it) },
                        onSpeed = { playerViewModel?.setDanmakuSpeed(it) },
                        onSize = { playerViewModel?.setDanmakuTextSize(it) },
                        onArea = { playerViewModel?.setDanmakuArea(it) },
                        onStroke = { playerViewModel?.setDanmakuStroke(it) },
                        onMax = { playerViewModel?.setDanmakuMaxOnScreen(it) },
                        onShieldLevel = { playerViewModel?.setDanmakuShieldLevel(it) },
                        onShowScroll = { playerViewModel?.setDanmakuShowScroll(it) },
                        onShowTop = { playerViewModel?.setDanmakuShowTop(it) },
                        onShowBottom = { playerViewModel?.setDanmakuShowBottom(it) },
                        onLiveEnabled = { playerViewModel?.setLiveDanmakuEnabled(it) },
                        onLiveOpacity = { playerViewModel?.setLiveDanmakuOpacity(it) },
                        onLiveSpeed = { playerViewModel?.setLiveDanmakuSpeed(it) },
                        onLiveSize = { playerViewModel?.setLiveDanmakuTextSize(it) },
                        onLiveArea = { playerViewModel?.setLiveDanmakuArea(it) },
                    )
                    5 -> StorageSettings(
                        total = downloads.size,
                        completed = completed.size,
                        bytes = storageBytes,
                        searchHistoryCount = searchHistory.size,
                        downloadDir = downloadDir,
                        hasCustomDir = downloadTree != null,
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                        clearFocus = clearRowFocus,
                        clearAllFocus = clearAllFocus,
                        clearSearchFocus = clearSearchFocus,
                        clearCacheFocus = clearCacheFocus,
                        onClearCompleted = {
                            confirmClearDownloads = true
                        },
                        onClearAll = {
                            confirmClearAllDownloads = true
                        },
                        onClearSearchHistory = {
                            confirmClearSearchHistory = true
                        },
                        onClearImageCache = {
                            confirmClearImageCache = true
                        },
                        onPickDownloadDir = { DownloadLocation.requestPicker() },
                        onResetDownloadDir = { DownloadLocation.clear() },
                    )
                    else -> AboutSettings(
                        firstFocus = firstRowFocus,
                        backFocus = backFocus,
                        bottomModifier = bottomEdgeModifier,
                        onOpenRepository = { openRepository() },
                        onOpenIssues = { openRepository(ISSUES_URL) },
                        updateViewModel = updateViewModel,
                        onOpenUpdate = onOpenUpdate,
                    )
                }
                }
                // Extra tail lets the last row scroll clear of the viewport
                // edge so its focus ring is never clipped.
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (confirmClearDownloads) {
        DuoConfirmOverlay(
            title = "清除已完成下载",
            message = "确定删除全部 ${completed.size} 个已完成下载吗？本地文件会被删除，无法恢复。",
            confirmText = "删除",
            danger = true,
            onConfirm = {
                confirmClearDownloads = false
                downloadManager.clearCompleted()
                storageTick++
                val epoch = DuoFocusController.interactionEpoch()
                scope.launch { requestDuoFocusWhenReady(firstRowFocus, epoch) }
            },
            onCancel = {
                closeClearDownloads()
            },
            session = null,
        )
    }
    if (confirmClearAllDownloads) {
        DuoConfirmOverlay(
            title = "清除全部下载",
            message = "确定删除全部 ${downloads.size} 个下载任务和本地文件吗？此操作不可恢复。",
            confirmText = "全部删除",
            danger = true,
            onConfirm = {
                confirmClearAllDownloads = false
                downloadManager.clearAll()
                storageTick++
                val epoch = DuoFocusController.interactionEpoch()
                scope.launch { requestDuoFocusWhenReady(firstRowFocus, epoch) }
            },
            onCancel = {
                closeClearAllDownloads()
            },
            session = null,
        )
    }
    if (confirmClearSearchHistory) {
        DuoConfirmOverlay(
            title = "清除搜索历史",
            message = "确定删除全部 ${searchHistory.size} 条本地搜索记录吗？",
            confirmText = "清除",
            danger = true,
            onConfirm = {
                confirmClearSearchHistory = false
                SearchHistoryManager(
                    context.getSharedPreferences("bili_prefs", android.content.Context.MODE_PRIVATE)
                ).clear()
                storageTick++
                Toast.makeText(context, "搜索历史已清除", Toast.LENGTH_SHORT).show()
                val epoch = DuoFocusController.interactionEpoch()
                // The cleared row becomes disabled; move to the next action.
                scope.launch { requestDuoFocusWhenReady(clearCacheFocus, epoch) }
            },
            onCancel = {
                closeClearSearchHistory()
            },
            session = null,
        )
    }
    if (confirmClearImageCache) {
        DuoConfirmOverlay(
            title = "清除图片缓存",
            message = "将清空封面和头像的内存与磁盘缓存，之后浏览时会重新加载。",
            confirmText = "清除",
            danger = false,
            onConfirm = {
                confirmClearImageCache = false
                runCatching {
                    context.imageLoader.memoryCache?.clear()
                    context.imageLoader.diskCache?.clear()
                }
                Toast.makeText(context, "图片缓存已清除", Toast.LENGTH_SHORT).show()
                val epoch = DuoFocusController.interactionEpoch()
                scope.launch { requestDuoFocusWhenReady(clearCacheFocus, epoch) }
            },
            onCancel = {
                closeClearImageCache()
            },
            session = null,
        )
    }

    DuoChoiceHost(choiceController)
    }
}

@Composable
private fun CategoryRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    onEnter: (Int) -> Unit,
    onFocus: () -> Unit,
    focusRequesters: List<FocusRequester>,
    backFocus: FocusRequester? = null,
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .fillMaxHeight()
            .background(DuoPalette.Surface)
            .padding(vertical = 8.dp),
    ) {
        settingsCategories.forEachIndexed { index, item ->
            val active = index == selected
            var focused by remember { mutableStateOf(false) }
            val pressSource = remember { MutableInteractionSource() }
            val rowBg by animateColorAsState(
                targetValue = when {
                    !active -> Color.Transparent
                    DuoTheme.colors.isDark -> DuoPalette.Pink.copy(alpha = 0.12f)
                    else -> DuoTheme.colors.selectionFill
                },
                animationSpec = tween(DuoMotion.STATE_MS),
                label = "settingsCategoryBg",
            )
            val rowContent by animateColorAsState(
                targetValue = if (active || focused) DuoPalette.Pink else DuoPalette.Text,
                animationSpec = tween(DuoMotion.STATE_MS),
                label = "settingsCategoryText",
            )
            val iconColor by animateColorAsState(
                targetValue = if (active || focused) DuoPalette.Pink else DuoPalette.Secondary,
                animationSpec = tween(DuoMotion.STATE_MS),
                label = "settingsCategoryIcon",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .focusRequester(focusRequesters[index])
                    .focusProperties {
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                        if (index == 0) up = backFocus ?: FocusRequester.Cancel
                        if (index == settingsCategories.lastIndex) down = FocusRequester.Cancel
                    }
                    .duoFocusRing(RoundedCornerShape(8.dp))
                    .duoPressEffect(pressSource)
                    .clip(RoundedCornerShape(8.dp))
                    .background(rowBg)
                    .onFocusChanged {
                        focused = it.isFocused
                        // Moving through the rail previews each category
                        // without stealing focus away from the rail.
                        if (it.isFocused) {
                            onFocus()
                            onSelect(index)
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionRight
                        ) {
                            onEnter(index)
                            true
                        } else {
                            false
                        }
                    }
                    .duoClickable(enabled = true, interactionSource = pressSource) { onEnter(index) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item.label,
                    color = rowContent,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "↑↓ 分类 · → 进入",
            color = DuoPalette.Tertiary,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PlaySettings(
    preference: VideoPreference,
    onPreference: (VideoPreference) -> Unit,
    wifiOnlyPlayback: Boolean,
    onWifiOnlyPlayback: (Boolean) -> Unit,
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
) {
    val subtitleFocus = remember { FocusRequester() }
    SettingsSection("视频设置 · 每次打开视频时应用")
    val qualityVip = videoQualityOptions
        .firstOrNull { it.qn == preference.quality }?.vip == true
    SettingsValueRow(
        title = "默认清晰度",
        value = videoQualityLabel(preference.quality),
        vip = qualityVip,
        // The rail's Right/A entry requests this exact row; without it the
        // request silently failed for the playback category.
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
        options = videoQualityOptions.map { option ->
            DuoChoiceOption(
                label = option.label,
                selected = option.qn == preference.quality,
                vip = option.vip,
            )
        },
        onSelect = { index ->
            onPreference(preference.copy(quality = videoQualityOptions[index].qn))
        },
    )
    val audioVip = audioQualityOptions
        .firstOrNull { it.id == preference.audioQuality }?.vip == true
    SettingsValueRow(
        title = "默认音质",
        value = audioQualityLabel(preference.audioQuality),
        vip = audioVip,
        options = audioQualityOptions.map { option ->
            DuoChoiceOption(
                label = option.label,
                selected = option.id == preference.audioQuality,
                vip = option.vip,
            )
        },
        onSelect = { index ->
            onPreference(preference.copy(audioQuality = audioQualityOptions[index].id))
        },
    )
    SettingsValueRow(
        title = "默认倍速",
        value = videoSpeedLabel(preference.speed),
        options = videoSpeedOptions.map { speed ->
            DuoChoiceOption(
                label = videoSpeedLabel(speed),
                selected = kotlin.math.abs(speed - preference.speed) < 0.01f,
            )
        },
        onSelect = { index ->
            onPreference(preference.copy(speed = videoSpeedOptions[index]))
        },
    )
    SettingsSwitchRow(
        title = "默认开启字幕",
        subtitle = "打开视频时自动载入第一条字幕轨",
        checked = preference.subtitleEnabled,
        focusRequester = subtitleFocus,
        onToggle = {
            onPreference(preference.copy(subtitleEnabled = !preference.subtitleEnabled))
        },
    )
    SettingsValueRow(
        title = "字幕字号",
        value = videoSubtitleSizeLabel(preference.subtitleTextSizeSp),
        options = videoSubtitleSizeOptions.map { size ->
            DuoChoiceOption(
                label = videoSubtitleSizeLabel(size),
                selected = kotlin.math.abs(size - preference.subtitleTextSizeSp) < 0.01f,
            )
        },
        onSelect = { index ->
            onPreference(
                preference.copy(subtitleTextSizeSp = videoSubtitleSizeOptions[index])
            )
        },
    )
    SettingsValueRow(
        title = "字幕背景",
        value = videoSubtitleBackgroundLabel(preference.subtitleBackgroundAlpha),
        options = videoSubtitleBackgroundOptions.map { alpha ->
            DuoChoiceOption(
                label = videoSubtitleBackgroundLabel(alpha),
                selected = kotlin.math.abs(alpha - preference.subtitleBackgroundAlpha) < 0.01f,
            )
        },
        onSelect = { index ->
            onPreference(
                preference.copy(
                    subtitleBackgroundAlpha = videoSubtitleBackgroundOptions[index],
                )
            )
        },
    )
    SettingsValueRow(
        title = "字幕位置",
        value = videoSubtitlePositionLabel(preference.subtitleBottomPaddingDp),
        options = videoSubtitleBottomOptions.map { padding ->
            DuoChoiceOption(
                label = videoSubtitlePositionLabel(padding),
                selected = padding == preference.subtitleBottomPaddingDp,
            )
        },
        onSelect = { index ->
            onPreference(
                preference.copy(subtitleBottomPaddingDp = videoSubtitleBottomOptions[index])
            )
        },
    )
    Text(
        text = "带「大会员」标记的档位需要大会员；所选档位不可用时自动向下顺位。" +
            "播放控制台里修改清晰度 / 音轨 / 倍速 / 字幕只影响当前视频；" +
            "弹幕设置与「弹幕」分类双向同步。",
        color = DuoPalette.Tertiary,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
    )
    Spacer(Modifier.height(6.dp))
    SettingsSection("播放行为")
    SettingsSwitchRow(
        title = "自动连播",
        subtitle = "播放结束后自动进入下一P / 下一集",
        checked = AppSettings.autoPlayNext,
        onToggle = { AppSettings.autoPlayNext = !AppSettings.autoPlayNext },
    )
    SettingsSwitchRow(
        title = "自动跳过片头",
        subtitle = "使用 UP 主 / 番剧的片头标记",
        checked = AppSettings.skipOpening,
        onToggle = { AppSettings.skipOpening = !AppSettings.skipOpening },
    )
    SettingsSwitchRow(
        title = "自动跳过片尾",
        subtitle = "片尾标记开始时直接结束或进入下一集",
        checked = AppSettings.skipEnding,
        onToggle = { AppSettings.skipEnding = !AppSettings.skipEnding },
    )
    SettingsSwitchRow(
        title = "L2/R2 按住快退/快进",
        subtitle = "按住 L2 持续快退，按住 R2 持续快进，松开停止",
        checked = AppSettings.holdFastForward,
        onToggle = { AppSettings.holdFastForward = !AppSettings.holdFastForward },
    )
    SettingsInfoRow(
        title = "L3/R3 保持变速",
        value = "R3 快进 · L3 慢放",
    )
    Text(
        text = "L3/R3 无需开关：R3 逐级升到 4x，L3 逐级降到 0.5x；" +
            "任意一侧保持时，按另一键取消。",
        color = DuoPalette.Tertiary,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
    )
    SettingsSwitchRow(
        title = "仅 WiFi 播放视频",
        subtitle = "移动网络下不开始播放，避免消耗流量",
        checked = wifiOnlyPlayback,
        onToggle = { onWifiOnlyPlayback(!wifiOnlyPlayback) },
    )
    SettingsInfoRow(
        title = "后台行为",
        value = "离开 App 会暂停并保留进度",
        modifier = bottomModifier,
    )
}

@Composable
private fun GamepadSettings(
    gamepadStyle: GamepadStyle,
    onGamepadStyle: (GamepadStyle) -> Unit,
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
) {
    SettingsSection("手柄风格")
    SettingsValueRow(
        title = "当前风格",
        value = gamepadStyle.label,
        options = GamepadStyle.entries.map { style ->
            DuoChoiceOption(
                label = style.label,
                selected = style == gamepadStyle,
            )
        },
        onSelect = { index ->
            onGamepadStyle(GamepadStyle.entries[index])
        },
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
    )
    SettingsSwitchRow("交换 A/B 按键功能", "对调确认和返回的操作，保留当前提示", GamepadStyleStore.swapActions) {
        GamepadStyleStore.setSwaps(functions = !GamepadStyleStore.swapActions)
    }
    SettingsSwitchRow("交换 A/B 按键提示", gamepadStyle.confirmLabel + " 确认 · " + gamepadStyle.backLabel + " 返回", GamepadStyleStore.swapHints) {
        GamepadStyleStore.setSwaps(labels = !GamepadStyleStore.swapHints)
    }
    val probe by GamepadProbe.result
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { GamepadProbe.result.value = null }
    }
    SettingsActionRow(
        title = if (probe == null) "手柄按键测试" else "按 SELECT 或点此退出测试",
        subtitle = probe ?: "查看设备、系统键码和对应操作",
    ) {
        GamepadProbe.result.value = if (probe == null) "请按手柄按键" else null
    }
    SettingsSection("当前按键提示")
    SettingsInfoRow(
        title = "${gamepadStyle.confirmLabel}",
        value = "确认 / 播放 / 输入",
    )
    SettingsInfoRow(
        title = "${gamepadStyle.backLabel}",
        value = "返回 / 关闭 / 收键盘",
    )
    SettingsInfoRow(
        title = "左 · ${gamepadStyle.actionLabel}",
        value = "刷新 / 点赞 / 弹幕开关",
    )
    SettingsInfoRow(
        title = "上 · ${gamepadStyle.unboundLabel}",
        value = "未绑定",
        modifier = bottomModifier,
    )
}

@Composable
private fun NetworkSettings(
    autoDowngradeQuality: Boolean,
    onAutoDowngradeQuality: (Boolean) -> Unit,
    wifiOnlyDownload: Boolean,
    onWifiOnlyDownload: (Boolean) -> Unit,
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
) {
    val context = LocalContext.current
    val onWifi = remember { AppSettings.isWifiConnected(context) }
    SettingsSection("网络")
    SettingsSwitchRow(
        title = "弱网自动降清晰度",
        subtitle = "30 秒内连续卡顿两次后降一档并提示；手动切换清晰度后恢复",
        checked = autoDowngradeQuality,
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
        onToggle = { onAutoDowngradeQuality(!autoDowngradeQuality) },
    )
    SettingsSwitchRow(
        title = "仅 WiFi 下载视频",
        subtitle = "移动网络下暂停下载任务",
        checked = wifiOnlyDownload,
        onToggle = { onWifiOnlyDownload(!wifiOnlyDownload) },
    )
    Spacer(Modifier.height(10.dp))
    SettingsSection("当前状态")
    SettingsInfoRow(
        title = "网络类型",
        value = if (onWifi) "WiFi" else "移动网络 / 离线",
        modifier = bottomModifier,
    )
}

@Composable
private fun AppearanceSettings(
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
) {
    val mode = AppSettings.themeMode
    SettingsSection("亮暗色")
    SettingsValueRow(
        title = "自动切换",
        value = themeModeLabels[mode] ?: "不自动切换",
        options = themeModeOptions.map { option ->
            DuoChoiceOption(
                label = themeModeLabels[option] ?: "不自动切换",
                selected = option == mode,
            )
        },
        onSelect = { index ->
            AppSettings.themeMode = themeModeOptions[index]
        },
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
    )
    SettingsValueRow(
        title = "手动外观",
        value = if (AppSettings.manualDark) "深色" else "浅色",
        options = listOf(
            DuoChoiceOption("深色", selected = AppSettings.manualDark),
            DuoChoiceOption("浅色", selected = !AppSettings.manualDark),
        ),
        onSelect = { index ->
            AppSettings.themeMode = THEME_MANUAL
            AppSettings.manualDark = index == 0
        },
    )
    SettingsInfoRow(
        title = "日出日落",
        value = SunSchedule.describe(),
    )
    SettingsInfoRow(
        title = "快捷切换",
        value = "侧栏左下角",
        modifier = bottomModifier,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = "「日出日落」按本地时间与季节估算，约每分钟检查一次；" +
            "侧栏快捷切换会改为手动模式。上屏播放留边始终保持黑色。",
        color = DuoPalette.Tertiary,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

@Composable
private fun DanmakuSettings(
    ui: PlayerUiState?,
    section: Int,
    onSectionChange: (Int) -> Unit,
    firstFocus: FocusRequester,
    liveTabFocus: FocusRequester,
    leftFocus: FocusRequester,
    onContentFocusChanged: (Boolean) -> Unit,
    onTabFocusChanged: (Boolean) -> Unit,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
    onEnabled: (Boolean) -> Unit,
    onAllowOverlap: (Boolean) -> Unit,
    onOpacity: (Float) -> Unit,
    onSpeed: (Float) -> Unit,
    onSize: (Float) -> Unit,
    onArea: (Float) -> Unit,
    onStroke: (Boolean) -> Unit,
    onMax: (Int) -> Unit,
    onShieldLevel: (Int) -> Unit,
    onShowScroll: (Boolean) -> Unit,
    onShowTop: (Boolean) -> Unit,
    onShowBottom: (Boolean) -> Unit,
    onLiveEnabled: (Boolean) -> Unit,
    onLiveOpacity: (Float) -> Unit,
    onLiveSpeed: (Float) -> Unit,
    onLiveSize: (Float) -> Unit,
    onLiveArea: (Float) -> Unit,
) {
    val firstRowFocus = remember { FocusRequester() }
    val tabFocus = Modifier.onFocusChanged {
        if (it.isFocused) {
            onContentFocusChanged(true)
            onTabFocusChanged(true)
        }
    }
    val rowFocus = Modifier.onFocusChanged {
        if (it.isFocused) {
            onContentFocusChanged(true)
            onTabFocusChanged(false)
        }
    }
    val noRight = rowFocus.then(Modifier.focusProperties { right = FocusRequester.Cancel })

    val enabled = ui?.danmakuEnabled ?: true
    val allowOverlap = ui?.danmakuAllowOverlap ?: false
    val opacity = ui?.danmakuOpacity ?: 0.9f
    val speed = ui?.danmakuSpeed ?: 1f
    val size = ui?.danmakuTextSize ?: 16f
    val area = ui?.danmakuArea ?: 1f
    val stroke = ui?.danmakuStroke ?: true
    val max = ui?.danmakuMaxOnScreen ?: 0
    val shieldLevel = ui?.danmakuShieldLevel ?: 0
    val showScroll = ui?.danmakuShowScroll ?: true
    val showTop = ui?.danmakuShowTop ?: true
    val showBottom = ui?.danmakuShowBottom ?: true
    val liveEnabled = ui?.liveDanmakuEnabled ?: true
    val liveOpacity = ui?.liveDanmakuOpacity ?: 0.9f
    val liveSpeed = ui?.liveDanmakuSpeed ?: 1f
    val liveSize = ui?.liveDanmakuTextSize ?: 16f
    val liveArea = ui?.liveDanmakuArea ?: 1f

    val tabRects = remember { mutableStateMapOf<Int, Rect>() }
    var tabOrigin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).onGloballyPositioned { tabOrigin = it.positionInRoot() }) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DanmakuSectionTab(
            text = "视频弹幕",
            selected = section == 0,
            focusRequester = firstFocus,
            downFocus = firstRowFocus,
            modifier = Modifier.focusProperties {
                up = backFocus
                right = liveTabFocus
                left = leftFocus
            }.then(tabFocus).onGloballyPositioned { tabRects[0] = it.boundsInRoot() },
            onClick = {
                onSectionChange(0)
                runCatching { firstFocus.requestFocus() }
            },
        )
        DanmakuSectionTab(
            text = "直播弹幕",
            selected = section == 1,
            focusRequester = liveTabFocus,
            downFocus = firstRowFocus,
            modifier = Modifier.focusProperties {
                up = backFocus
                right = FocusRequester.Cancel
                left = firstFocus
            }.then(tabFocus).onGloballyPositioned { tabRects[1] = it.boundsInRoot() },
            onClick = {
                onSectionChange(1)
                runCatching { liveTabFocus.requestFocus() }
            },
        )
    }
    DuoSlidingIndicator(
        bounds = tabRects[section],
        containerOrigin = tabOrigin,
        color = DuoPalette.Pink,
        modifier = Modifier.align(Alignment.TopStart),
        height = 2.dp,
        horizontalInset = 10.dp,
        bottomInset = 5.dp,
    )
    }
    Spacer(Modifier.height(8.dp))

    if (section == 0) {
        SettingsSwitchRow(
            title = "默认显示弹幕",
            subtitle = "视频播放时沿用上次开关",
            checked = enabled,
            focusRequester = firstRowFocus,
            modifier = Modifier.focusProperties {
                up = firstFocus
                right = FocusRequester.Cancel
            }.then(rowFocus),
            onToggle = { onEnabled(!enabled) },
        )
        SettingsValueRow(
            title = "泳道满时",
            value = if (allowOverlap) "允许重叠" else "丢弃超出（不重叠）",
            options = listOf(
                DuoChoiceOption(
                    label = "丢弃超出（不重叠）",
                    selected = !allowOverlap,
                ),
                DuoChoiceOption(
                    label = "允许重叠",
                    selected = allowOverlap,
                ),
            ),
            onSelect = { index -> onAllowOverlap(index == 1) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "不透明度",
            value = "${(opacity * 100).toInt()}%",
            options = danmakuOpacityOptions.map { value ->
                DuoChoiceOption(
                    label = "${(value * 100).toInt()}%",
                    selected = kotlin.math.abs(value - opacity) < 0.01f,
                )
            },
            onSelect = { index -> onOpacity(danmakuOpacityOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "速度",
            value = speedLabel(speed),
            options = danmakuSpeedOptions.map { value ->
                DuoChoiceOption(
                    label = speedLabel(value),
                    selected = kotlin.math.abs(value - speed) < 0.01f,
                )
            },
            onSelect = { index -> onSpeed(danmakuSpeedOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "字号",
            value = sizeLabel(size),
            options = danmakuSizeOptions.map { value ->
                DuoChoiceOption(
                    label = sizeLabel(value),
                    selected = kotlin.math.abs(value - size) < 0.01f,
                )
            },
            onSelect = { index -> onSize(danmakuSizeOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "显示区域",
            value = areaLabel(area),
            options = danmakuAreaOptions.map { value ->
                DuoChoiceOption(
                    label = areaLabel(value),
                    selected = kotlin.math.abs(value - area) < 0.01f,
                )
            },
            onSelect = { index -> onArea(danmakuAreaOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "弹幕描边",
            value = if (stroke) "有描边" else "无描边",
            options = listOf(
                DuoChoiceOption(label = "有描边", selected = stroke),
                DuoChoiceOption(label = "无描边", selected = !stroke),
            ),
            onSelect = { index -> onStroke(index == 0) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "屏蔽等级",
            value = if (shieldLevel <= 0) "不过滤" else "等级 $shieldLevel",
            options = (0..10).map { level ->
                DuoChoiceOption(
                    label = if (level <= 0) "不过滤" else "等级 $level",
                    selected = level == shieldLevel,
                )
            },
            onSelect = { index -> onShieldLevel(index) },
            modifier = noRight,
        )
        SettingsSwitchRow(
            title = "滚动弹幕",
            subtitle = "横向滚动",
            checked = showScroll,
            modifier = noRight,
            onToggle = { onShowScroll(!showScroll) },
        )
        SettingsSwitchRow(
            title = "顶部弹幕",
            subtitle = "固定在顶部",
            checked = showTop,
            modifier = noRight,
            onToggle = { onShowTop(!showTop) },
        )
        SettingsSwitchRow(
            title = "底部弹幕",
            subtitle = "固定在底部",
            checked = showBottom,
            modifier = noRight,
            onToggle = { onShowBottom(!showBottom) },
        )
        SettingsValueRow(
            title = "同屏上限",
            value = if (max <= 0) "不限" else "$max",
            options = danmakuMaxOptions.map { value ->
                DuoChoiceOption(
                    label = if (value <= 0) "不限" else "$value",
                    selected = value == max,
                )
            },
            onSelect = { index -> onMax(danmakuMaxOptions[index]) },
            modifier = noRight,
        )
        SettingsInfoRow(
            title = "屏蔽词",
            value = "播放控制台 · 播放设置内编辑",
            modifier = noRight,
        )
        SettingsInfoRow(
            title = "正则屏蔽",
            value = "播放控制台 · 弹幕过滤内编辑",
            modifier = noRight,
        )
        SettingsInfoRow(
            title = "屏蔽用户",
            value = "播放控制台 · 弹幕过滤内编辑",
            modifier = noRight,
        )
        Spacer(Modifier.height(10.dp))
        SettingsInfoRow(
            title = "同步位置",
            value = "视频播放控制台",
            modifier = bottomModifier.then(noRight),
        )
    } else {
        SettingsSwitchRow(
            title = "默认显示弹幕",
            subtitle = "直播弹幕独立开关",
            checked = liveEnabled,
            focusRequester = firstRowFocus,
            modifier = Modifier.focusProperties {
                up = liveTabFocus
                right = FocusRequester.Cancel
            }.then(rowFocus),
            onToggle = { onLiveEnabled(!liveEnabled) },
        )
        SettingsValueRow(
            title = "不透明度",
            value = "${(liveOpacity * 100).toInt()}%",
            options = danmakuOpacityOptions.map { value ->
                DuoChoiceOption(
                    label = "${(value * 100).toInt()}%",
                    selected = kotlin.math.abs(value - liveOpacity) < 0.01f,
                )
            },
            onSelect = { index -> onLiveOpacity(danmakuOpacityOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "速度",
            value = speedLabel(liveSpeed),
            options = danmakuSpeedOptions.map { value ->
                DuoChoiceOption(
                    label = speedLabel(value),
                    selected = kotlin.math.abs(value - liveSpeed) < 0.01f,
                )
            },
            onSelect = { index -> onLiveSpeed(danmakuSpeedOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "字号",
            value = sizeLabel(liveSize),
            options = danmakuSizeOptions.map { value ->
                DuoChoiceOption(
                    label = sizeLabel(value),
                    selected = kotlin.math.abs(value - liveSize) < 0.01f,
                )
            },
            onSelect = { index -> onLiveSize(danmakuSizeOptions[index]) },
            modifier = noRight,
        )
        SettingsValueRow(
            title = "显示区域",
            value = areaLabel(liveArea),
            options = danmakuAreaOptions.map { value ->
                DuoChoiceOption(
                    label = areaLabel(value),
                    selected = kotlin.math.abs(value - liveArea) < 0.01f,
                )
            },
            onSelect = { index -> onLiveArea(danmakuAreaOptions[index]) },
            modifier = noRight,
        )
        Spacer(Modifier.height(10.dp))
        SettingsInfoRow(
            title = "屏蔽词 / 同屏上限",
            value = "直播弹幕不提供",
            modifier = noRight,
        )
        Spacer(Modifier.height(10.dp))
        SettingsInfoRow(
            title = "同步位置",
            value = "直播控制台 · 弹幕设置",
            modifier = bottomModifier.then(noRight),
        )
    }
}

@Composable
private fun DanmakuSectionTab(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    downFocus: FocusRequester,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusProperties { down = downFocus }
            .duoFocusRing(RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .duoClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            color = if (selected) DuoPalette.Pink else DuoPalette.Secondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun StorageSettings(
    total: Int,
    completed: Int,
    bytes: Long,
    searchHistoryCount: Int,
    downloadDir: String,
    hasCustomDir: Boolean,
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
    clearFocus: FocusRequester,
    clearAllFocus: FocusRequester,
    clearSearchFocus: FocusRequester,
    clearCacheFocus: FocusRequester,
    onClearCompleted: () -> Unit,
    onClearAll: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearImageCache: () -> Unit,
    onPickDownloadDir: () -> Unit,
    onResetDownloadDir: () -> Unit,
) {
    SettingsSection("下载")
    SettingsInfoRow(
        title = "已下载",
        value = "$completed 个已完成 / 共 $total 个",
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
    )
    SettingsInfoRow("占用空间", formatBytes(bytes))
    SettingsActionRow(
        title = "下载目录",
        subtitle = downloadDir,
        onClick = onPickDownloadDir,
    )
    if (hasCustomDir) {
        SettingsActionRow(
            title = "恢复默认下载目录",
            subtitle = "新的下载保存到应用私有目录",
            onClick = onResetDownloadDir,
        )
    }
    Spacer(Modifier.height(10.dp))
    SettingsSection("清理")
    SettingsActionRow(
        title = "清除已完成下载",
        subtitle = if (completed > 0) "删除 $completed 个文件，无法恢复" else "暂无已完成的下载",
        danger = true,
        enabled = completed > 0,
        focusRequester = clearFocus,
        onClick = onClearCompleted,
    )
    SettingsActionRow(
        title = "清除全部下载",
        subtitle = if (total > 0) "删除全部 $total 个任务和本地文件" else "暂无下载",
        danger = true,
        enabled = total > 0,
        focusRequester = clearAllFocus,
        onClick = onClearAll,
    )
    SettingsActionRow(
        title = "清除搜索历史",
        subtitle = if (searchHistoryCount > 0) "$searchHistoryCount 条本地记录" else "暂无搜索历史",
        enabled = searchHistoryCount > 0,
        focusRequester = clearSearchFocus,
        onClick = onClearSearchHistory,
    )
    SettingsActionRow(
        title = "清除图片缓存",
        subtitle = "封面和头像的磁盘/内存缓存",
        modifier = bottomModifier,
        focusRequester = clearCacheFocus,
        onClick = onClearImageCache,
    )
}

@Composable
private fun AboutSettings(
    firstFocus: FocusRequester,
    backFocus: FocusRequester,
    bottomModifier: Modifier,
    onOpenRepository: () -> Unit,
    onOpenIssues: () -> Unit,
    updateViewModel: UpdateViewModel?,
    onOpenUpdate: () -> Unit,
) {
    val vm = updateViewModel
    val updateState = if (vm != null) vm.state.collectAsState().value else null
    val updateInfo = if (vm != null) vm.available.collectAsState().value else null
    val checking = updateState is UpdateUiState.Checking
    val updateHint = when (val current = updateState) {
        is UpdateUiState.Checking -> "正在检查更新…"
        is UpdateUiState.Downloading -> "正在下载更新…"
        is UpdateUiState.Ready -> "安装包已就绪"
        is UpdateUiState.NeedsPermission -> "需要安装权限"
        is UpdateUiState.Installing -> "正在安装…"
        is UpdateUiState.Error -> if (current.kind == UpdateErrorKind.CHECK) {
            "检查失败，点击重试"
        } else {
            "更新失败，点击查看"
        }
        is UpdateUiState.Latest -> "已是最新版本 v${BuildConfig.VERSION_NAME}"
        else -> null
    }
    val autoCheck = AppSettings.autoCheckUpdate

    SettingsSection("关于 Bili-Duo")
    SettingsInfoRow(
        title = "版本",
        value = "v${BuildConfig.VERSION_NAME}",
        focusRequester = firstFocus,
        modifier = settingsTopEdge(backFocus),
    )
    SettingsInfoRow("状态", "测试版 RC")
    SettingsSection("更新")
    SettingsActionRow(
        title = "检查更新",
        subtitle = when {
            updateInfo != null -> "发现 v${updateInfo.versionName} · 点击查看更新"
            updateHint != null -> updateHint
            vm == null -> "更新组件未初始化"
            else -> "检查国内源与 GitHub 上的最新版本"
        },
        icon = Icons.Outlined.Refresh,
        enabled = vm != null,
        onClick = {
            if (!checking && vm != null) {
                if (updateInfo != null) onOpenUpdate() else vm.check(manual = true)
            }
        },
        trailing = {
            when {
                checking -> CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = DuoPalette.Pink,
                    strokeWidth = 2.dp,
                )
                updateInfo != null -> UpdatePill()
            }
        },
    )
    SettingsSwitchRow(
        title = "打开应用时自动检查更新",
        subtitle = "启动后静默检查；发现新版本在左侧栏提示",
        checked = autoCheck,
        onToggle = {
            val next = !AppSettings.autoCheckUpdate
            AppSettings.autoCheckUpdate = next
            if (next) vm?.autoCheckIfEnabled()
        },
    )
    SettingsActionRow(
        title = "开源仓库",
        subtitle = "github.com/0sour/bili-duo",
        icon = Icons.Outlined.Language,
        onClick = onOpenRepository,
    )
    SettingsInfoRow("许可证", "MIT License · NOTICE · DanmakuFlameMaster (Apache-2.0)")
    SettingsInfoRow("上游", "bilibili-pure-apk（MIT）")
    Spacer(Modifier.height(10.dp))
    SettingsSection("反馈")
    SettingsActionRow(
        title = "GitHub Issues",
        subtitle = "问题反馈与功能建议",
        icon = Icons.Outlined.Language,
        modifier = bottomModifier,
        onClick = onOpenIssues,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = "更新只访问 bili-duo.sourden.xyz 和 GitHub Releases；不会连接 BiliPure 上游。",
        color = DuoPalette.Tertiary,
        fontSize = 10.sp,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        color = DuoPalette.Tertiary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    val rowBg by animateColorAsState(
        targetValue = when {
            !focused -> DuoPalette.Surface
            DuoTheme.colors.isDark -> DuoPalette.SurfaceHigh
            else -> DuoTheme.colors.selectionFill
        },
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsSwitchBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .then(if (DuoTheme.colors.isDark) Modifier else Modifier.border(
                1.dp, DuoTheme.colors.outline, RoundedCornerShape(8.dp)
            ))
            .onFocusChanged { focused = it.isFocused }
            .duoClickable(enabled = true, interactionSource = pressSource, onClick = onToggle)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = DuoPalette.Text, fontSize = 12.sp)
            Text(
                text = subtitle,
                color = DuoPalette.Tertiary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SwitchVisual(checked)
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    vip: Boolean = false,
    options: List<DuoChoiceOption>? = null,
    onSelect: ((Int) -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val localRowFocus = remember { FocusRequester() }
    val rowFocus = focusRequester ?: localRowFocus
    val choiceController = LocalDuoChoiceController.current
    val pressSource = remember { MutableInteractionSource() }
    val rowBg by animateColorAsState(
        targetValue = when {
            !focused -> DuoPalette.Surface
            DuoTheme.colors.isDark -> DuoPalette.SurfaceHigh
            else -> DuoTheme.colors.selectionFill
        },
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsValueBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .then(
                if (focusRequester != null) {
                    Modifier.focusRequester(focusRequester)
                } else {
                    Modifier.focusRequester(localRowFocus)
                }
            )
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource)
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .then(if (DuoTheme.colors.isDark) Modifier else Modifier.border(
                1.dp, DuoTheme.colors.outline, RoundedCornerShape(8.dp)
            ))
            .onFocusChanged { focused = it.isFocused }
            .duoClickable(enabled = true, interactionSource = pressSource) {
                if (options != null && onSelect != null && choiceController != null) {
                    choiceController.show(
                        DuoChoiceRequest(
                            title = title,
                            options = options,
                            returnFocus = rowFocus,
                            onSelect = onSelect,
                        )
                    )
                } else {
                    onClick?.invoke()
                }
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, color = DuoPalette.Text, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(text = value, color = DuoPalette.Pink, fontSize = 11.sp)
        if (vip) {
            Spacer(Modifier.width(5.dp))
            DuoVipBadge(compact = true)
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = DuoPalette.Tertiary,
            modifier = Modifier.size(0.dp),
        )
    }
}

@Composable
private fun SettingsInfoRow(
    title: String,
    value: String,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val rowBg by animateColorAsState(
        targetValue = when {
            !focused -> DuoPalette.Surface
            DuoTheme.colors.isDark -> DuoPalette.SurfaceHigh
            else -> DuoTheme.colors.selectionFill
        },
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsInfoBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .then(if (DuoTheme.colors.isDark) Modifier else Modifier.border(
                1.dp, DuoTheme.colors.outline, RoundedCornerShape(8.dp)
            ))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, color = DuoPalette.Text, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            text = value,
            color = DuoPalette.Secondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    danger: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressSource = remember { MutableInteractionSource() }
    val rowBg by animateColorAsState(
        targetValue = when {
            !focused -> DuoPalette.Surface
            DuoTheme.colors.isDark -> DuoPalette.SurfaceHigh
            else -> DuoTheme.colors.selectionFill
        },
        animationSpec = tween(DuoMotion.STATE_MS),
        label = "settingsActionBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .duoFocusRing(RoundedCornerShape(8.dp))
            .duoPressEffect(pressSource, enabled)
            .clip(RoundedCornerShape(8.dp))
            .background(rowBg)
            .then(if (DuoTheme.colors.isDark) Modifier else Modifier.border(
                1.dp, DuoTheme.colors.outline, RoundedCornerShape(8.dp)
            ))
            .onFocusChanged { focused = it.isFocused }
            .duoClickable(enabled = enabled, interactionSource = pressSource, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (danger) DuoPalette.Error else DuoPalette.Secondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) {
                    if (danger) DuoPalette.Error else DuoPalette.Text
                } else {
                    DuoPalette.Tertiary
                },
                fontSize = 12.sp,
            )
            Text(
                text = subtitle,
                color = DuoPalette.Tertiary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun UpdatePill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(DuoPalette.Pink)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "更新",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SwitchVisual(checked: Boolean) {
    Box(
        modifier = Modifier
            .width(38.dp)
            .height(22.dp)
            .clip(CircleShape)
            .background(if (checked) DuoPalette.Pink else DuoPalette.SurfaceHighest),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) DuoPalette.OnPink else DuoPalette.Secondary),
        )
    }
}

private fun speedLabel(value: Float): String = when {
    value <= 0.8f -> "0.7×"
    value <= 1.2f -> "1.0×"
    value <= 1.6f -> "1.4×"
    else -> "1.8×"
}

private fun sizeLabel(value: Float): String = when {
    value <= 14f -> "小"
    value <= 18f -> "标准"
    value <= 22f -> "大"
    else -> "特大"
}

private fun areaLabel(value: Float): String = when {
    value <= 0.4f -> "1/4"
    value <= 0.65f -> "1/2"
    value <= 0.9f -> "3/4"
    else -> "全屏"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> String.format(java.util.Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
