package com.deezerwake.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.rememberNavController
import com.deezerwake.app.ui.auth.AuthViewModel
import com.deezerwake.app.ui.navigation.DeezerWakeNavGraph
import com.deezerwake.app.ui.theme.DeezerWakeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            DeezerWakeTheme {
                val navController = rememberNavController()
                val authState by authViewModel.uiState.collectAsState()

                DeezerWakeNavGraph(
                    navController = navController,
                    isLoggedIn = authState.isLoggedIn,
                    authViewModel = authViewModel
                )
            }
        }
    }
}
