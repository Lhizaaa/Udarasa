package com.udarasa.app.di

import android.content.Context

/**
 * Wadah DI manual (tanpa Hilt). Setiap dependensi diekspos sebagai properti `by lazy`
 * sehingga baru dibuat saat pertama dipakai dan hidup selama proses aplikasi.
 * Properti (database, API, repository, use case, scheduler) ditambahkan pada tahap berikutnya.
 */
class AppContainer(private val context: Context)
