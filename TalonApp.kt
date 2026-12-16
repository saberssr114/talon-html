package com.talon.vault

import android.app.Application
import android.content.Context
import com.talon.vault.data.prefs.SettingsStore
import com.talon.vault.data.vault.LocalVaultRepository
import com.talon.vault.domain.repository.VaultRepository

/** Application entry point holding the manual dependency container (no DI framework needed). */
class TalonApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settings: SettingsStore = SettingsStore(appContext)
    val vault: VaultRepository = LocalVaultRepository(appContext, settings)
}
