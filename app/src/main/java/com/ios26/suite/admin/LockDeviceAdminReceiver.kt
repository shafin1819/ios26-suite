package com.ios26.suite.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context

class LockDeviceAdminReceiver : DeviceAdminReceiver() {
    companion object {
        fun component(ctx: Context) = ComponentName(ctx, LockDeviceAdminReceiver::class.java)
    }
}
