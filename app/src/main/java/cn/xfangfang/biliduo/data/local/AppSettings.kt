package cn.xfangfang.biliduo.data.local

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

enum class SingleScreenHost { TOP, BOTTOM }

object AppSettings {
    private const val PREFS_NAME = "bili_settings"
    private const val KEY_WIFI_ONLY_PLAYBACK = "wifi_only_playback"
    private const val KEY_WIFI_ONLY_DOWNLOAD = "wifi_only_download"
    private const val KEY_AUTO_DOWNGRADE_QUALITY = "auto_downgrade_quality"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_MANUAL_DARK = "manual_dark"
    private const val KEY_DISPLAY_SWAPPED = "display_swapped"
    private const val KEY_SINGLE_SCREEN = "single_screen_mode"
    private const val KEY_SINGLE_SCREEN_HOST = "single_screen_host"
    private const val KEY_UPDATE_PROMPTED_TAG = "update_prompted_tag"
    private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update"
    private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
    private const val KEY_SKIP_OPENING = "skip_opening"
    private const val KEY_SKIP_ENDING = "skip_ending"
    private const val KEY_HOLD_FAST_FORWARD = "hold_fast_forward"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_WIFI_ONLY_PLAYBACK)) {
            prefs.edit().putBoolean(KEY_WIFI_ONLY_PLAYBACK, true).apply()
        }
        if (!prefs.contains(KEY_WIFI_ONLY_DOWNLOAD)) {
            prefs.edit().putBoolean(KEY_WIFI_ONLY_DOWNLOAD, true).apply()
        }
        themeModeState = prefs.getInt(KEY_THEME_MODE, 0)
        manualDarkState = prefs.getBoolean(KEY_MANUAL_DARK, true)
        displaySwappedState = prefs.getBoolean(KEY_DISPLAY_SWAPPED, false)
        singleScreenState = prefs.getBoolean(KEY_SINGLE_SCREEN, false)
        singleScreenHostState = if (
            prefs.getString(KEY_SINGLE_SCREEN_HOST, "top") == "bottom"
        ) {
            SingleScreenHost.BOTTOM
        } else {
            SingleScreenHost.TOP
        }
        autoCheckUpdateState = prefs.getBoolean(KEY_AUTO_CHECK_UPDATE, true)
        autoPlayNextState = prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true)
        skipOpeningState = prefs.getBoolean(KEY_SKIP_OPENING, false)
        skipEndingState = prefs.getBoolean(KEY_SKIP_ENDING, false)
        holdFastForwardState = prefs.getBoolean(KEY_HOLD_FAST_FORWARD, true)
    }

    private var themeModeState by mutableIntStateOf(0)
    private var manualDarkState by androidx.compose.runtime.mutableStateOf(true)
    private var displaySwappedState by androidx.compose.runtime.mutableStateOf(false)
    private var singleScreenState by androidx.compose.runtime.mutableStateOf(false)
    private var singleScreenHostState by androidx.compose.runtime.mutableStateOf(
        SingleScreenHost.TOP
    )
    private var autoCheckUpdateState by androidx.compose.runtime.mutableStateOf(true)
    private var autoPlayNextState by androidx.compose.runtime.mutableStateOf(true)
    private var skipOpeningState by androidx.compose.runtime.mutableStateOf(false)
    private var skipEndingState by androidx.compose.runtime.mutableStateOf(false)
    private var holdFastForwardState by androidx.compose.runtime.mutableStateOf(true)

    var themeMode: Int
        get() = themeModeState
        set(value) {
            themeModeState = value
            prefs.edit().putInt(KEY_THEME_MODE, value).apply()
        }

    /** Last explicit light/dark choice; used by the rail quick toggle. */
    var manualDark: Boolean
        get() = manualDarkState
        set(value) {
            manualDarkState = value
            prefs.edit().putBoolean(KEY_MANUAL_DARK, value).apply()
        }

    /**
     * Dual-screen layout: false = video on the top panel, UI on the bottom;
     * true = UI on the top panel, video on the bottom. Stored as Compose state
     * so both window compositions switch together.
     */
    var displaySwapped: Boolean
        get() = displaySwappedState
        set(value) {
            displaySwappedState = value
            prefs.edit().putBoolean(KEY_DISPLAY_SWAPPED, value).apply()
        }

    /**
     * Run the whole app (including the player) on the Activity's display and
     * skip the bottom Presentation. Intended for "one screen runs a game, the
     * other watches video": the game gets the free panel.
     */
    var singleScreen: Boolean
        get() = singleScreenState
        set(value) {
            singleScreenState = value
            prefs.edit().putBoolean(KEY_SINGLE_SCREEN, value).apply()
        }

    /**
     * Which panel hosts the single-screen UI when [singleScreen] is true:
     * TOP = the Activity (current behaviour), BOTTOM = the Presentation, with a
     * black Activity so the top panel can run a game.
     */
    var singleScreenHost: SingleScreenHost
        get() = singleScreenHostState
        set(value) {
            singleScreenHostState = value
            prefs.edit()
                .putString(
                    KEY_SINGLE_SCREEN_HOST,
                    if (value == SingleScreenHost.BOTTOM) "bottom" else "top",
                )
                .apply()
        }

    var wifiOnlyPlayback: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY_PLAYBACK, true)
        set(value) = prefs.edit().putBoolean(KEY_WIFI_ONLY_PLAYBACK, value).apply()

    var wifiOnlyDownload: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY_DOWNLOAD, true)
        set(value) = prefs.edit().putBoolean(KEY_WIFI_ONLY_DOWNLOAD, value).apply()

    /**
     * Drop one network quality tier after repeated rebuffering, with a notice.
     * Off by default; picking a quality manually re-enables it for the session.
     */
    var autoDowngradeQuality: Boolean
        get() = prefs.getBoolean(KEY_AUTO_DOWNGRADE_QUALITY, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_DOWNGRADE_QUALITY, value).apply()

    /** Whether to check for a new Bili-Duo release after each app launch. */
    var autoCheckUpdate: Boolean
        get() = autoCheckUpdateState
        set(value) {
            autoCheckUpdateState = value
            prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATE, value).apply()
        }

    /** Play the next part/episode automatically when the current one ends. */
    var autoPlayNext: Boolean
        get() = autoPlayNextState
        set(value) {
            autoPlayNextState = value
            prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, value).apply()
        }

    /** Seek past the uploader/PGC opening marker on start. */
    var skipOpening: Boolean
        get() = skipOpeningState
        set(value) {
            skipOpeningState = value
            prefs.edit().putBoolean(KEY_SKIP_OPENING, value).apply()
        }

    /** Seek to the end when the ending marker starts. */
    var skipEnding: Boolean
        get() = skipEndingState
        set(value) {
            skipEndingState = value
            prefs.edit().putBoolean(KEY_SKIP_ENDING, value).apply()
        }

    /** Hold L2/R2 for continuous rewind / fast-forward. On by default. */
    var holdFastForward: Boolean
        get() = holdFastForwardState
        set(value) {
            holdFastForwardState = value
            prefs.edit().putBoolean(KEY_HOLD_FAST_FORWARD, value).apply()
        }

    /** Release tag of the update prompt the user last dismissed with "稍后". */
    var updatePromptedTag: String
        get() = prefs.getString(KEY_UPDATE_PROMPTED_TAG, "") ?: ""
        set(value) = prefs.edit().putString(KEY_UPDATE_PROMPTED_TAG, value).apply()

    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
