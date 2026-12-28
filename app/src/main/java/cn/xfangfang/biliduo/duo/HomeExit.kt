package cn.xfangfang.biliduo.duo

enum class BackSource { SYSTEM, GAMEPAD }

/** Only consecutive gamepad returns at the root count toward exit. */
internal class HomeExit {
    private var firstPress: Long? = null
    private var epoch = 0L

    fun shouldExit(source: BackSource, now: Long, interactionEpoch: Long): Boolean {
        val previous = firstPress
        if (source == BackSource.SYSTEM ||
            (previous != null && interactionEpoch == epoch && now - previous in 1L..2_000L)
        ) {
            reset()
            return true
        }
        firstPress = now
        epoch = interactionEpoch
        return false
    }

    fun reset() {
        firstPress = null
    }
}
