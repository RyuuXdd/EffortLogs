package com.nguyenbaolong.myapplication.feature.ai.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.nguyenbaolong.myapplication.feature.ai.domain.AiRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager

class AiCoachViewModelFactory(
    private val aiRepository: AiRepository,
    private val settingsManager: SettingsManager,
    private val contextProvider: suspend () -> String?
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AiCoachViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AiCoachViewModel(
                aiRepository = aiRepository,
                settingsManager = settingsManager,
                contextProvider = contextProvider
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
