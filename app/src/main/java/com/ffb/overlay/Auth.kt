package com.ffb.overlay

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

object Auth {
    private const val KA = "FFB-7K3X"
    private const val KB = "-9Q2M-V8PL-4T6R"
    private val KEY = (KA + KB).uppercase()
    private const val PREFS = "ffb_auth"

    private fun norm(s: String) = s.trim().uppercase().replace(" ", "")
    private fun digest(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun deviceId(ctx: Context): String =
        Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""

    private fun token(ctx: Context) = digest(KEY + "|" + deviceId(ctx))

    fun isUnlocked(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("t", null) == token(ctx)

    fun unlock(ctx: Context, entered: String): Boolean {
        if (norm(entered) != KEY) return false
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("t", token(ctx)).apply()
        return true
    }
}
