package com.riya.agent

import android.app.Application
import com.riya.agent.ai.AgentController
import com.riya.agent.ai.AgentToolExecutor
import com.riya.agent.ai.GeminiClient
import com.riya.agent.data.AppDatabase
import com.riya.agent.data.SettingsManager
import com.riya.agent.services.RiyaVoiceManager

class RiyaApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var settingsManager: SettingsManager
        private set
    lateinit var voiceManager: RiyaVoiceManager
        private set
    lateinit var agentController: AgentController
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        settingsManager = SettingsManager(this)
        voiceManager = RiyaVoiceManager(this)
        val geminiClient = GeminiClient()
        val toolExecutor = AgentToolExecutor(this, database)
        agentController = AgentController(
            db = database,
            settingsManager = settingsManager,
            gemini = geminiClient,
            executor = toolExecutor,
            voiceManager = voiceManager
        )
    }

    override fun onTerminate() {
        super.onTerminate()
        voiceManager.release()
    }
}
