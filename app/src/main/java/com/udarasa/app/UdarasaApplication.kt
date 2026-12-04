package com.udarasa.app

import android.app.Application
import com.udarasa.app.di.AppContainer

/**
 * Titik masuk aplikasi; memegang [AppContainer] tunggal agar dependensi (database, API, repository)
 * dibuat sekali dan dibagikan ke seluruh layar tanpa framework DI.
 */
class UdarasaApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
