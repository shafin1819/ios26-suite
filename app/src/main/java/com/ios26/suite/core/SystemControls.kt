package com.ios26.suite.core

import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import com.ios26.suite.admin.LockDeviceAdminReceiver
import com.ios26.suite.service.SystemAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

object SystemControls {
    val torchOn = MutableStateFlow(false)
    private var torchRegistered = false
    private var torchId: String? = null

    fun init(ctx: Context) {
        if (torchRegistered) return
        val cm = ctx.getSystemService(CameraManager::class.java) ?: return
        try {
            torchId = cm.cameraIdList.firstOrNull { id ->
                val c = cm.getCameraCharacteristics(id)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchId) torchOn.value = enabled
                }
            }, Handler(Looper.getMainLooper()))
            torchRegistered = true
        } catch (_: Exception) {
        }
    }

    fun toggleTorch(ctx: Context) {
        init(ctx)
        val id = torchId ?: return
        val cm = ctx.getSystemService(CameraManager::class.java) ?: return
        try {
            cm.setTorchMode(id, !torchOn.value)
        } catch (_: Exception) {
        }
    }

    fun brightness(ctx: Context): Float =
        Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f

    fun setBrightness(ctx: Context, fraction: Float): Boolean {
        if (!Settings.System.canWrite(ctx)) return false
        val cr = ctx.contentResolver
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (fraction * 255f).roundToInt().coerceIn(1, 255))
        return true
    }

    fun volume(ctx: Context): Float {
        val am = ctx.getSystemService(AudioManager::class.java)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
    }

    fun setVolume(ctx: Context, fraction: Float) {
        val am = ctx.getSystemService(AudioManager::class.java)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction * max).roundToInt().coerceIn(0, max), 0)
    }

    fun wifiOn(ctx: Context): Boolean =
        ctx.applicationContext.getSystemService(WifiManager::class.java)?.isWifiEnabled == true

    fun bluetoothOn(ctx: Context): Boolean =
        ctx.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true

    fun airplaneOn(ctx: Context): Boolean =
        Settings.Global.getInt(ctx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1

    fun mobileDataOn(ctx: Context): Boolean =
        Settings.Global.getInt(ctx.contentResolver, "mobile_data", 0) == 1

    fun openSettings(ctx: Context, action: String) {
        try {
            ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try {
                ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }

    fun openCamera(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }

    fun lockNow(ctx: Context): Boolean {
        if (SystemAccessibilityService.lockScreen()) return true
        return try {
            val dpm = ctx.getSystemService(DevicePolicyManager::class.java)
            if (dpm.isAdminActive(LockDeviceAdminReceiver.component(ctx))) {
                dpm.lockNow()
                true
            } else false
        } catch (_: Exception) {
            false
        }
    }
}
