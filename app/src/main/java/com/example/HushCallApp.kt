package com.example

import android.app.Application
import com.example.data.HushCallRepository
import com.example.data.PreferencesManager
import com.example.data.local.HushCallDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: HushCallDatabase = HushCallDatabase.getInstance(application)
    val repository: HushCallRepository = HushCallRepository(
        alertDao = database.alertDao(),
        blockedNumberDao = database.blockedNumberDao(),
        filterRuleDao = database.filterRuleDao()
    )
    val preferences: PreferencesManager = PreferencesManager(application)
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        applicationScope.launch {
            repository.ensureDefaultRulesSeeded()
        }
    }
}

class HushCallApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
