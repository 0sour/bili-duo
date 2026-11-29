package cn.xfangfang.biliduo.ui.duo

import android.content.Context
import android.provider.Settings
import android.view.Window
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The window that hosts the current Compose tree: the Activity's window in
 * single-screen/top mode, or the Presentation window on the bottom display.
 * Player brightness gestures must change the display the app is on, not always
 * the default display.
 */
val LocalDuoHostWindow = staticCompositionLocalOf<Window?> { null }

/** Current brightness of the host display, 0.02..1.0. */
fun readWindowBrightness(window: Window?, context: Context): Float {
    val windowValue = window?.attributes?.screenBrightness ?: -1f
    if (windowValue >= 0f) return windowValue.coerceIn(0.02f, 1f)
    val system = runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128,
        ) / 255f
    }.getOrDefault(0.5f)
    return system.coerceIn(0.02f, 1f)
}

/** Apply brightness to the display that hosts this window only. */
fun applyWindowBrightness(window: Window?, value: Float) {
    val target = window ?: return
    val attrs = target.attributes
    attrs.screenBrightness = value.coerceIn(0.02f, 1f)
    target.attributes = attrs
}
