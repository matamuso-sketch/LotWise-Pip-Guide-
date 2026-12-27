package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.RewardedAdManager
import com.example.data.LotWiseRepository
import com.example.data.local.LotWiseDatabase
import com.example.data.local.RiskPreferencesDataStore
import com.example.data.remote.FrankfurterApi
import com.example.ui.LotWiseApp
import com.example.ui.state.LotWiseViewModel
import com.example.ui.theme.LotWiseTheme
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {

    private lateinit var rewardedAdManager: RewardedAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        rewardedAdManager = RewardedAdManager(applicationContext)
        try {
            MobileAds.initialize(this) {
                runOnUiThread {
                    if (!isDestroyed && !isFinishing) {
                        rewardedAdManager.preload()
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w("LotWiseMain", "MobileAds initialization skipped: ${t.message}")
        }

        val database = LotWiseDatabase.getInstance(applicationContext)
        val riskPrefs = RiskPreferencesDataStore(applicationContext)
        val api = FrankfurterApi.create()
        val repository = LotWiseRepository(
            dao = database.lotWiseDao(),
            riskPrefs = riskPrefs,
            api = api,
        )
        val viewModel = ViewModelProvider(
            this,
            LotWiseViewModel.Factory(repository),
        )[LotWiseViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            LotWiseTheme(themeMode = uiState.riskProfile.themeMode) {
                LotWiseApp(
                    viewModel = viewModel,
                    uiState = uiState,
                    rewardedAdManager = rewardedAdManager,
                )
            }
        }
    }
}
