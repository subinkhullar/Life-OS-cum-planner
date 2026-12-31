package com.example

import android.app.Application
import com.example.audio.ProceduralAudioEngine
import com.example.data.LifeOSDatabase
import com.example.data.LifeOSRepository
import com.example.notifications.ReminderNotifier

class LifeOSApplication : Application() {
    lateinit var database: LifeOSDatabase
        private set
    lateinit var repository: LifeOSRepository
        private set
    lateinit var audioEngine: ProceduralAudioEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = LifeOSDatabase.getInstance(this)
        repository = LifeOSRepository(database.dao())
        audioEngine = ProceduralAudioEngine()
        ReminderNotifier.ensureChannel(this)
    }

    override fun onTerminate() {
        audioEngine.release()
        super.onTerminate()
    }
}
