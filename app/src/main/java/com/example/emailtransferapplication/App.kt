package com.example.emailtransferapplication

import android.app.Application
import androidx.work.*
import com.example.emailtransferapplication.worker.PopSyncWorker
import java.util.concurrent.TimeUnit

class App : Application() {
    companion object { lateinit var instance: App; private set }
    override fun onCreate() {
        super.onCreate()
        instance = this
        // Khởi tạo job sync POP theo chu kỳ (có thể bật/tắt từ UI tùy ý)
        val req = PeriodicWorkRequestBuilder<PopSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "pop_sync", ExistingPeriodicWorkPolicy.KEEP, req
        )
    }
}