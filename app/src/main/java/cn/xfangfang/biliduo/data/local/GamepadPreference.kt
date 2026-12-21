package cn.xfangfang.biliduo.data.local

import android.content.SharedPreferences
import android.view.KeyEvent
import cn.xfangfang.biliduo.BilibiliApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The labels printed on the RP Duo face buttons and their physical layout.
 * They never change with the system "gamepad style" setting, so every UI
 * hint always shows the physical buttons: B confirm, A back, Y refresh,
 * X unbound. The style only decides how incoming keycodes are normalized.
 */
object GamepadLabels {
    const val CONFIRM = "B"
    const val BACK = "A"
    const val ACTION = "Y"
    const val UNBOUND = "X"
    const val FACE_LAYOUT = "左 Y · 右 A · 上 X · 下 B"

    // Sony layout: standard Android mapping: bottom ✕=A confirm, right ○=B
    // back, left □=X action, top △=Y unbound.
    const val DS_CONFIRM = "✕"
    const val DS_BACK = "○"
    const val DS_ACTION = "□"
    const val DS_UNBOUND = "△"
    const val DS_FACE_LAYOUT = "下 ✕ · 右 ○ · 左 □ · 上 △"
}

/**
 * The RP Duo handheld-style option changes which Android keycode each physical
 * face button emits. Actions stay on the physical positions:
 * bottom = confirm, right = back, left = refresh. Display labels are the
 * printed physical labels for Xbox/Retro; DS is for Sony controllers and uses
 * PlayStation symbols.
 */
enum class GamepadStyle(
    val storageValue: String,
    val label: String,
    val systemHint: String,
) {
    XBOX(
        storageValue = "xbox",
        label = "Xbox 模式",
        systemHint = "RP Duo 系统「手柄风格」为 Xbox 时选择",
    ),
    RETRO(
        storageValue = "retro",
        label = "Retro 模式",
        systemHint = "RP Duo 系统「手柄风格」为 Retro 时选择（系统调换 A/B、X/Y 键码）",
    ),
    DS(
        storageValue = "ds",
        label = "DS 模式",
        systemHint = "外接索尼 DualSense / DS4 时选择（✕ 确认 / ○ 返回）",
    );

    val isSony: Boolean get() = this == DS

    /** Labels for hints; Xbox/Retro share the physical RP Duo print. */
    val confirmLabel: String get() = if (isSony) GamepadLabels.DS_CONFIRM else GamepadLabels.CONFIRM
    val backLabel: String get() = if (isSony) GamepadLabels.DS_BACK else GamepadLabels.BACK
    val actionLabel: String get() = if (isSony) GamepadLabels.DS_ACTION else GamepadLabels.ACTION
    val unboundLabel: String get() = if (isSony) GamepadLabels.DS_UNBOUND else GamepadLabels.UNBOUND
    val faceLayout: String get() = if (isSony) GamepadLabels.DS_FACE_LAYOUT else GamepadLabels.FACE_LAYOUT

    /**
     * Normalize a face-button keycode to the canonical Xbox layout used by
     * all screen handlers. Retro emits the unflipped B/A/Y/X codes, so A/B
     * and X/Y are swapped here. XBox style is already flipped by the system;
     * normalizing it would invert the buttons. Non-face keys are untouched.
     */
    fun normalizeFaceKey(code: Int): Int {
        if (this != RETRO) return code
        return when (code) {
            KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
            KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
            KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
            KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
            else -> code
        }
    }

    companion object {
        fun fromStorage(value: String?): GamepadStyle? =
            entries.firstOrNull { it.storageValue == value }
    }
}

enum class GamepadDeviceKind { RP_DUO, SONY, XBOX_EXTERNAL, UNKNOWN }

object GamepadDevices {
    const val VENDOR_RP_DUO = 0x2022
    const val VENDOR_SONY = 0x054C
    const val VENDOR_XBOX = 0x045E

    fun kindForVendor(vendorId: Int): GamepadDeviceKind = when (vendorId) {
        VENDOR_RP_DUO -> GamepadDeviceKind.RP_DUO
        VENDOR_SONY -> GamepadDeviceKind.SONY
        VENDOR_XBOX -> GamepadDeviceKind.XBOX_EXTERNAL
        else -> GamepadDeviceKind.UNKNOWN
    }

    /**
     * Per-device normalization: Retro keycode swapping only applies to the
     * RP Duo built-in controller (or unknown virtual devices such as adb key
     * injection used by tests). Sony and external Xbox controllers use the
     * Android standard mapping and must never be swapped, even if the saved
     * RP Duo style is Retro.
     */
    fun shouldApplyRetroSwap(vendorId: Int, style: GamepadStyle): Boolean {
        if (style != GamepadStyle.RETRO) return false
        return when (kindForVendor(vendorId)) {
            GamepadDeviceKind.RP_DUO, GamepadDeviceKind.UNKNOWN -> true
            GamepadDeviceKind.SONY, GamepadDeviceKind.XBOX_EXTERNAL -> false
        }
    }

    fun shouldApplyRetroSwap(event: KeyEvent, style: GamepadStyle): Boolean {
        val vendor = runCatching { event.device?.vendorId ?: -1 }.getOrDefault(-1)
        return shouldApplyRetroSwap(vendor, style)
    }

    fun normalizeFaceKey(event: KeyEvent, style: GamepadStyle): Int {
        if (!shouldApplyRetroSwap(event, style)) return event.keyCode
        return style.normalizeFaceKey(event.keyCode)
    }
}

class GamepadPreferenceManager(private val prefs: SharedPreferences) {
    fun load(): GamepadStyle? =
        GamepadStyle.fromStorage(prefs.getString(KEY_STYLE, null))

    fun save(style: GamepadStyle) {
        prefs.edit().putString(KEY_STYLE, style.storageValue).apply()
    }

    private companion object {
        const val KEY_STYLE = "gamepad_style"
    }
}

/**
 * InputRouter needs the current style on every key event; the Settings screen
 * and first-run setup need a synchronous read/write as well. Cache the value
 * so a held key does not hit SharedPreferences repeatedly.
 */
object GamepadStyleStore {
    @Volatile
    private var loaded = false

    @Volatile
    private var cached: GamepadStyle? = null

    private val _style = MutableStateFlow(GamepadStyle.XBOX)

    /** Compose-friendly current style; updates immediately after [save]. */
    val style: StateFlow<GamepadStyle> = _style.asStateFlow()

    private val prefs: SharedPreferences
        get() = BilibiliApp.instance.getSharedPreferences("bili_prefs", android.content.Context.MODE_PRIVATE)

    fun hasChosen(): Boolean {
        ensureLoaded()
        return cached != null
    }

    fun current(): GamepadStyle {
        ensureLoaded()
        return cached ?: GamepadStyle.XBOX
    }

    fun save(style: GamepadStyle) {
        GamepadPreferenceManager(prefs).save(style)
        cached = style
        loaded = true
        _style.value = style
    }

    private fun ensureLoaded() {
        if (loaded) return
        cached = GamepadPreferenceManager(prefs).load()
        loaded = true
        _style.value = cached ?: GamepadStyle.XBOX
    }
}
