package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LotWiseRepository
import com.example.data.local.LotWiseDatabase
import com.example.data.local.RiskPreferencesDataStore
import com.example.data.remote.FrankfurterApi
import com.example.ui.LotWiseApp
import com.example.ui.state.LotWiseViewModel
import com.example.ui.theme.LotWiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                )
            }
        }
    }
}
