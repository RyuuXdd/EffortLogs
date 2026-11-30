package com.nguyenbaolong.myapplication.core.di

import android.content.Context
import com.nguyenbaolong.myapplication.core.audio.SoundEffectManager
import com.nguyenbaolong.myapplication.core.database.AppDatabase
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatApiClient
import com.nguyenbaolong.myapplication.feature.ai.data.repository.AiRepositoryImpl
import com.nguyenbaolong.myapplication.feature.ai.domain.AiRepository
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildAiPlanPromptUseCase
import com.nguyenbaolong.myapplication.feature.ai.domain.BuildDailyAiContextUseCase
import com.nguyenbaolong.myapplication.feature.habit.data.repository.HabitRepository
import com.nguyenbaolong.myapplication.feature.journal.data.repository.JournalRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.task.data.repository.TaskRepository

class AppContainer(context: Context) {
    private val db = AppDatabase.getInstance(context)
    val taskRepository = TaskRepository(db.taskDao())
    val habitRepository = HabitRepository(db.habitDao())
    val journalRepository = JournalRepository(db.activityLogDao())
    val settingsManager = SettingsManager(context)
    val soundEffectManager = SoundEffectManager(context.applicationContext, settingsManager)

    private val localChatApiClient = LocalChatApiClient()
    val aiRepository: AiRepository = AiRepositoryImpl(
        client = localChatApiClient,
        settingsManager = settingsManager
    )
    val buildAiPlanPromptUseCase = BuildAiPlanPromptUseCase(
        aiRepository = aiRepository,
        isServerEnabled = { settingsManager.settings.value.aiServerEnabled }
    )
    val buildDailyAiContextUseCase = BuildDailyAiContextUseCase(
        taskRepository = taskRepository,
        habitRepository = habitRepository,
        settingsManager = settingsManager
    )
}
