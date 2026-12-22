package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.BillCollectRoot
import com.example.ui.theme.BillCollectTheme
import com.example.ui.viewmodel.BillCollectViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: BillCollectViewModel by viewModels {
        val app = application as BillCollectApp
        BillCollectViewModel.Factory(app.repository, app.preferencesRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BillCollectTheme {
                BillCollectRoot(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }
}
