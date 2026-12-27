package com.example.ads

import android.util.Log
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.LotWiseThemeTokens
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Anchored AdMob banner slot designed to sit cleanly above the bottom NavigationBar
 * so it never overlaps signal cards, lot sizes, entry/SL/TP prices, or buttons.
 */
@Composable
fun AdMobBannerSlot(
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val colors = LotWiseThemeTokens.colors
    var adFailed by remember { mutableStateOf(false) }
    val adViewHolder = remember { arrayOfNulls<AdView>(1) }

    DisposableEffect(Unit) {
        onDispose {
            adViewHolder[0]?.destroy()
            adViewHolder[0] = null
        }
    }

    if (isPreview) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "AdMob Test Banner",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
        }
        return
    }

    if (adFailed) return

    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("admob_banner_slot"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = colors.border, thickness = 1.dp)
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            factory = { context ->
                try {
                    AdView(context).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = AdMobConfig.BANNER_AD_UNIT_ID
                        adListener = object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                Log.w("LotWiseBannerAd", "Banner failed to load: ${error.message}")
                                adFailed = true
                            }
                        }
                        adViewHolder[0] = this
                        loadAd(AdRequest.Builder().build())
                    }
                } catch (t: Throwable) {
                    Log.w("LotWiseBannerAd", "Banner creation/load exception", t)
                    adFailed = true
                    View(context)
                }
            },
        )
    }
}
