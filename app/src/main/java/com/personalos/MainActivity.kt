package com.personalos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.ui.PersonalOSApp
import com.personalos.ui.profile.ProfileViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val profileViewModel: ProfileViewModel = hiltViewModel()
            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
            PersonalOSTheme(themeMode = profileState.themeMode) {
                PersonalOSApp(
                    themeMode = profileState.themeMode,
                    onSelectThemeMode = profileViewModel::setThemeMode,
                )
            }
        }
    }
}
