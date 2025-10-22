package com.example.emailtransferapplication.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.emailtransferapplication.data.db.AppDatabase
import com.example.emailtransferapplication.mail.Pop3Config
import com.example.emailtransferapplication.mail.fetchNewViaPop3
import com.example.emailtransferapplication.util.CredentialsStore
import java.io.File

class PopSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val creds = CredentialsStore(applicationContext)
        val popUser = creds.popUser ?: return Result.success()
        val popPass = creds.popPass ?: return Result.success()

        val filesDir = applicationContext.filesDir
        val uidStore = File(filesDir, "pop/uidl_seen.txt")
        val attRoot = File(filesDir, "attachments")

        val result = fetchNewViaPop3(
            Pop3Config(host = "pop.gmail.com", port = 995, username = popUser, password = popPass),
            uidStore = uidStore,
            attachmentRoot = attRoot
        )
        if (result.emails.isNotEmpty()) {
            val db = AppDatabase.get(applicationContext)
            db.emailDao().upsertAll(result.emails)
            db.attachmentDao().insertAll(result.attachments)
        }
        return Result.success()
    }
}
