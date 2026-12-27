package com.example.ads

/**
 * Centralized AdMob configuration for LotWise.
 *
 * Currently configured with official Google TEST ad unit IDs ONLY so ads can be
 * safely verified without generating invalid traffic.
 */
object AdMobConfig {
    // TODO: Replace with real AdMob App ID (also update AndroidManifest.xml) before production release
    const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"

    // TODO: Replace with real AdMob Banner Ad Unit ID before production release
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    // TODO: Replace with real AdMob Rewarded Ad Unit ID before production release
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    /** Duration a rewarded ad unlocks a single locked signal. */
    const val REWARD_UNLOCK_DURATION_MILLIS: Long = 24L * 60L * 60L * 1000L
}
