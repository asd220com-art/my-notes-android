package com.mynotes.app

import android.app.Application
import com.mynotes.app.data.db.AppDatabase
import com.mynotes.app.data.prefs.SettingsRepository
import com.mynotes.app.data.repository.NotesRepository
import com.mynotes.app.reminder.ReminderScheduler
import com.mynotes.app.worker.TrashCleanupWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyNotesApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var notesRepository: NotesRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        notesRepository = NotesRepository(database)
        settingsRepository = SettingsRepository(this)

        ReminderScheduler.ensureNotificationChannel(this)
        TrashCleanupWorker.schedule(this)

        appScope.launch {
            notesRepository.purgeExpiredTrash()
        }
    }
}
