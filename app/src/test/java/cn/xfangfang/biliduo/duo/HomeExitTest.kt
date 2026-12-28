package cn.xfangfang.biliduo.duo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeExitTest {
    private val exit = HomeExit()

    @Test fun systemBackAtHomeExitsImmediately() {
        assertTrue(exit.shouldExit(BackSource.SYSTEM, 100, 1))
    }

    @Test fun fastSecondPressDoesNotGetThrottledLikeNavigation() {
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 100, 1))
        assertTrue(exit.shouldExit(BackSource.GAMEPAD, 230, 1))
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 350, 1))
    }

    @Test fun timeoutRestartsWindow() {
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 100, 1))
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 2101, 1))
        assertTrue(exit.shouldExit(BackSource.GAMEPAD, 4101, 1))
    }

    @Test fun navigationOrOtherInputCancelsPendingExit() {
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 100, 1))
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 300, 2))
        exit.reset()
        assertFalse(exit.shouldExit(BackSource.GAMEPAD, 500, 2))
    }
}
