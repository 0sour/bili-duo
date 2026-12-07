package cn.xfangfang.biliduo.ui.player

import cn.xfangfang.biliduo.data.model.QualityOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackQualityTest {

    private val qualities = listOf(
        QualityOption(120, "4K"),
        QualityOption(116, "1080P60"),
        QualityOption(112, "1080P+", vipOnly = true),
        QualityOption(80, "1080P"),
        QualityOption(74, "720P60"),
        QualityOption(64, "720P"),
        QualityOption(32, "480P"),
        QualityOption(16, "360P"),
    )

    @Test
    fun stepsDownToNextLowerTier() {
        assertEquals(80, nextNetworkQuality(qualities, 116, isVip = true)?.quality)
        assertEquals(74, nextNetworkQuality(qualities, 80, isVip = false)?.quality)
        assertEquals(16, nextNetworkQuality(qualities, 32, isVip = false)?.quality)
    }

    @Test
    fun skipsVipTierForNonVip() {
        assertEquals(80, nextNetworkQuality(qualities, 116, isVip = false)?.quality)
    }

    @Test
    fun doesNotStepIntoHigherBitrate1080pPlus() {
        // 1080P+ has a higher bitrate than 1080P60, so it is never a weak
        // network fallback even for a大会员 account.
        assertEquals(80, nextNetworkQuality(qualities, 116, isVip = true)?.quality)
        assertEquals(80, nextNetworkQuality(qualities, 112, isVip = true)?.quality)
    }

    @Test
    fun skipsDecodeOnlyTiers() {
        // 4K is not a bandwidth step; go straight to the best network tier.
        assertEquals(116, nextNetworkQuality(qualities, 120, isVip = true)?.quality)
    }

    @Test
    fun stopsAtLowestTier() {
        assertNull(nextNetworkQuality(qualities, 16, isVip = true))
    }

    @Test
    fun ignoresUnknownHigherTiers() {
        val onlyHigher = listOf(QualityOption(116, "1080P60"))
        assertNull(nextNetworkQuality(onlyHigher, 80, isVip = true))
    }
}
