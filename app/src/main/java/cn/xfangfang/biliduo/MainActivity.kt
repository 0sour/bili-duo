package cn.xfangfang.biliduo

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.widget.Toast
import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.hardware.input.InputManager
import android.util.Log
import android.view.Display
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import cn.xfangfang.biliduo.data.download.DownloadLocation
import cn.xfangfang.biliduo.duo.DuoImeState
import cn.xfangfang.biliduo.data.local.PendingReportManager
import cn.xfangfang.biliduo.data.repository.BilibiliRepository
import cn.xfangfang.biliduo.duo.BottomUiBridge
import cn.xfangfang.biliduo.duo.DuoOverlay
import cn.xfangfang.biliduo.duo.BackSource
import cn.xfangfang.biliduo.duo.HomeExit
import cn.xfangfang.biliduo.duo.DuoSessionViewModel
import cn.xfangfang.biliduo.duo.InputRouter
import cn.xfangfang.biliduo.duo.SecondScreenController
import cn.xfangfang.biliduo.duo.SingleScreenKeepAliveService
import cn.xfangfang.biliduo.ui.channel.ChannelScreen
import cn.xfangfang.biliduo.ui.detail.DetailScreen
import cn.xfangfang.biliduo.ui.detail.NoteScreen
import cn.xfangfang.biliduo.ui.downloads.DownloadsScreen
import cn.xfangfang.biliduo.ui.dynamic.DynamicScreen
import cn.xfangfang.biliduo.data.local.GamepadDevices
import cn.xfangfang.biliduo.data.local.GamepadStyle
import cn.xfangfang.biliduo.data.local.SingleScreenHost
import cn.xfangfang.biliduo.data.local.GamepadStyleStore
import cn.xfangfang.biliduo.ui.duo.DuoFocusController
import cn.xfangfang.biliduo.ui.duo.DuoMotion
import cn.xfangfang.biliduo.ui.duo.DuoModeBar
import cn.xfangfang.biliduo.ui.duo.LocalDuoHostWindow
import cn.xfangfang.biliduo.ui.duo.DuoRail
import cn.xfangfang.biliduo.ui.duo.DuoShoulderDispatcher
import cn.xfangfang.biliduo.ui.duo.GamepadStyleSetupOverlay
import cn.xfangfang.biliduo.ui.duo.rememberDuoRailFocusState
import cn.xfangfang.biliduo.ui.favorites.FavoritesScreen
import cn.xfangfang.biliduo.ui.following.FollowingListScreen
import cn.xfangfang.biliduo.ui.follows.MyFollowsScreen
import cn.xfangfang.biliduo.ui.history.HistoryScreen
import cn.xfangfang.biliduo.ui.watchlater.WatchLaterScreen
import cn.xfangfang.biliduo.ui.home.HomeScreen
import cn.xfangfang.biliduo.ui.live.LiveConsoleScreen
import cn.xfangfang.biliduo.ui.login.LoginScreen
import cn.xfangfang.biliduo.ui.messages.MessageScreen
import cn.xfangfang.biliduo.ui.messages.MessageViewModel
import cn.xfangfang.biliduo.ui.messages.PrivateChatScreen
import cn.xfangfang.biliduo.ui.messages.PrivateMessagesScreen
import cn.xfangfang.biliduo.ui.navigation.Routes
import cn.xfangfang.biliduo.ui.navigation.Screen
import cn.xfangfang.biliduo.ui.pgc.PgcTimelineScreen
import cn.xfangfang.biliduo.ui.player.PlayerConsoleScreen
import cn.xfangfang.biliduo.ui.player.PlayerController
import cn.xfangfang.biliduo.BuildConfig
import cn.xfangfang.biliduo.ui.common.DuoEmptyState
import cn.xfangfang.biliduo.ui.common.ImageZoomMotion
import cn.xfangfang.biliduo.ui.player.PlayerScreen
import cn.xfangfang.biliduo.ui.player.PlayerViewModel
import cn.xfangfang.biliduo.ui.player.PlaybackSource
import cn.xfangfang.biliduo.ui.pgc.PgcIndexScreen
import cn.xfangfang.biliduo.ui.pgc.PgcIndexType
import cn.xfangfang.biliduo.ui.profile.ProfileScreen
import cn.xfangfang.biliduo.ui.search.SearchScreen
import cn.xfangfang.biliduo.ui.top.TopScreenHost
import cn.xfangfang.biliduo.ui.top.TopScreenViewModel
import cn.xfangfang.biliduo.ui.top.TopAmbientUi
import cn.xfangfang.biliduo.ui.top.TopDynamicReaderUi
import cn.xfangfang.biliduo.ui.top.TopPanelUi
import cn.xfangfang.biliduo.ui.top.TopPersonUi
import cn.xfangfang.biliduo.ui.top.TopPreviewUi
import cn.xfangfang.biliduo.ui.settings.SettingsScreen
import cn.xfangfang.biliduo.ui.update.UpdateOverlay
import cn.xfangfang.biliduo.ui.update.UpdateViewModel
import cn.xfangfang.biliduo.data.local.AppSettings
import cn.xfangfang.biliduo.ui.theme.BilibiliPureTheme
import cn.xfangfang.biliduo.ui.theme.DuoTheme
import cn.xfangfang.biliduo.ui.theme.THEME_MANUAL
import cn.xfangfang.biliduo.ui.theme.rememberDuoDarkTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val downloadDirLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) DownloadLocation.setTreeUri(this, uri)
        }

    private val openDownloadsRequest = MutableStateFlow(0)

    private val playerViewModel: PlayerViewModel by viewModels()
    private val duoSession: DuoSessionViewModel by viewModels()
    private val topScreenViewModel: TopScreenViewModel by viewModels()
    private val updateViewModel: UpdateViewModel by viewModels()
    private val bottomUiBridge = BottomUiBridge()
    private lateinit var playerController: PlayerController
    private lateinit var inputRouter: InputRouter
    private var sonyL2Down = false
    private var sonyR2Down = false

    private lateinit var secondScreen: SecondScreenController
    private var secondScreenAvailable by mutableStateOf(false)

    /**
     * Bumped when the user swaps the panels. Both MainScreen hosts (Activity and
     * Presentation) read it; the newly composed one navigates back to Profile
     * since that is where the swap button lives.
     */
    private val swapRestoreSerial = mutableIntStateOf(-1)
    private var bottomSingleBackPending = false
    private var keepAliveRunning = false

    private lateinit var inputManager: InputManager
    private val gamepadListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshGamepadConnection()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshGamepadConnection()
        override fun onInputDeviceChanged(deviceId: Int) = refreshGamepadConnection()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The stock launcher on the bottom panel starts activities on Display 2.
        // The dual-screen layout needs the Activity on Display 0 (only the
        // secondary panel can host the Presentation), so move to the default
        // display and drop this bottom-panel instance. See rehomeToDefaultDisplay.
        if (rehomeToDefaultDisplay()) return
        // Launcher shortcut ("双屏启动 · 上/下屏控制") forces the layout for
        // this launch and is persisted, so a later normal launch keeps it.
        if (savedInstanceState == null) {
            applyDisplayControlIntent(intent)
            intent?.removeExtra(EXTRA_DISPLAY_CONTROL)
        }
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        playerController = PlayerController(
            context = this,
            viewModel = playerViewModel,
            scope = lifecycleScope,
        )
        lifecycleScope.launch {
            DownloadLocation.pickRequests.collect { downloadDirLauncher.launch(null) }
        }
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("disable_progress_report", false) == true) {
            playerController.setProgressReportingEnabled(false)
        }
        inputRouter = InputRouter(
            session = duoSession,
            bridge = bottomUiBridge,
        )
        inputManager = getSystemService(InputManager::class.java)
        inputManager.registerInputDeviceListener(gamepadListener, null)
        refreshGamepadConnection()

        fun toggleDisplaySwap() {
            val next = !AppSettings.displaySwapped
            AppSettings.displaySwapped = next
            secondScreen.setVideoOnly(next)
            bottomUiBridge.setUseLocal(next)
            swapRestoreSerial.intValue++
            val serial = swapRestoreSerial.intValue
            // The Profile page is where the button lives. Both hosts are
            // recreated, so tell the new one to navigate back there. Clear the
            // token shortly after so a later window recreation starts at Home.
            lifecycleScope.launch {
                delay(2_000)
                if (swapRestoreSerial.intValue == serial) swapRestoreSerial.intValue = -1
            }
        }

        val mainContent: @Composable () -> Unit = {
            MainScreen(
                onExit = { finish() },
                openDownloadsRequest = openDownloadsRequest,
                dualScreen = true,
                playerViewModel = playerViewModel,
                playerController = playerController,
                duoSession = duoSession,
                updateViewModel = updateViewModel,
                displaySwapped = AppSettings.displaySwapped,
                displaySwapAvailable = secondScreenAvailable,
                onToggleDisplaySwap = { toggleDisplaySwap() },
                restoreProfileSerial = swapRestoreSerial.intValue,
                onTopVideoFocused = topScreenViewModel::onVideoFocused,
                onTopFocusCleared = topScreenViewModel::onFocusCleared,
                onTopPerson = topScreenViewModel::showPerson,
                onTopPanel = topScreenViewModel::showPanel,
                onTopAmbient = topScreenViewModel::showAmbient,
                onTopDynamicReader = topScreenViewModel::showDynamicReader,
                onTopIdle = topScreenViewModel::showIdle,
            )
        }
        val singleContent: @Composable () -> Unit = {
            MainScreen(
                onExit = { finish() },
                openDownloadsRequest = openDownloadsRequest,
                dualScreen = false,
                singleScreen = true,
                playerViewModel = playerViewModel,
                playerController = playerController,
                duoSession = duoSession,
                updateViewModel = updateViewModel,
                displaySwapAvailable = false,
            )
        }
        val topContent: @Composable () -> Unit = {
            TopScreenHost(
                controller = playerController,
                viewModel = topScreenViewModel,
                playerViewModel = playerViewModel,
            )
        }
        secondScreen = SecondScreenController(
            activity = this,
            content = {
                when {
                    AppSettings.singleScreen &&
                        AppSettings.singleScreenHost == SingleScreenHost.BOTTOM ->
                        singleContent()
                    AppSettings.singleScreen -> Unit
                    AppSettings.displaySwapped -> topContent()
                    else -> mainContent()
                }
            },
            onBack = { duoSession.handleBackKey(it) },
            onAvailabilityChanged = { secondScreenAvailable = it },
            onDecorViewChanged = { view ->
                bottomUiBridge.attach(view)
                if (view != null &&
                    (!AppSettings.displaySwapped || AppSettings.singleScreen)
                ) {
                    duoSession.requestFocus()
                }
                if (view != null &&
                    AppSettings.singleScreen &&
                    AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
                ) {
                    scheduleBottomSingleBack()
                }
            },
        )
        secondScreenAvailable = secondScreen.hasSecondaryDisplay()
        val bottomSingle = AppSettings.singleScreen &&
            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
        secondScreen.setEnabled(!AppSettings.singleScreen || bottomSingle)
        secondScreen.setSingleUiMode(bottomSingle)
        secondScreen.setVideoOnly(!AppSettings.singleScreen && AppSettings.displaySwapped)
        bottomUiBridge.setUseLocal(!AppSettings.singleScreen && AppSettings.displaySwapped)
        requestNotificationPermissionIfNeeded()
        updateViewModel.autoCheckIfEnabled()
        handleOpenDownloadsIntent(intent)
        lifecycleScope.launch {
            val pending = PendingReportManager(getSharedPreferences("bili_prefs", MODE_PRIVATE))
            BilibiliRepository().flushPendingReports(pending)
        }
        setContent {
            BilibiliPureTheme(darkTheme = rememberDuoDarkTheme()) {
                CompositionLocalProvider(LocalDuoHostWindow provides window) {
                    val singleScreen = AppSettings.singleScreen
                    val singleHost = AppSettings.singleScreenHost
                    val useSingleUi = singleScreen || !secondScreenAvailable
                    LaunchedEffect(singleScreen, singleHost, secondScreenAvailable) {
                        val hostBottom = singleScreen && singleHost == SingleScreenHost.BOTTOM
                        secondScreen.setEnabled(!singleScreen || hostBottom)
                        secondScreen.setSingleUiMode(hostBottom)
                        secondScreen.setVideoOnly(
                            !singleScreen && AppSettings.displaySwapped
                        )
                        bottomUiBridge.setUseLocal(
                            !singleScreen && AppSettings.displaySwapped
                        )
                        // The shared player is enabled when its host is the whole
                        // single screen, or when the bottom UI drives it in dual.
                        playerController.setEnabled(useSingleUi || secondScreenAvailable)
                        updateKeepAliveService(singleScreen && hostBottom)
                    }
                    val singleOnBottom = singleScreen &&
                        singleHost == SingleScreenHost.BOTTOM &&
                        secondScreenAvailable
                    LaunchedEffect(singleOnBottom) {
                        if (singleOnBottom) {
                            // The Presentation may already be showing (dual ->
                            // bottom single); onDecorViewChanged only fires when
                            // it is created/shown, so park here too.
                            delay(500L)
                            if (::secondScreen.isInitialized && secondScreen.isShowing) {
                                scheduleBottomSingleBack()
                            }
                        }
                    }
                    when {
                        // Bottom single: the Presentation owns the UI; keep the
                        // top panel black so a game can run there.
                        singleOnBottom -> Box(Modifier.fillMaxSize())
                        !useSingleUi -> {
                            // With a second display the two windows swap roles:
                            // video on top + UI below by default, or UI on top +
                            // video below.
                            if (AppSettings.displaySwapped) mainContent() else topContent()
                        }
                        else -> singleContent()
                    }
                }
            }
        }
        // When the UI runs in the Activity (swapped layout), key events still
        // pass through InputRouter; point the bridge at the Compose content.
        val contentRoot = findViewById<ViewGroup>(android.R.id.content)
        bottomUiBridge.attachLocal(contentRoot?.getChildAt(0) ?: contentRoot)
    }

    override fun onResume() {
        super.onResume()
        if (AppSettings.singleScreen &&
            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM &&
            ::secondScreen.isInitialized &&
            secondScreen.isShowing
        ) {
            scheduleBottomSingleBack()
        }
    }

    // Some handhelds dispatch system Home on the secondary display only.
    // The Presentation cannot move its owning task on display 0 by itself.
    private val homeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_CLOSE_SYSTEM_DIALOGS &&
                intent.getStringExtra("reason") == "homekey" &&
                !AppSettings.singleScreen && secondScreenAvailable
            ) moveTaskToBack(true)
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, homeReceiver, IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // onCreate may have bailed out after re-homing to the default display.
        // Single-screen mode keeps the Presentation disabled; the Activity owns
        // the whole UI and video.
        val bottomSingle = AppSettings.singleScreen &&
            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
        if (::secondScreen.isInitialized && (!AppSettings.singleScreen || bottomSingle)) {
            secondScreen.show()
        }
    }

    override fun onStop() {
        unregisterReceiver(homeReceiver)
        // Bottom-single keeps the UI (and playback) on the Presentation while
        // the top panel is used by another app. Hiding the window or pausing
        // here would defeat the whole mode.
        val bottomSingle = AppSettings.singleScreen &&
            AppSettings.singleScreenHost == SingleScreenHost.BOTTOM
        if (::playerController.isInitialized && !bottomSingle) playerController.onHostStop()
        if (::secondScreen.isInitialized && !bottomSingle) secondScreen.hide()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inputManager.isInitialized) {
            inputManager.unregisterInputDeviceListener(gamepadListener)
        }
        if (::secondScreen.isInitialized) secondScreen.release()
        if (::playerController.isInitialized) playerController.release()
        updateKeepAliveService(false)
        super.onDestroy()
    }

    /**
     * The built-in controls and a paired Xbox pad both expose SOURCE_GAMEPAD /
     * SOURCE_JOYSTICK. Only the mode-bar hint depends on this; touch always works.
     */
    private fun refreshGamepadConnection() {
        if (!::inputManager.isInitialized) return
        val hasGamepad = inputManager.inputDeviceIds.any { id ->
            val device = inputManager.getInputDevice(id) ?: return@any false
            val mask = InputDevice.SOURCE_GAMEPAD or
                InputDevice.SOURCE_JOYSTICK or
                InputDevice.SOURCE_DPAD
            device.sources and mask != 0
        }
        duoSession.setGamepadConnected(hasGamepad)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // A launcher tap on the bottom panel can move/deliver the task to
        // Display 2; send the UI back to the default display in that case.
        if (rehomeToDefaultDisplay(intent)) return
        handleOpenDownloadsIntent(intent)
        applyDisplayControlIntent(intent)
        intent.removeExtra(EXTRA_DISPLAY_CONTROL)
        setIntent(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (cn.xfangfang.biliduo.data.local.GamepadProbe.consume(event)) return true
        if (event.keyCode == KeyEvent.KEYCODE_HOME) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) moveTaskToBack(true)
            return true
        }
        // Single-screen mode owns the Activity window and uses Compose back
        // handling; the Presentation bridge does not exist, so don't swallow
        // keys here (system Back must reach the Activity dispatcher).
        if (!AppSettings.singleScreen &&
            secondScreenAvailable &&
            ::inputRouter.isInitialized &&
            inputRouter.dispatch(event)
        ) {
            return true
        }
        if ((AppSettings.singleScreen || !secondScreenAvailable) &&
            cn.xfangfang.biliduo.data.local.handleLocalFaceButton(event, { duoSession.handleBackKey(BackSource.GAMEPAD) }) {
                super.dispatchKeyEvent(it)
            }
        ) return true
        return super.dispatchKeyEvent(event)
    }

    /**
     * The active bottom-screen image viewer consumes the left stick here. This
     * is deliberately scoped to an open viewer and ignores HAT axes, so the
     * D-pad is never swallowed (the rc20 regression was Activity-wide generic
     * motion interception).
     */
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (handleSonyTriggerAxes(event)) return true
        if (ImageZoomMotion.active != null) {
            if (event.actionMasked == MotionEvent.ACTION_CANCEL) {
                ImageZoomMotion.reset()
            } else if (event.actionMasked == MotionEvent.ACTION_MOVE &&
                (event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
                    event.isFromSource(InputDevice.SOURCE_GAMEPAD))
            ) {
                val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                if (hatX == 0f && hatY == 0f) {
                    ImageZoomMotion.onStick(
                        event.getAxisValue(MotionEvent.AXIS_X),
                        event.getAxisValue(MotionEvent.AXIS_Y),
                    )
                    return true
                }
            }
        }
        return super.dispatchGenericMotionEvent(event)
    }

    /**
     * DualSense/DS4 expose L2/R2 as analog axes on Android instead of
     * KEYCODE_BUTTON_L2/R2. Convert only Sony trigger axes (vendor 0x054C) with
     * hysteresis into synthetic key events, never touching stick/HAT axes or
     * other devices (keeps the rc20 D-pad regression impossible).
     */
    private fun handleSonyTriggerAxes(event: MotionEvent): Boolean {
        if (!::inputRouter.isInitialized) return false
        if (!(event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
                event.isFromSource(InputDevice.SOURCE_GAMEPAD))
        ) return false
        val vendor = event.device?.vendorId ?: return false
        if (vendor != GamepadDevices.VENDOR_SONY) return false
        if (event.actionMasked == MotionEvent.ACTION_CANCEL) {
            var consumed = false
            if (sonyL2Down) {
                sonyL2Down = false
                dispatchSyntheticTrigger(event, KeyEvent.KEYCODE_BUTTON_L2, down = false)
                consumed = true
            }
            if (sonyR2Down) {
                sonyR2Down = false
                dispatchSyntheticTrigger(event, KeyEvent.KEYCODE_BUTTON_R2, down = false)
                consumed = true
            }
            return consumed
        }
        if (event.actionMasked != MotionEvent.ACTION_MOVE) return false
        val l = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE),
        )
        val r = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS),
        )
        var consumed = false
        val lDown = if (sonyL2Down) l > 0.35f else l > 0.55f
        if (lDown != sonyL2Down) {
            sonyL2Down = lDown
            dispatchSyntheticTrigger(event, KeyEvent.KEYCODE_BUTTON_L2, down = lDown)
            consumed = true
        }
        val rDown = if (sonyR2Down) r > 0.35f else r > 0.55f
        if (rDown != sonyR2Down) {
            sonyR2Down = rDown
            dispatchSyntheticTrigger(event, KeyEvent.KEYCODE_BUTTON_R2, down = rDown)
            consumed = true
        }
        return consumed
    }

    private fun dispatchSyntheticTrigger(event: MotionEvent, keyCode: Int, down: Boolean) {
        val now = SystemClock.uptimeMillis()
        val keyEvent = KeyEvent(
            now,
            now,
            if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP,
            keyCode,
            0,
            0,
            event.deviceId,
            0,
            0,
            InputDevice.SOURCE_GAMEPAD,
        )
        if (AppSettings.singleScreen) {
            bottomUiBridge.dispatch(keyEvent)
        } else if (secondScreenAvailable) {
            inputRouter.dispatch(keyEvent)
        }
    }

    private fun handleOpenDownloadsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false) == true) {
            openDownloadsRequest.value++
        }
    }

    /**
     * Bottom-single leaves the top panel to the launcher/game. The Activity must
     * stay alive because it owns the Presentation, so park the task in the
     * background once the bottom UI is up instead of covering the top with black.
     */
    private fun updateKeepAliveService(bottomSingle: Boolean) {
        val intent = Intent(this, SingleScreenKeepAliveService::class.java)
        if (bottomSingle) {
            if (!keepAliveRunning) {
                keepAliveRunning = runCatching {
                    ContextCompat.startForegroundService(this, intent)
                }.isSuccess
            }
        } else if (keepAliveRunning) {
            stopService(intent)
            keepAliveRunning = false
        }
    }

    private fun scheduleBottomSingleBack() {
        if (bottomSingleBackPending) return
        bottomSingleBackPending = true
        window.decorView.postDelayed({
            bottomSingleBackPending = false
            if (AppSettings.singleScreen &&
                AppSettings.singleScreenHost == SingleScreenHost.BOTTOM &&
                ::secondScreen.isInitialized &&
                secondScreen.isShowing
            ) {
                moveTaskToBack(true)
            }
        }, 650L)
    }

    /**
     * Static launcher shortcuts pass "display_control=bottom|top". The value is
     * persisted, so the next normal launch keeps the last chosen layout.
     */
    private fun applyDisplayControlIntent(intent: Intent?) {
        val single = intent?.getStringExtra(EXTRA_SINGLE_SCREEN_CONTROL)
        if (single != null) {
            if (single == SINGLE_SCREEN_CONTROL_OFF) {
                AppSettings.singleScreen = false
            } else {
                AppSettings.singleScreen = true
                AppSettings.singleScreenHost =
                    if (single == SINGLE_SCREEN_CONTROL_BOTTOM) {
                        SingleScreenHost.BOTTOM
                    } else {
                        SingleScreenHost.TOP
                    }
            }
            intent.removeExtra(EXTRA_SINGLE_SCREEN_CONTROL)
        }
        val mode = intent?.getStringExtra(EXTRA_DISPLAY_CONTROL) ?: return
        val swapped = mode == DISPLAY_CONTROL_TOP
        if (AppSettings.displaySwapped == swapped) return
        AppSettings.displaySwapped = swapped
        if (::secondScreen.isInitialized) {
            secondScreen.setVideoOnly(swapped && !AppSettings.singleScreen)
            bottomUiBridge.setUseLocal(swapped && !AppSettings.singleScreen)
        }
    }

    /**
     * RP Duo's bottom-panel launcher starts our task on Display 2. The
     * dual-screen design needs the Activity on the default display so the
     * secondary panel can host the UI Presentation, so relaunch on Display 0 and
     * finish this instance. EXTRA_REHOMED prevents a relaunch loop if the device
     * still places us on the secondary display; in that case the app falls back
     * to the single-screen UI there instead of showing a Presentation on the
     * same panel.
     */
    private fun rehomeToDefaultDisplay(source: Intent? = intent): Boolean {
        val current = currentDisplayId()
        if (current == Display.DEFAULT_DISPLAY) return false
        val base = source ?: intent ?: return false
        if (base.getBooleanExtra(EXTRA_REHOMED, false)) {
            Log.w(TAG, "Still on display $current after re-home; single-screen fallback")
            return false
        }
        val relaunch = Intent(base).apply {
            // Force a fresh task. Reusing the task that lives on Display 2 would
            // just deliver the intent back to this instance (and singleTask
            // cannot create the new task at all), leaving the UI on the panel.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            putExtra(EXTRA_REHOMED, true)
        }
        val optionsBuilder = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            optionsBuilder.setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        }
        val options = optionsBuilder.toBundle()
        return runCatching {
            startActivity(relaunch, options)
            finish()
            true
        }.onFailure {
            Log.w(TAG, "Unable to re-home from display $current", it)
        }.getOrDefault(false)
    }

    private fun currentDisplayId(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.displayId ?: Display.DEFAULT_DISPLAY
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.displayId
        }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        private const val TAG = "BiliDuo/MainActivity"

        const val EXTRA_OPEN_DOWNLOADS = "open_downloads"

        /** Must match app/src/main/res/xml/shortcuts.xml. */
        const val EXTRA_DISPLAY_CONTROL = "display_control"
        const val EXTRA_SINGLE_SCREEN_CONTROL = "single_screen_control"
        const val SINGLE_SCREEN_CONTROL_TOP = "top"
        const val SINGLE_SCREEN_CONTROL_BOTTOM = "bottom"
        const val SINGLE_SCREEN_CONTROL_OFF = "off"
        const val DISPLAY_CONTROL_BOTTOM = "bottom"
        const val DISPLAY_CONTROL_TOP = "top"

        /** Internal guard so a failed display re-home cannot loop. */
        private const val EXTRA_REHOMED = "rehomed_to_default_display"
    }
}

private fun duoPageHint(route: String?, style: GamepadStyle): String? = when (route) {
    Screen.Home.route ->
        "${style.actionLabel} 刷新 · L1/R1 切标签 · L2/R2 直播/排行分区"
    Screen.Search.route ->
        "L1/R1 切类型 · L2/R2 排序 · ${style.confirmLabel} 输入/播放"
    Screen.Dynamic.route ->
        "L1/R1 全部/视频/图文 · L2/R2 UP 筛选 · ${style.actionLabel} 点赞/复制"
    Screen.Message.route ->
        "L1/R1 切分类 · ${style.confirmLabel} 打开视频"
    Routes.PRIVATE_MESSAGES ->
        "方向键浏览 · ${style.confirmLabel} 打开会话 · ${style.backLabel} 返回"
    Routes.PRIVATE_CHAT ->
        "方向键浏览消息 · ${style.backLabel} 返回"
    Screen.Profile.route -> "${style.confirmLabel} 进入"
    Routes.HISTORY -> "${style.confirmLabel} 播放"
    Routes.WATCH_LATER -> "${style.confirmLabel} 播放 · 移除按钮"
    Routes.MY_FOLLOWS -> "L1/R1 番剧/影视 · ${style.confirmLabel} 播放"
    Routes.FAVORITES -> "${style.confirmLabel} 打开/播放"
    Routes.FOLLOWING -> "${style.confirmLabel} 进入 UP 主空间"
    Routes.DOWNLOADS -> "L1/R1 切筛选 · ${style.confirmLabel} 播放/展开"
    Routes.SETTINGS ->
        "↑/↓ 分类 · → 进入 · ← 回分类 · L1/R1 切分类"
    Routes.LOGIN -> "${style.confirmLabel} 输入/刷新二维码 · ${style.backLabel} 收键盘"
    Routes.CHANNEL -> "L1/R1 视频/合集 · ${style.confirmLabel} 播放/进入"
    Routes.PLAYER, Routes.PLAYER_CID, Routes.DOWNLOAD_PLAY, Routes.PGC_PLAYER ->
        "START 播放/暂停 · SELECT 设置 · ${style.actionLabel} 弹幕 · L1/R1 切栏 · L2/R2 快进退"
    Routes.PGC_INDEX ->
        "L1/R1 索引类型 · ${style.confirmLabel} 筛选/进入 · ${style.backLabel} 返回"
    Routes.PGC_TIMELINE ->
        "方向键浏览 · ${style.confirmLabel} 进入番剧 · ${style.backLabel} 返回"
    Routes.LIVE_PLAYER -> "START 播放/暂停 · SELECT 弹幕设置 · ${style.actionLabel} 弹幕 · L1/R1 切栏"
    Routes.DETAIL, Routes.NOTE -> "方向键移动 · ${style.confirmLabel} 播放/进入"
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    onExit: () -> Unit,
    openDownloadsRequest: StateFlow<Int> = MutableStateFlow(0),
    dualScreen: Boolean = false,
    singleScreen: Boolean = false,
    playerViewModel: PlayerViewModel = viewModel(),
    playerController: PlayerController? = null,
    duoSession: DuoSessionViewModel = viewModel(),
    updateViewModel: UpdateViewModel? = null,
    displaySwapped: Boolean = false,
    displaySwapAvailable: Boolean = false,
    onToggleDisplaySwap: () -> Unit = {},
    restoreProfileSerial: Int = -1,
    onTopVideoFocused: (TopPreviewUi) -> Unit = {},
    onTopFocusCleared: () -> Unit = {},
    onTopPerson: (TopPersonUi) -> Unit = {},
    onTopPanel: (TopPanelUi) -> Unit = {},
    onTopAmbient: (TopAmbientUi) -> Unit = {},
    onTopDynamicReader: (TopDynamicReaderUi) -> Unit = {},
    onTopIdle: () -> Unit = {},
) {
    val navController = rememberNavController()
    // After a display swap the host is recreated and its fresh NavController
    // starts at Home. Return to Profile so the swap button stays reachable.
    var restoredSwapSerial by rememberSaveable { mutableStateOf(-1) }
    LaunchedEffect(restoreProfileSerial, navController) {
        if (restoreProfileSerial >= 0 && restoredSwapSerial != restoreProfileSerial) {
            restoredSwapSerial = restoreProfileSerial
            // Let NavHost attach its graph before restoring the page.
            delay(120)
            runCatching {
                navController.navigate(Screen.Profile.route) { launchSingleTop = true }
            }
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val railFocusState = rememberDuoRailFocusState()
    val isDarkTheme = DuoTheme.colors.isDark
    var showGamepadSetup by remember {
        mutableStateOf(!singleScreen && !GamepadStyleStore.hasChosen())
    }
    val gamepadStyle by GamepadStyleStore.style.collectAsState()
    val updateInfo = updateViewModel?.available?.collectAsState()?.value
    val overlay by duoSession.overlay.collectAsState()
    val messageViewModel: MessageViewModel = viewModel()
    val messageState by messageViewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        // The rail badge should appear without opening the message center.
        // Poll only while the UI is resumed; the app pauses in the background.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                messageViewModel.refreshUnread()
                delay(60_000L)
            }
        }
    }

    val keyboard = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (!imeVisible) DuoImeState.shown = false
    }
    DisposableEffect(duoSession) {
        duoSession.setImeBackHandler(hide = { keyboard?.hide() })
        onDispose { duoSession.setImeBackHandler(null) }
    }


    LaunchedEffect(currentDestination?.route) {
        when (currentDestination?.route) {
            null, Routes.PLAYER, Routes.LIVE_PLAYER -> Unit
            Screen.Home.route, Screen.Search.route -> onTopIdle()
            else -> onTopFocusCleared()
        }
    }

    val openDownloadsTrigger by openDownloadsRequest.collectAsState()
    var handledOpenDownloads by remember { mutableStateOf(0) }
    LaunchedEffect(openDownloadsTrigger) {
        if (openDownloadsTrigger != handledOpenDownloads) {
            handledOpenDownloads = openDownloadsTrigger
            navController.navigate(Routes.DOWNLOADS) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val exitGate = remember { HomeExit() }
    val context = LocalContext.current
    DisposableEffect(lifecycleOwner, currentDestination?.route, overlay) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) exitGate.reset()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exitGate.reset()
        }
    }
    LaunchedEffect(navController, duoSession) {
        var lastPop: Long? = null
        var prompt: Toast? = null
        duoSession.backRequests.collect { source ->
            val now = SystemClock.uptimeMillis()
            // Ignore keys during a page pop, without throttling the second press at Home.
            if (lastPop?.let { now - it < 220L } == true) return@collect
            if (navController.previousBackStackEntry != null) {
                lastPop = now
                exitGate.reset()
                navController.popBackStack()
            } else if (navController.currentDestination?.route == Screen.Home.route) {
                prompt?.cancel()
                if (exitGate.shouldExit(source, now, DuoFocusController.interactionEpoch())) {
                    onExit()
                } else {
                    val label = GamepadStyleStore.current().backLabel
                    prompt = Toast.makeText(context, "再按一次 $label 退出应用", Toast.LENGTH_SHORT)
                    prompt?.show()
                }
            }
        }
    }

    BackHandler { duoSession.handleBackKey() }

    // Keep the rail for every browse page, including Profile's secondary
    // screens; only immersive player/login routes hide it. This avoids the
    // layout jump/flash when navigating in and out of a player.
    val showRail = when (currentDestination?.route) {
        null -> true
        Routes.LOGIN,
        Routes.PLAYER,
        Routes.PLAYER_CID,
        Routes.DOWNLOAD_PLAY,
        Routes.PGC_PLAYER,
        Routes.LIVE_PLAYER -> false
        else -> true
    }
    val railWidth by animateDpAsState(
        targetValue = if (showRail) 64.dp else 0.dp,
        animationSpec = tween(durationMillis = DuoMotion.RAIL_MS),
        label = "duoRailWidth",
    )

    fun finishGamepadSetup(style: GamepadStyle) {
        GamepadStyleStore.save(style)
        showGamepadSetup = false
        // The overlay owned focus; hand it back to the rail so the next
        // direction/confirm press has a predictable target.
        railFocusState.beginNavigation(currentDestination?.route ?: Screen.Home.route)
    }

    Scaffold(
        bottomBar = {
            if (!singleScreen) {
                DuoModeBar(
                    session = duoSession,
                    enabled = dualScreen,
                    pageHint = duoPageHint(currentDestination?.route, gamepadStyle),
                )
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Any deliberate key or touch means the user is done with the
                // rail; release the focus lock before the event is handled.
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    DuoFocusController.notifyUserInteraction()
                    val railOwnsFocus = railFocusState.railHasFocus
                    val fromRailWithRight = railOwnsFocus && event.key == Key.DirectionRight
                    railFocusState.release()
                    if (fromRailWithRight && DuoFocusController.requestPrimary()) {
                        return@onPreviewKeyEvent true
                    }
                    // While the rail owns focus the page root is outside the
                    // focus tree, so forward shoulder shortcuts to it.
                    railOwnsFocus && DuoShoulderDispatcher.dispatch(event.key)
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press) {
                                DuoFocusController.notifyUserInteraction()
                                railFocusState.release()
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .width(railWidth)
                    .fillMaxHeight()
                    .clipToBounds(),
            ) {
                if (railWidth > 0.dp) {
                    DuoRail(
                        currentRoute = currentDestination?.route,
                        focusState = railFocusState,
                        showUpdateBadge = updateInfo != null,
                        onUpdateClick = {
                            railFocusState.release()
                            duoSession.openAppOverlay(DuoOverlay.UPDATE)
                        },
                        onToggleTheme = {
                            AppSettings.themeMode = THEME_MANUAL
                            AppSettings.manualDark = !isDarkTheme
                        },
                        onNavigate = { screen ->
                            // Navigating back to the start destination with
                            // saveState+restoreState can restore the stack we
                            // just saved (e.g. Profile), so the Home rail item
                            // only focused without changing pages. Pop instead.
                            if (screen == Screen.Home) {
                                val popped = navController.popBackStack(
                                    Screen.Home.route,
                                    inclusive = false,
                                )
                                if (!popped) {
                                    navController.navigate(Screen.Home.route) {
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            }
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.weight(1f),
                enterTransition = {
                    fadeIn(tween(DuoMotion.PAGE_MS)) +
                        slideInVertically(tween(DuoMotion.PUSH_MS)) { it / 12 }
                },
                exitTransition = { fadeOut(tween(DuoMotion.FOCUS_MS)) },
                popEnterTransition = {
                    fadeIn(tween(DuoMotion.PAGE_MS)) +
                        slideInVertically(tween(DuoMotion.PAGE_MS)) { -it / 24 }
                },
                // A slide-out pop can be left half-finished by rapid B
                // presses, leaving an empty NavHost. Fade is idempotent.
                popExitTransition = { fadeOut(tween(DuoMotion.FOCUS_MS)) },
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        onVideoClick = { bvid ->
                            navController.navigate(Routes.player(bvid))
                        },
                        onPgcClick = { seasonId ->
                            navController.navigate(Routes.pgc(seasonId))
                        },
                        onPgcIndexClick = { typeOrdinal ->
                            navController.navigate(Routes.pgcIndex(typeOrdinal))
                        },
                        onPgcTimelineClick = {
                            navController.navigate(Routes.PGC_TIMELINE)
                        },
                        onLiveClick = { roomId ->
                            navController.navigate(Routes.live(roomId))
                        },
                        onVideoFocused = onTopVideoFocused,
                        onFocusCleared = onTopFocusCleared,
                        onTopAmbient = onTopAmbient,
                        session = duoSession,
                    )
                }

                composable(
                    route = Routes.PGC_INDEX,
                    arguments = listOf(navArgument("indexType") { type = NavType.IntType }),
                ) { backStackEntry ->
                    val typeOrdinal = backStackEntry.arguments?.getInt("indexType") ?: 0
                    PgcIndexScreen(
                        initialType = PgcIndexType.fromOrdinal(typeOrdinal),
                        onBack = { navController.popBackStack() },
                        onPgcClick = { seasonId ->
                            navController.navigate(Routes.pgc(seasonId))
                        },
                        onVideoFocused = onTopVideoFocused,
                        onFocusCleared = onTopFocusCleared,
                        onTopAmbient = onTopAmbient,
                        session = duoSession,
                    )
                }

                composable(Routes.PGC_TIMELINE) {
                    PgcTimelineScreen(
                        onBack = { navController.popBackStack() },
                        onPgcClick = { seasonId ->
                            navController.navigate(Routes.pgc(seasonId))
                        },
                        onTopAmbient = onTopAmbient,
                        onFocusCleared = onTopFocusCleared,
                        session = duoSession,
                    )
                }

                composable(Screen.Dynamic.route) {
                    DynamicScreen(                        onVideoClick = { bvid ->
                            navController.navigate(Routes.player(bvid))
                        },
                        onLogin = { navController.navigate(Routes.LOGIN) },
                        session = duoSession,
                        onVideoFocused = onTopVideoFocused,
                        onFocusCleared = onTopFocusCleared,
                        onDynamicReader = onTopDynamicReader,
                        onTopAmbient = onTopAmbient,
                    )
                }

                composable(Screen.Message.route) {
                    MessageScreen(
                        onBack = { navController.popBackStack() },
                        onLogin = { navController.navigate(Routes.LOGIN) },
                        onOpenVideo = { bvid ->
                            navController.navigate(Routes.player(bvid))
                        },
                        onTopAmbient = onTopAmbient,
                        onFocusCleared = onTopFocusCleared,
                        session = duoSession,
                        viewModel = messageViewModel,
                    )
                }

                composable(Routes.PRIVATE_MESSAGES) {
                    PrivateMessagesScreen(
                        onBack = { navController.popBackStack() },
                        onLogin = { navController.navigate(Routes.LOGIN) },
                        onOpenChat = { talkerId, title ->
                            navController.navigate(Routes.privateChat(talkerId, title))
                        },
                        onTopAmbient = onTopAmbient,
                        onFocusCleared = onTopFocusCleared,
                    )
                }

                composable(
                    route = Routes.PRIVATE_CHAT,
                    arguments = listOf(
                        navArgument("talkerId") { type = NavType.LongType },
                        navArgument("title") { type = NavType.StringType },
                    ),
                ) { backStackEntry ->
                    val talkerId = backStackEntry.arguments?.getLong("talkerId")
                        ?: return@composable
                    val title = backStackEntry.arguments?.getString("title").orEmpty()
                    PrivateChatScreen(
                        talkerId = talkerId,
                        title = title,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Screen.Search.route) {
                    SearchScreen(
                        onVideoClick = { bvid ->
                            navController.navigate(Routes.player(bvid))
                        },
                        onUserClick = { mid ->
                            navController.navigate(Routes.channel(mid))
                        },
                        onPgcClick = { seasonId ->
                            navController.navigate(Routes.pgc(seasonId))
                        },
                        onArticleClick = { cvid ->
                            navController.navigate(Routes.note(cvid.toString()))
                        },
                        onLiveClick = { roomId ->
                            navController.navigate(Routes.live(roomId))
                        },
                        onBack = { navController.popBackStack() },
                        onVideoFocused = onTopVideoFocused,
                        onUserFocused = onTopPerson,
                        onFocusCleared = onTopFocusCleared,
                        onTopAmbient = onTopAmbient,
                    )
                }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onLoginClick = { navController.navigate(Routes.LOGIN) },
                    onHistoryClick = { navController.navigate(Routes.HISTORY) },
                    onWatchLaterClick = { navController.navigate(Routes.WATCH_LATER) },
                    onMessagesClick = { navController.navigate(Screen.Message.route) },
                    onPrivateMessagesClick = { navController.navigate(Routes.PRIVATE_MESSAGES) },
                    onMyFollowsClick = { navController.navigate(Routes.MY_FOLLOWS) },
                    onFavoritesClick = { navController.navigate(Routes.FAVORITES) },
                    onFollowingClick = { navController.navigate(Routes.FOLLOWING) },
                    onDownloadsClick = { navController.navigate(Routes.DOWNLOADS) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    messageUnread = messageState.unread,
                    onTopPerson = onTopPerson,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                    displaySwapped = displaySwapped,
                    displaySwapAvailable = displaySwapAvailable,
                    onToggleDisplaySwap = onToggleDisplaySwap,
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("bvid") { type = NavType.StringType })
            ) { backStackEntry ->
                val bvid = backStackEntry.arguments?.getString("bvid") ?: return@composable
                DetailScreen(
                    bvid = bvid,
                    onBack = { navController.popBackStack() },
                    onPlay = { b -> navController.navigate(Routes.player(b)) },
                    onUploaderClick = { mid -> navController.navigate(Routes.channel(mid)) },
                    onUserClick = { mid -> navController.navigate(Routes.channel(mid)) },
                    onCollectionVideoClick = { b -> navController.navigate(Routes.detail(b)) },
                    onOpenNote = { cvid -> navController.navigate(Routes.note(cvid)) }
                )
            }

            composable(
                route = Routes.PLAYER,
                arguments = listOf(navArgument("bvid") { type = NavType.StringType }),
            ) { backStackEntry ->
                val bvid = backStackEntry.arguments?.getString("bvid") ?: return@composable
                if (playerController != null) {
                    PlayerConsoleScreen(
                        bvid = bvid,
                        controller = playerController,
                        vm = playerViewModel,
                        session = duoSession,
                        singleScreen = singleScreen,
                        onBack = { navController.popBackStack() },
                        source = PlaybackSource.ONLINE,
                        onUploaderClick = { navController.navigate(Routes.channel(it)) },
                    )
                } else {
                    PlayerScreen(
                        bvid = bvid,
                        onBack = { navController.popBackStack() },
                        vm = playerViewModel,
                        source = PlaybackSource.ONLINE,
                    )
                }
            }

            composable(
                route = Routes.PLAYER_CID,
                arguments = listOf(
                    navArgument("bvid") { type = NavType.StringType },
                    navArgument("cid") { type = NavType.LongType }
                ),
            ) { backStackEntry ->
                val bvid = backStackEntry.arguments?.getString("bvid") ?: return@composable
                val cid = backStackEntry.arguments?.getLong("cid") ?: 0L
                if (playerController != null) {
                    PlayerConsoleScreen(
                        bvid = bvid,
                        controller = playerController,
                        vm = playerViewModel,
                        session = duoSession,
                        singleScreen = singleScreen,
                        onBack = { navController.popBackStack() },
                        startCid = if (cid != 0L) cid else null,
                        source = PlaybackSource.ONLINE,
                        onUploaderClick = { navController.navigate(Routes.channel(it)) },
                    )
                } else {
                    PlayerScreen(
                        bvid = bvid,
                        onBack = { navController.popBackStack() },
                        vm = playerViewModel,
                        startCid = if (cid != 0L) cid else null,
                        source = PlaybackSource.ONLINE,
                    )
                }
            }

            composable(
                route = Routes.PGC_PLAYER,
                arguments = listOf(navArgument("seasonId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val seasonId = backStackEntry.arguments?.getLong("seasonId") ?: return@composable
                if (playerController != null) {
                    PlayerConsoleScreen(
                        bvid = "",
                        controller = playerController,
                        vm = playerViewModel,
                        session = duoSession,
                        singleScreen = singleScreen,
                        onBack = { navController.popBackStack() },
                        pgcSeasonId = seasonId,
                        onUploaderClick = { navController.navigate(Routes.channel(it)) },
                    )
                } else {
                    DuoEmptyState(
                        title = "此内容需要下屏控制台",
                        hint = "当前设备未检测到第二块屏幕。番剧/影视播放只在双屏模式下提供。",
                        actionText = "返回",
                        onAction = { navController.popBackStack() },
                    )
                }
            }

            composable(
                route = Routes.LIVE_PLAYER,
                arguments = listOf(navArgument("roomId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getLong("roomId") ?: 0L
                if (playerController != null) {
                    LiveConsoleScreen(
                        roomId = roomId,
                        controller = playerController,
                        vm = playerViewModel,
                        session = duoSession,
                        singleScreen = singleScreen,
                        onBack = { navController.popBackStack() },
                    )
                } else {
                    DuoEmptyState(
                        title = "此内容需要下屏控制台",
                        hint = "当前设备未检测到第二块屏幕。直播播放与实时弹幕只在双屏模式下提供。",
                        actionText = "返回",
                        onAction = { navController.popBackStack() },
                    )
                }
            }

            composable(
                route = Routes.DOWNLOAD_PLAY,
                arguments = listOf(
                    navArgument("bvid") { type = NavType.StringType },
                    navArgument("cid") { type = NavType.LongType }
                ),
            ) { backStackEntry ->
                val bvid = backStackEntry.arguments?.getString("bvid") ?: return@composable
                val cid = backStackEntry.arguments?.getLong("cid") ?: 0L
                if (playerController != null) {
                    PlayerConsoleScreen(
                        bvid = bvid,
                        controller = playerController,
                        vm = playerViewModel,
                        session = duoSession,
                        singleScreen = singleScreen,
                        onBack = { navController.popBackStack() },
                        startCid = if (cid != 0L) cid else null,
                        source = PlaybackSource.LOCAL,
                        onUploaderClick = { navController.navigate(Routes.channel(it)) },
                    )
                } else {
                    PlayerScreen(
                        bvid = bvid,
                        onBack = { navController.popBackStack() },
                        vm = playerViewModel,
                        startCid = if (cid != 0L) cid else null,
                        source = PlaybackSource.LOCAL,
                    )
                }
            }

            composable(route = Routes.LOGIN) {
                LoginScreen(
                    onBack = { navController.popBackStack() },
                    // Profile stays on the back stack and refreshes on ON_RESUME,
                    // so pushing a duplicate Profile destination is unnecessary.
                    onLoginSuccess = { navController.popBackStack() },
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.HISTORY) {
                HistoryScreen(
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid ->
                        navController.navigate(Routes.player(bvid))
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onVideoFocused = onTopVideoFocused,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.WATCH_LATER) {
                WatchLaterScreen(
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid ->
                        if (bvid.isNotBlank()) navController.navigate(Routes.player(bvid))
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onHome = {
                        navController.popBackStack(Screen.Home.route, inclusive = false)
                    },
                    onVideoFocused = onTopVideoFocused,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.MY_FOLLOWS) {
                MyFollowsScreen(
                    onBack = { navController.popBackStack() },
                    onPgcClick = { seasonId ->
                        navController.navigate(Routes.pgc(seasonId))
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onHome = {
                        navController.popBackStack(Screen.Home.route, inclusive = false)
                    },
                    onVideoFocused = onTopVideoFocused,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                )
            }

            composable(route = Routes.FAVORITES) {
                FavoritesScreen(
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid ->
                        navController.navigate(Routes.player(bvid))
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onVideoFocused = onTopVideoFocused,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.FOLLOWING) {
                FollowingListScreen(
                    onBack = { navController.popBackStack() },
                    onUploaderClick = { mid ->
                        navController.navigate(Routes.channel(mid))
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                    onTopPerson = onTopPerson,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.DOWNLOADS) {
                DownloadsScreen(
                    onBack = { navController.popBackStack() },
                    onPlay = { bvid, cid ->
                        navController.navigate(Routes.downloadPlay(bvid, cid))
                    },
                    onBrowse = {
                        navController.popBackStack(Screen.Home.route, inclusive = false)
                    },
                    onVideoFocused = onTopVideoFocused,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }

            composable(route = Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onTopPanel = onTopPanel,
                    session = duoSession,
                    playerViewModel = playerViewModel,
                    updateViewModel = updateViewModel,
                    onOpenUpdate = { duoSession.openAppOverlay(DuoOverlay.UPDATE) },
                )
            }

            composable(
                route = Routes.NOTE,
                arguments = listOf(navArgument("cvid") { type = NavType.StringType })
            ) { backStackEntry ->
                val cvid = backStackEntry.arguments?.getString("cvid") ?: return@composable
                NoteScreen(
                    cvid = cvid,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.CHANNEL,
                arguments = listOf(navArgument("mid") { type = NavType.LongType })
            ) { backStackEntry ->
                val mid = backStackEntry.arguments?.getLong("mid") ?: return@composable
                ChannelScreen(
                    mid = mid,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { bvid ->
                        navController.navigate(Routes.player(bvid))
                    },
                    onVideoFocused = onTopVideoFocused,
                    onTopPerson = onTopPerson,
                    onFocusCleared = onTopFocusCleared,
                    onTopAmbient = onTopAmbient,
                    session = duoSession,
                )
            }
        }
            if (showGamepadSetup) {
                GamepadStyleSetupOverlay(
                    onChoose = { style -> finishGamepadSetup(style) },
                    onSkip = { finishGamepadSetup(GamepadStyle.XBOX) },
                    session = duoSession,
                )
            }
        }
        cn.xfangfang.biliduo.ui.common.DuoConfirmGhostHost()
        val updateVm = updateViewModel
        if (overlay == DuoOverlay.UPDATE && updateVm != null) {
            UpdateOverlay(
                viewModel = updateVm,
                session = duoSession,
                onClose = {
                    duoSession.closeOverlay()
                    // The sheet can open from Settings or the rail badge. Return
                    // focus to the rail on rail routes; on secondary routes the
                    // rail lock is not applicable, so restore the page primary.
                    railFocusState.beginNavigation(
                        currentDestination?.route ?: Screen.Home.route
                    )
                    DuoFocusController.requestPrimary()
                },
            )
        }
    }
}
}
