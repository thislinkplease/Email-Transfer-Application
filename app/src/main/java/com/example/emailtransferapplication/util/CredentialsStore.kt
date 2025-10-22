package com.example.emailtransferapplication.util

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey


class CredentialsStore(ctx: Context) {
    private val masterKey = MasterKey.Builder(ctx)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()


    private val prefs = EncryptedSharedPreferences.create(
        ctx,
        "creds",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )


    var smtpUser: String?
        get() = prefs.getString("smtpUser", null)
        set(v) = prefs.edit().putString("smtpUser", v).apply()
    var smtpPass: String?
        get() = prefs.getString("smtpPass", null)
        set(v) = prefs.edit().putString("smtpPass", v).apply()


    var popUser: String?
        get() = prefs.getString("popUser", null)
        set(v) = prefs.edit().putString("popUser", v).apply()
    var popPass: String?
        get() = prefs.getString("popPass", null)
        set(v) = prefs.edit().putString("popPass", v).apply()
}