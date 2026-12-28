package cn.xfangfang.biliduo.data.local

import androidx.compose.runtime.mutableStateOf
import android.content.SharedPreferences
import android.view.KeyEvent
import cn.xfangfang.biliduo.BilibiliApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The labels printed on the RP Duo face buttons and their physical layout.
 * Default hints follow the printed buttons. Explicit overrides are applied independently. The style only decides how incoming keycodes are normalized.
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
    private val normalConfirm: String get() = if (isSony) GamepadLabels.DS_CONFIRM else GamepadLabels.CONFIRM
    private val normalBack: String get() = if (isSony) GamepadLabels.DS_BACK else GamepadLabels.BACK
    fun confirmHint(swap: Boolean) = if (swap) normalBack else normalConfirm
    fun backHint(swap: Boolean) = if (swap) normalConfirm else normalBack
    val confirmLabel get() = confirmHint(GamepadStyleStore.swapHints)
    val backLabel get() = backHint(GamepadStyleStore.swapHints)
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

    private val actions = mutableStateOf(false)
    private val hints = mutableStateOf(false)
    val swapActions get() = actions.value
    val swapHints get() = hints.value

    fun setSwaps(functions: Boolean = swapActions, labels: Boolean = swapHints) {
        prefs.edit().putBoolean("pad_swap_actions", functions).putBoolean("pad_swap_hints", labels).apply()
        actions.value = functions
        hints.value = labels
    }

    fun swapAB(code: Int, enabled: Boolean): Int = when {
        !enabled -> code
        code == KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
        code == KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
        else -> code
    }

    fun map(event: KeyEvent, style: GamepadStyle = current()) =
        swapAB(GamepadDevices.normalizeFaceKey(event, style), swapActions)

    fun hasChosen(): Boolean {
        ensureLoaded()
        return cached != null
    }

    fun current(): GamepadStyle {
        ensureLoaded()
        return cached ?: GamepadStyle.XBOX
    }

    fun save(style: GamepadStyle) {
        ensureLoaded()
        GamepadPreferenceManager(prefs).save(style)
        cached = style
        loaded = true
        _style.value = style
    }

    private fun ensureLoaded() {
        if (loaded) return
        actions.value = prefs.getBoolean("pad_swap_actions", false)
        hints.value = prefs.getBoolean("pad_swap_hints", false)
        cached = GamepadPreferenceManager(prefs).load()
        loaded = true
        _style.value = cached ?: GamepadStyle.XBOX
    }
}

object GamepadProbe {
    val result = mutableStateOf<String?>(null)

    fun consume(event: KeyEvent): Boolean {
        if (result.value == null) return false
        val raw = event.keyCode
        if (!KeyEvent.isGamepadButton(raw) && raw !in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_CENTER) return false
        if (raw == KeyEvent.KEYCODE_BUTTON_SELECT) {
            if (event.action == KeyEvent.ACTION_UP) result.value = null
        } else if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val style = GamepadStyleStore.current()
            val action = when (val mapped = GamepadStyleStore.map(event, style)) {
                KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> style.confirmLabel + " 确认"
                KeyEvent.KEYCODE_BUTTON_B -> style.backLabel + " 返回"
                KeyEvent.KEYCODE_BUTTON_X -> style.actionLabel + " 刷新 / 页面动作"
                KeyEvent.KEYCODE_BUTTON_Y -> style.unboundLabel + " 未绑定"
                else -> KeyEvent.keyCodeToString(mapped).removePrefix("KEYCODE_")
            }
            val name = event.device?.name ?: "未知设备"
            val label = KeyEvent.keyCodeToString(raw).removePrefix("KEYCODE_")
            result.value = "$label ($raw) → $action · $name"
        }
        return true
    }
}

/** Windows without the dual-screen input router still need the same A/B mapping. */
internal fun handleLocalFaceButton(
    event: KeyEvent,
    onBack: () -> Unit,
    send: (KeyEvent) -> Unit,
): Boolean {
    if (event.keyCode != KeyEvent.KEYCODE_BUTTON_A && event.keyCode != KeyEvent.KEYCODE_BUTTON_B) return false
    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
        if (GamepadStyleStore.map(event) == KeyEvent.KEYCODE_BUTTON_B) {
            onBack()
        } else {
            send(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
            send(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
        }
    }
    return true
}
