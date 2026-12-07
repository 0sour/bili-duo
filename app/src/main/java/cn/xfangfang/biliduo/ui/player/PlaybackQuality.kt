package cn.xfangfang.biliduo.ui.player

import cn.xfangfang.biliduo.data.model.QualityOption

/**
 * Ordinary network tiers, high to low. 4K/HDR/Dolby/8K are intentionally
 * absent: those fail for decoder reasons, and stepping between them does not
 * buy any bandwidth. 1080P+ is also absent because its bitrate is higher than
 * 1080P60; it is a quality upgrade, not a weak-network fallback.
 */
private val NETWORK_QUALITY_LADDER = intArrayOf(116, 80, 74, 64, 32, 16)

/**
 * Pick the next lower quality for a transient bandwidth problem.
 *
 * Only tiers present in [qualities] are considered, and VIP-locked tiers are
 * skipped unless the account is known to be VIP. Returns null when the current
 * quality is already the lowest usable network tier.
 */
fun nextNetworkQuality(
    qualities: List<QualityOption>,
    currentQn: Int,
    isVip: Boolean?,
): QualityOption? = qualities
    .asSequence()
    .filter { it.quality in NETWORK_QUALITY_LADDER }
    .filter { it.quality < currentQn }
    .filter { !it.vipOnly || isVip != false }
    .maxByOrNull { it.quality }
