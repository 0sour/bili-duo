package cn.xfangfang.biliduo.ui.player

/**
 * Right-pane tab ids shared by the dual-screen console and the single-screen
 * split layout. Keep these in sync with the tab row and lazy-load effects.
 */
const val TAB_INTRO = 0
const val TAB_COMMENTS = 1
const val TAB_PARTS = 2
const val TAB_RELATED = 3
const val TAB_SEASON = 4

/**
 * Single-screen removes the intro tab: the title/intro content lives under the
 * embedded video on the left. Everything else keeps the console's order.
 */
fun playerTabOrder(singleScreen: Boolean, hasSeason: Boolean): List<Int> {
    val tabs = mutableListOf<Int>()
    if (!singleScreen) tabs += TAB_INTRO
    tabs += TAB_COMMENTS
    tabs += TAB_PARTS
    tabs += TAB_RELATED
    if (hasSeason) tabs += TAB_SEASON
    return tabs
}

fun defaultPlayerTab(singleScreen: Boolean): Int =
    if (singleScreen) TAB_COMMENTS else TAB_INTRO

/** Cycles only through visible tabs so single-screen never lands on intro. */
fun cyclePlayerTab(
    current: Int,
    step: Int,
    singleScreen: Boolean,
    hasSeason: Boolean,
): Int {
    val order = playerTabOrder(singleScreen, hasSeason)
    val index = order.indexOf(current)
    if (index < 0) return order.first()
    return order[(index + step + order.size) % order.size]
}

/** Split layout: right column is fixed, the video/intro gets the rest. */
fun singleRightPaneWidthDp(screenWidthDp: Int): Int =
    if (screenWidthDp >= 700) 300 else 264

/** 16:9 video height for the left column. */
fun singleVideoHeightDp(leftWidthDp: Int): Int =
    (leftWidthDp.coerceAtLeast(1) * 9 / 16)

fun singleMenuTabs(isLive: Boolean): List<String> =
    if (isLive) {
        listOf("直播", "弹幕", "更多")
    } else {
        listOf("视频", "弹幕", "字幕", "更多")
    }
