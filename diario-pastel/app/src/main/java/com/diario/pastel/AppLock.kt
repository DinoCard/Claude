package com.diario.pastel

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Preferências simples do app (hoje, só o bloqueio por digital). */
object AppSettings {
    private const val FILE = "settings"
    private const val LOCK = "lock_enabled"

    fun lockEnabled(c: Context): Boolean = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(LOCK, true)
    fun setLock(c: Context, on: Boolean) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(LOCK, on).apply()
}

private val AUTH: Int
    get() = if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_WEAK or DEVICE_CREDENTIAL else BIOMETRIC_WEAK

/** Há digital (ou rosto/PIN, no Android 11+) cadastrada neste aparelho? */
fun canAuthenticate(c: Context): Boolean =
    BiometricManager.from(c).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS

/** O app deve pedir desbloqueio agora? (ligado nas configurações e possível neste aparelho) */
fun shouldLock(c: Context): Boolean = AppSettings.lockEnabled(c) && canAuthenticate(c)

fun FragmentActivity.promptUnlock(onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        this, ContextCompat.getMainExecutor(this),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Meu Diário")
        .setSubtitle("Use sua digital para entrar")
        .setAllowedAuthenticators(AUTH)
        .apply { if (Build.VERSION.SDK_INT < 30) setNegativeButtonText("Cancelar") }
        .build()
    prompt.authenticate(info)
}
