package com.ios26.suite.settings

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ios26.suite.admin.LockDeviceAdminReceiver
import com.ios26.suite.core.Permissions
import com.ios26.suite.ui.components.Glyph
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.theme.LocalPalette

private class PermStep(
    val id: String,
    val title: String,
    val desc: String,
    val glyph: Glyph,
    val granted: ((Context) -> Boolean)?,
    val launch: (Context) -> Unit,
)

private fun newTask(i: Intent) = i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private fun safeStart(ctx: Context, i: Intent) {
    try {
        ctx.startActivity(newTask(i))
    } catch (_: Exception) {
        try {
            ctx.startActivity(newTask(Permissions.appDetailsIntent(ctx)))
        } catch (_: Exception) {
        }
    }
}

fun missingPermissionCount(ctx: Context): Int = listOf(
    Permissions.overlay(ctx), Permissions.accessibility(ctx), Permissions.notificationAccess(ctx),
    Permissions.writeSettings(ctx), Permissions.deviceAdmin(ctx), Permissions.biometricReady(ctx),
    Permissions.postNotifications(ctx),
).count { !it }

@Composable
fun PermissionWizardScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    var tick by remember { mutableIntStateOf(0) }
    var auto by remember { mutableStateOf(false) }
    var lastLaunched by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val steps = listOf(
        PermStep("overlay", "Display Over Other Apps", "Dynamic Island, gesture triggers and panels draw above other apps.", Glyph.CAMERA, Permissions::overlay) { c ->
            safeStart(c, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")))
        },
        PermStep("a11y", "Accessibility Service", "Lock via swipe-up, Home / Back / Recents gestures, and overlays above the lock screen.", Glyph.LOCK, Permissions::accessibility) { c ->
            safeStart(c, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        },
        PermStep("notif", "Notification Access", "Notification Center cards, call pill and music controls.", Glyph.BELL, Permissions::notificationAccess) { c ->
            safeStart(c, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        },
        PermStep("write", "Modify System Settings", "Brightness slider in Control Center.", Glyph.SUN, Permissions::writeSettings) { c ->
            safeStart(c, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")))
        },
        PermStep("admin", "Device Admin", "Fallback screen lock when Accessibility is unavailable.", Glyph.LOCK, Permissions::deviceAdmin) { c ->
            safeStart(
                c,
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, LockDeviceAdminReceiver.component(c))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Allows the suite to lock the screen instantly."),
            )
        },
        PermStep("bio", "Fingerprint Enrolled", "Needed for the fingerprint unlock on the lock screen.", Glyph.BOLT, Permissions::biometricReady) { c ->
            val i = if (Build.VERSION.SDK_INT >= 30) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG,
                )
            } else Intent(Settings.ACTION_SECURITY_SETTINGS)
            safeStart(c, i)
        },
        PermStep("post", "Post Notifications", "Lets the overlay service and screen recorder show their status notification.", Glyph.BELL, Permissions::postNotifications) { _ ->
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        PermStep("loc", "Approximate Location (optional)", "Live weather on the lock screen. Without it the weather widget stays empty.", Glyph.SUN, Permissions::location) { _ ->
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        },
        PermStep("home", "Default Home App (optional)", "Makes the suite your launcher.", Glyph.PLAY, Permissions::isDefaultHome) { c ->
            safeStart(c, Intent(Settings.ACTION_HOME_SETTINGS))
        },
    ) + (if (Permissions.isXiaomiFamily()) listOf(
        PermStep("miui", "Pop-ups and Lock-screen Display (Xiaomi)", "Allow \"Display pop-up windows while running in the background\" and \"Show on lock screen\" so the lock screen and AOD can start.", Glyph.PHONE, null) { c ->
            safeStart(c, Permissions.xiaomiPermEditorIntent(c))
        },
    ) else emptyList())

    fun missing() = steps.filter { it.granted?.invoke(ctx) == false }
    fun launchStep(s: PermStep) {
        lastLaunched = s.id
        s.launch(ctx)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        tick++
        if (auto) {
            val next = missing().firstOrNull { it.id != "loc" && it.id != "home" }
            if (next == null || next.id == lastLaunched) auto = false else launchStep(next)
        }
    }

    val missingNow = remember(tick) { missing() }
    IosScaffold("Permission Wizard", onBack) {
        IosSection(
            header = "One tap",
            footer = "Each step opens the right system screen. Come back and the wizard continues with the next one.",
        ) {
            IosButtonRow(if (missingNow.isEmpty()) "Everything is granted" else "Grant next missing permission") {
                val next = missingNow.firstOrNull { it.id != "loc" && it.id != "home" } ?: missingNow.firstOrNull()
                if (next != null) {
                    auto = true
                    launchStep(next)
                }
            }
        }
        IosSection(header = "Permissions") {
            steps.forEach { st ->
                val ok = st.granted?.invoke(ctx)
                IosRow(
                    st.title, st.desc, st.glyph,
                    glyphBg = when (ok) { true -> Color(0xFF34C759); false -> Color(0xFFFF9F0A); null -> Color(0xFF8E8E93) },
                    trailing = {
                        Text(
                            when (ok) { true -> "Granted"; false -> "Grant"; null -> "Open" },
                            color = if (ok == true) pal.uiSecondary else pal.accent, fontSize = 15.sp,
                        )
                    },
                    onClick = { auto = false; launchStep(st) },
                )
            }
        }
        IosSection(
            header = "Installed from an APK?",
            footer = "On Android 13 and newer, Accessibility and Notification Access stay greyed out until you open App info, tap the three-dot menu and choose \"Allow restricted settings\".",
        ) {
            IosButtonRow("Open App info") { safeStart(ctx, Permissions.appDetailsIntent(ctx)) }
        }
        IosSection(
            header = "System lock",
            footer = "The suite's lock screen is drawn above the system keyguard. Set the system screen lock to None or Swipe so unlocking does not ask twice.",
        ) {
            IosButtonRow("Open security settings") { safeStart(ctx, Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        }
    }
}
