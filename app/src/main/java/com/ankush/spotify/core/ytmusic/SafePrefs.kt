package com.ankush.spotify.core.ytmusic

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Opens EncryptedSharedPreferences when device Keystore is healthy, falling
 * back cleanly to MODE_PRIVATE prefs on devices with broken OEM Keystore.
 */
object SafePrefs {
    fun open(context: Context, name: String): SharedPreferences {
        return runCatching {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context.applicationContext,
                "${name}_secure",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrElse {
            context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
        }
    }
}
