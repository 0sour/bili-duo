package cn.xfangfang.biliduo.data.local

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadStyleTest {
    @Test
    fun independentOverridesApplyAfterStyleNormalization() {
        for (style in GamepadStyle.entries) {
            for (functions in listOf(false, true)) for (labels in listOf(false, true)) {
                val a = KeyEvent.KEYCODE_BUTTON_A
                val b = KeyEvent.KEYCODE_BUTTON_B
                val flip = (style == GamepadStyle.RETRO) xor functions
                assertEquals(if (flip) b else a, GamepadStyleStore.swapAB(style.normalizeFaceKey(a), functions))
                assertEquals(if (flip) a else b, GamepadStyleStore.swapAB(style.normalizeFaceKey(b), functions))
                val confirm = if (style.isSony) "✕" else "B"
                val back = if (style.isSony) "○" else "A"
                assertEquals(if (labels) back else confirm, style.confirmHint(labels))
                assertEquals(if (labels) confirm else back, style.backHint(labels))
            }
        }
    }

    @Test
    fun swapLeavesOtherButtonsAlone() {
        for (code in listOf(KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DPAD_UP)) {
            assertEquals(code, GamepadStyleStore.swapAB(code, true))
        }
    }


    @Test
    fun `xbox style keeps canonical face keycodes`() {
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_A,
            GamepadStyle.XBOX.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_A),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_B,
            GamepadStyle.XBOX.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_B),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_X,
            GamepadStyle.XBOX.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_X),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_Y,
            GamepadStyle.XBOX.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_Y),
        )
    }

    @Test
    fun `retro swaps ab and xy so physical positions keep their actions`() {
        // Physical bottom B emits BUTTON_B in Retro; canonical confirm is A.
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_A,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_B),
        )
        // Physical right A emits BUTTON_A in Retro; canonical back is B.
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_B,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_A),
        )
        // Physical left Y emits BUTTON_Y in Retro; canonical refresh is X.
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_X,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_Y),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_Y,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_X),
        )
    }

    @Test
    fun `non-face keys are not remapped`() {
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_START,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_BUTTON_START),
        )
        assertEquals(
            KeyEvent.KEYCODE_DPAD_CENTER,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_DPAD_CENTER),
        )
        assertEquals(
            KeyEvent.KEYCODE_X,
            GamepadStyle.RETRO.normalizeFaceKey(KeyEvent.KEYCODE_X),
        )
    }

    @Test
    fun `storage values round trip`() {
        assertEquals(GamepadStyle.XBOX, GamepadStyle.fromStorage("xbox"))
        assertEquals(GamepadStyle.RETRO, GamepadStyle.fromStorage("retro"))
        assertEquals(GamepadStyle.DS, GamepadStyle.fromStorage("ds"))
        assertNull(GamepadStyle.fromStorage(null))
        assertNull(GamepadStyle.fromStorage("switch"))
    }

    @Test
    fun `screen labels follow the physical buttons for Xbox and Retro`() {
        // The device's printed face layout is X top / B bottom / Y left / A right.
        // Labels stay physical regardless of the selected Xbox/Retro keycode style.
        for (style in listOf(GamepadStyle.XBOX, GamepadStyle.RETRO)) {
            assertEquals("B", style.confirmLabel)
            assertEquals("A", style.backLabel)
            assertEquals("Y", style.actionLabel)
            assertEquals("X", style.unboundLabel)
            assertEquals(GamepadLabels.FACE_LAYOUT, style.faceLayout)
        }
        assertEquals("左 Y · 右 A · 上 X · 下 B", GamepadLabels.FACE_LAYOUT)
    }

    @Test
    fun `DS style uses Sony symbols and never swaps face keys`() {
        val ds = GamepadStyle.DS
        assertEquals("✕", ds.confirmLabel)
        assertEquals("○", ds.backLabel)
        assertEquals("□", ds.actionLabel)
        assertEquals("△", ds.unboundLabel)
        assertEquals(GamepadLabels.DS_FACE_LAYOUT, ds.faceLayout)
        for (code in listOf(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y,
        )) {
            assertEquals(code, ds.normalizeFaceKey(code))
        }
    }

    @Test
    fun `retro swap is limited to the RP Duo built-in controller`() {
        assertEquals(GamepadDeviceKind.RP_DUO, GamepadDevices.kindForVendor(GamepadDevices.VENDOR_RP_DUO))
        assertEquals(GamepadDeviceKind.SONY, GamepadDevices.kindForVendor(GamepadDevices.VENDOR_SONY))
        assertEquals(GamepadDeviceKind.XBOX_EXTERNAL, GamepadDevices.kindForVendor(GamepadDevices.VENDOR_XBOX))
        // RP Duo built-in and unknown (e.g. adb injection) use the Retro swap.
        assertTrue(GamepadDevices.shouldApplyRetroSwap(GamepadDevices.VENDOR_RP_DUO, GamepadStyle.RETRO))
        assertTrue(GamepadDevices.shouldApplyRetroSwap(-1, GamepadStyle.RETRO))
        // Sony and external Xbox stay on Android's standard mapping.
        assertFalse(GamepadDevices.shouldApplyRetroSwap(GamepadDevices.VENDOR_SONY, GamepadStyle.RETRO))
        assertFalse(GamepadDevices.shouldApplyRetroSwap(GamepadDevices.VENDOR_XBOX, GamepadStyle.RETRO))
        // DS/Xbox styles never swap on any device.
        assertFalse(GamepadDevices.shouldApplyRetroSwap(GamepadDevices.VENDOR_RP_DUO, GamepadStyle.XBOX))
        assertFalse(GamepadDevices.shouldApplyRetroSwap(GamepadDevices.VENDOR_RP_DUO, GamepadStyle.DS))
    }
}
