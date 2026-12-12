package com.ios26.suite.launcher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow

class AppEntry(
    val key: String,
    val label: String,
    val pkg: String,
    val component: ComponentName,
    val user: UserHandle,
    val category: String,
    val info: LauncherActivityInfo,
)

object AppRepository {
    val apps = MutableStateFlow<List<AppEntry>>(emptyList())
    private var registered = false

    fun start(ctx: Context) {
        val app = ctx.applicationContext
        reload(app)
        if (registered) return
        registered = true
        app.getSystemService(LauncherApps::class.java).registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = reload(app)
            override fun onPackageAdded(packageName: String, user: UserHandle) = reload(app)
            override fun onPackageChanged(packageName: String, user: UserHandle) = reload(app)
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload(app)
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload(app)
        })
    }

    fun reload(ctx: Context) {
        val la = ctx.getSystemService(LauncherApps::class.java)
        val um = ctx.getSystemService(UserManager::class.java)
        val list = um.userProfiles.flatMap { u ->
            la.getActivityList(null, u).map { ai ->
                val serial = um.getSerialNumberForUser(u)
                AppEntry(
                    key = "${ai.componentName.packageName}/${ai.componentName.className}/$serial",
                    label = ai.label.toString(),
                    pkg = ai.componentName.packageName,
                    component = ai.componentName,
                    user = u,
                    category = categoryName(ai.applicationInfo),
                    info = ai,
                )
            }
        }.sortedBy { it.label.lowercase() }
        apps.value = list
    }

    private fun categoryName(info: ApplicationInfo): String = when (info.category) {
        ApplicationInfo.CATEGORY_GAME -> "Games"
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> "Entertainment"
        ApplicationInfo.CATEGORY_IMAGE -> "Photo & Video"
        ApplicationInfo.CATEGORY_SOCIAL -> "Social"
        ApplicationInfo.CATEGORY_NEWS -> "News"
        ApplicationInfo.CATEGORY_MAPS -> "Travel"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
        ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Utilities"
        else -> if (info.flags and ApplicationInfo.FLAG_SYSTEM != 0) "Utilities" else "Other"
    }

    /** Packages of the default dialer, messages, browser and camera apps, used to seed the dock. */
    fun defaultDockPackages(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        return intents.mapNotNull {
            pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.filter { it != "android" }.distinct()
    }

    fun launch(ctx: Context, e: AppEntry, bounds: Rect?, noAnimation: Boolean) {
        val la = ctx.getSystemService(LauncherApps::class.java)
        val opts: Bundle? = if (noAnimation) ActivityOptions.makeCustomAnimation(ctx, 0, 0).toBundle() else null
        try {
            la.startMainActivity(e.component, e.user, bounds, opts)
        } catch (_: Exception) {
        }
    }

    fun openAppInfo(ctx: Context, e: AppEntry) {
        try {
            ctx.getSystemService(LauncherApps::class.java).startAppDetailsActivity(e.component, e.user, null, null)
        } catch (_: Exception) {
        }
    }

    fun uninstall(ctx: Context, e: AppEntry) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:${e.pkg}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}
