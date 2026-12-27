package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Safely manages loading and showing Google AdMob Rewarded Ads.
 * Never crashes or unlocks content if an ad fails to load or the device is offline.
 */
class RewardedAdManager(private val appContext: Context) {

    private var rewardedAd: RewardedAd? = null
    private var isLoading: Boolean = false

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    fun preload() {
        if (isLoading || rewardedAd != null) return
        isLoading = true
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                AdMobConfig.REWARDED_AD_UNIT_ID,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoading = false
                        _isAdReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                        rewardedAd = null
                        isLoading = false
                        _isAdReady.value = false
                    }
                },
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded ad load exception", t)
            rewardedAd = null
            isLoading = false
            _isAdReady.value = false
        }
    }

    fun show(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            preload()
            onUnavailable("Ad isn't ready right now. Please check your connection and try again.")
            return
        }

        var earnedReward = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isAdReady.value = false
                preload()
                if (!earnedReward) {
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                _isAdReady.value = false
                preload()
                onUnavailable("Unable to display ad right now. Signal remains locked.")
            }
        }

        try {
            ad.show(activity) {
                earnedReward = true
                onRewardEarned()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded ad show exception", t)
            rewardedAd = null
            _isAdReady.value = false
            preload()
            onUnavailable("Unable to display ad right now. Signal remains locked.")
        }
    }

    companion object {
        private const val TAG = "LotWiseRewardedAd"
    }
}
