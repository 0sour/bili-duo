package cn.xfangfang.biliduo.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SinglePlayerConfigTest {

    @Test
    fun dualScreenKeepsIntroFirst() {
        assertEquals(
            listOf(TAB_INTRO, TAB_COMMENTS, TAB_PARTS, TAB_RELATED),
            playerTabOrder(singleScreen = false, hasSeason = false),
        )
        assertEquals(
            listOf(TAB_INTRO, TAB_COMMENTS, TAB_PARTS, TAB_RELATED, TAB_SEASON),
            playerTabOrder(singleScreen = false, hasSeason = true),
        )
        assertEquals(TAB_INTRO, defaultPlayerTab(singleScreen = false))
    }

    @Test
    fun singleScreenDropsIntroAndDefaultsToComments() {
        assertEquals(
            listOf(TAB_COMMENTS, TAB_PARTS, TAB_RELATED),
            playerTabOrder(singleScreen = true, hasSeason = false),
        )
        assertEquals(
            listOf(TAB_COMMENTS, TAB_PARTS, TAB_RELATED, TAB_SEASON),
            playerTabOrder(singleScreen = true, hasSeason = true),
        )
        assertEquals(TAB_COMMENTS, defaultPlayerTab(singleScreen = true))
    }

    @Test
    fun cyclingSkipsHiddenIntro() {
        // From the last tab forward wraps to comments, never intro.
        assertEquals(
            TAB_COMMENTS,
            cyclePlayerTab(TAB_RELATED, 1, singleScreen = true, hasSeason = false),
        )
        // Backwards from comments lands on the last visible tab.
        assertEquals(
            TAB_RELATED,
            cyclePlayerTab(TAB_COMMENTS, -1, singleScreen = true, hasSeason = false),
        )
        // With a season the last tab is season.
        assertEquals(
            TAB_SEASON,
            cyclePlayerTab(TAB_COMMENTS, -1, singleScreen = true, hasSeason = true),
        )
        // Dual still cycles through intro.
        assertEquals(
            TAB_INTRO,
            cyclePlayerTab(TAB_RELATED, 1, singleScreen = false, hasSeason = false),
        )
    }

    @Test
    fun invalidCurrentTabFallsBackToFirstVisible() {
        assertEquals(
            TAB_COMMENTS,
            cyclePlayerTab(TAB_INTRO, 1, singleScreen = true, hasSeason = true),
        )
    }

    @Test
    fun rightPaneAndVideoSizesMatchDesign() {
        assertEquals(300, singleRightPaneWidthDp(832))
        assertEquals(264, singleRightPaneWidthDp(640))
        assertEquals(264, singleRightPaneWidthDp(699))
        assertEquals(300, singleRightPaneWidthDp(700))
        assertEquals(180, singleVideoHeightDp(320))
        assertEquals(299, singleVideoHeightDp(532))
    }

    @Test
    fun menuTabsFollowPlayerKind() {
        assertEquals(listOf("视频", "弹幕", "字幕", "更多"), singleMenuTabs(isLive = false))
        assertEquals(listOf("直播", "弹幕", "更多"), singleMenuTabs(isLive = true))
    }
}
