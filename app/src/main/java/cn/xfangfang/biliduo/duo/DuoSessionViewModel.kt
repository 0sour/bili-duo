package cn.xfangfang.biliduo.duo

import androidx.lifecycle.ViewModel
import cn.xfangfang.biliduo.BuildConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DuoMode {
    /** No player session: the bottom UI owns input. */
    BROWSE,

    /** Player is active: the bottom console focus tree owns all input. */
    PLAYER,

    /** A bottom-screen modal (quality/speed/exit) owns input. */
    OVERLAY,
}

enum class DuoOverlay {
    QUALITY,
    SPEED,
    VOLUME,
    /** Playback settings: danmaku and subtitle options. */
    SETTINGS,
    /** Live-room danmaku size/opacity/speed/area. */
    LIVE_DANMAKU_SETTINGS,
    DANMAKU_SEND,
    COMMENT_SEND,
    COMMENT_DELETE,
    DOWNLOAD,
    COIN,
    FAVORITE,
    IMAGE,
    /** Official-channel guidance for VIP-only content; no in-app purchase. */
    VIP_GUIDE,
    /** App-level update sheet, available while browsing (not only in a player). */
    UPDATE,
}

/**
 * Activity-scoped input/session state shared by the top Activity and the bottom
 * Presentation. It deliberately contains no Android View references so it can
 * outlive the bottom display being hidden.
 */
class DuoSessionViewModel : ViewModel() {

    private val _mode = MutableStateFlow(DuoMode.BROWSE)
    val mode: StateFlow<DuoMode> = _mode.asStateFlow()

    private val _overlay = MutableStateFlow<DuoOverlay?>(null)
    val overlay: StateFlow<DuoOverlay?> = _overlay.asStateFlow()

    /** Page-local hint override (e.g. dynamic reader/gallery). */
    private val _hintOverride = MutableStateFlow<String?>(null)
    val hintOverride: StateFlow<String?> = _hintOverride.asStateFlow()

    fun setHintOverride(hint: String?) {
        _hintOverride.value = hint
    }

    private val _playerActive = MutableStateFlow(false)
    val playerActive: StateFlow<Boolean> = _playerActive.asStateFlow()

    private val _backRequests = MutableSharedFlow<BackSource>(extraBufferCapacity = 2)
    val backRequests: SharedFlow<BackSource> = _backRequests.asSharedFlow()

    private val _focusEpoch = MutableStateFlow(0)
    val focusEpoch: StateFlow<Int> = _focusEpoch.asStateFlow()

    private val _gamepadConnected = MutableStateFlow(true)
    val gamepadConnected: StateFlow<Boolean> = _gamepadConnected.asStateFlow()

    /** Updated from MainActivity's InputDeviceListener; only drives the mode bar hint. */
    fun setGamepadConnected(connected: Boolean) {
        if (_gamepadConnected.value == connected) return
        _gamepadConnected.value = connected
        log("gamepad connected=$connected")
        if (connected) _focusEpoch.value++
    }

    /** Called when the player console enters composition. */
    fun onPlayerEntered() {
        _playerActive.value = true
        _overlay.value = null
        _mode.value = DuoMode.PLAYER
        log("onPlayerEntered")
    }

    /** Called when the player console leaves composition. */
    fun onPlayerExited() {
        _playerActive.value = false
        _overlay.value = null
        _mode.value = DuoMode.BROWSE
        log("onPlayerExited")
    }

    /** Open a bottom modal. Input ownership moves to OVERLAY until it is closed. */
    fun openOverlay(overlay: DuoOverlay) {
        if (!_playerActive.value) return
        if (_overlay.value == overlay) return
        _overlay.value = overlay
        _mode.value = DuoMode.OVERLAY
    }

    /**
     * Open an app-level modal while browsing. Player overlays still require an
     * active player; the update sheet is reachable from Settings and the rail.
     */
    fun openAppOverlay(overlay: DuoOverlay) {
        if (_overlay.value == overlay) return
        _overlay.value = overlay
        _mode.value = DuoMode.OVERLAY
    }

    /** B / close: return to the player console focus tree. */
    fun closeOverlay() {
        if (_overlay.value == null) return
        overlayBackInterceptor = null
        _overlay.value = null
        _mode.value = if (_playerActive.value) DuoMode.PLAYER else DuoMode.BROWSE
    }

    private var overlayBackInterceptor: (() -> Boolean)? = null

    /**
     * Lets a screen consume B while an overlay is open, e.g. to leave an inline
     * text editor without closing the whole sheet. Returning true keeps the
     * overlay open.
     */
    fun setOverlayBackInterceptor(interceptor: (() -> Boolean)?) {
        overlayBackInterceptor = interceptor
    }

    fun handleOverlayBack(): Boolean = overlayBackInterceptor?.invoke() == true

    private var backInterceptor: (() -> Boolean)? = null

    /**
     * Lets the current screen consume B before the NavHost pops a destination.
     * Used by in-screen confirm cards (e.g. logout), which live in the same
     * window as the rest of the bottom UI and therefore can receive routed keys.
     */
    fun setBackInterceptor(interceptor: (() -> Boolean)?) {
        backInterceptor = interceptor
    }

    private var focusBackInterceptor: (() -> Boolean)? = null

    /**
     * Player consoles use this to move focus back inside the console before the
     * route pops. It runs after [setBackInterceptor], so an inline text field
     * (live chat) can still consume B first to hide the keyboard.
     */
    fun setFocusBackInterceptor(interceptor: (() -> Boolean)?) {
        focusBackInterceptor = interceptor
    }

    private var hideIme: (() -> Unit)? = null
    private var imeHiddenByBack = false

    /**
     * B must first dismiss the soft keyboard and keep focus on the field.
     *
     * Do not consult WindowInsets here: the bottom Presentation can report the
     * IME inset as visible on a cold start even when no input session exists,
     * which made the first Return press silently disappear. [DuoImeState] is
     * set by every field that actually opens the keyboard and is the source of
     * truth.
     */
    fun setImeBackHandler(hide: (() -> Unit)?) {
        hideIme = hide
    }

    fun handleImeBack(): Boolean {
        // After our own hide the Presentation may keep reporting IME insets as
        // visible; don't consume B again until a field asks for the IME.
        if (imeHiddenByBack) {
            if (!DuoImeState.shown) return false
            imeHiddenByBack = false
        }
        if (!DuoImeState.shown) return false
        hideIme?.invoke()
        DuoImeState.onHiddenByBack()
        imeHiddenByBack = true
        return true
    }

    /** Ask the bottom NavHost to pop one destination (B in player/browse). */
    fun requestBack(source: BackSource = BackSource.SYSTEM) {
        log("requestBack")
        if (handleImeBack()) return
        if (backInterceptor?.invoke() == true) return
        if (focusBackInterceptor?.invoke() == true) return
        _backRequests.tryEmit(source)
    }

    /**
     * System BACK / Return on the bottom display. The Presentation window owns
     * focus while the user is on the panel, so its key no longer reaches
     * MainActivity.dispatchKeyEvent -> InputRouter. Keep the same priority as
     * gamepad B: close the IME, then an open overlay, then a screen interceptor,
     * then pop the NavHost.
     */
    fun handleBackKey(source: BackSource = BackSource.SYSTEM) {
        if (overlay.value != null) {
            if (handleImeBack()) return
            if (!handleOverlayBack()) closeOverlay()
            return
        }
        requestBack(source)
    }

    /** Re-request focus after the Presentation window is shown again. */
    fun requestFocus() {
        _focusEpoch.value++
    }

    private fun log(message: String) {
        if (BuildConfig.DEBUG) println("DuoSession: $message")
    }
}
