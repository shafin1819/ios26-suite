package com.ios26.suite.lock

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.Permissions
import com.ios26.suite.core.SystemControls
import com.ios26.suite.ui.theme.IosTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class LockScreenActivity : FragmentActivity() {
    private val fp = MutableStateFlow(FpState.Idle)
    private var prompt: BiometricPrompt? = null
    private var unlocking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        LockCoordinator.lockAlive = true
        LockCoordinator.uiStarted()
        setContent {
            IosTheme {
                LockScreenUi(
                    fp = fp,
                    onBiometric = ::startBiometric,
                    onUnlocked = ::unlock,
                    onCamera = {
                        SystemControls.openCamera(this)
                    },
                )
            }
        }
    }

    private fun startBiometric() {
        if (unlocking || !Permissions.biometricReady(this)) return
        val cb = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                fp.value = FpState.Success
                lifecycleScope.launch {
                    delay(520)
                    unlock()
                }
            }

            override fun onAuthenticationFailed() {
                fp.value = FpState.Fail
                Haptics.reject()
                lifecycleScope.launch {
                    delay(700)
                    if (fp.value == FpState.Fail) fp.value = FpState.Idle
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                fp.value = FpState.Idle
            }
        }
        val p = BiometricPrompt(this, ContextCompat.getMainExecutor(this), cb)
        prompt = p
        fp.value = FpState.Scanning
        p.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock")
                .setSubtitle("Use your fingerprint")
                .setNegativeButtonText("Use Passcode")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build()
        )
    }

    private fun unlock() {
        if (unlocking) return
        unlocking = true
        LockCoordinator.onUnlocked(this)
        finish()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }
    }

    override fun onDestroy() {
        prompt?.cancelAuthentication()
        LockCoordinator.lockAlive = false
        LockCoordinator.uiStopped()
        super.onDestroy()
    }
}
