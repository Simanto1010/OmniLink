package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.DataStoreVaultRepository
import com.example.ui.OmniLinkApp
import com.example.ui.OmniLinkViewModel
import com.example.ui.theme.OmniLinkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: OmniLinkViewModel by viewModels {
        OmniLinkViewModel.Factory(DataStoreVaultRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            OmniLinkTheme {
                OmniLinkApp(viewModel = viewModel)
            }
        }
    }
}
