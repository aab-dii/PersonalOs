package com.personalos.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.TimeProvider
import com.personalos.core.design.theme.ThemeMode
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val appMetadataDao: AppMetadataDao,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = appMetadataDao
        .observeByKey(KEY_THEME_MODE)
        .map { entity ->
            val mode = entity?.value?.let { raw ->
                runCatching { ThemeMode.valueOf(raw) }.getOrNull()
            } ?: ThemeMode.SYSTEM
            ProfileUiState(themeMode = mode)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ProfileUiState(themeMode = ThemeMode.SYSTEM),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appMetadataDao.upsert(
                AppMetadataEntity(
                    key = KEY_THEME_MODE,
                    value = mode.name,
                    updatedAt = timeProvider.nowMillis(),
                ),
            )
        }
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
    }
}
