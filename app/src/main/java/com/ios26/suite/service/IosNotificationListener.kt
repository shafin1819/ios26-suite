package com.ios26.suite.service

import android.app.Notification
import android.content.pm.PackageManager
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ios26.suite.core.Bus
import com.ios26.suite.core.CallAction
import com.ios26.suite.core.CallInfo
import com.ios26.suite.core.NotifItem
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.island.IslandModule
import com.ios26.suite.island.IslandState
import com.ios26.suite.island.IslandTransient

class IosNotificationListener : NotificationListenerService() {
    companion object {
        @Volatile var instance: IosNotificationListener? = null
        fun dismiss(key: String) {
            instance?.cancelNotification(key)
        }

        fun dismissAll() {
            instance?.cancelAllNotifications()
        }
    }

    private val names = HashMap<String, String>()
    private val seen = HashSet<String>()

    override fun onListenerConnected() {
        instance = this
        refresh(false)
        MediaSessionTracker.start(this)
    }

    override fun onListenerDisconnected() {
        instance = null
        MediaSessionTracker.reset()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        refresh(true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        refresh(false)
    }

    private fun appName(pkg: String): String = names.getOrPut(pkg) {
        try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg
        }
    }

    private fun toItem(sbn: StatusBarNotification): NotifItem? {
        val n = sbn.notification
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null
        return NotifItem(sbn.key, sbn.packageName, appName(sbn.packageName), title, text, sbn.postTime, n.contentIntent, sbn.isClearable)
    }

    private fun refresh(posted: Boolean) {
        val active = try {
            activeNotifications?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        var call: CallInfo? = null
        val items = ArrayList<NotifItem>()
        for (sbn in active) {
            val n = sbn.notification
            if (sbn.packageName == packageName) continue
            if (n.category == Notification.CATEGORY_CALL) {
                val ex = n.extras
                val type = ex.getInt(Notification.EXTRA_CALL_TYPE, -1)
                val incoming = type == Notification.CallStyle.CALL_TYPE_INCOMING
                val caller = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().ifEmpty { "Call" }
                val acts = n.actions.orEmpty().filter { it.actionIntent != null }.take(2)
                    .map { CallAction(it.title?.toString().orEmpty(), it.actionIntent) }
                call = CallInfo(caller, incoming, n.`when`, acts)
                continue
            }
            if (sbn.isOngoing) continue
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
            val item = toItem(sbn) ?: continue
            items.add(item)
            if (posted) {
                val id = sbn.key + sbn.postTime
                if (seen.add(id)) maybeFlash(item)
            }
        }
        Bus.call.value = call
        Bus.notifications.value = items.sortedByDescending { it.whenMs }
    }

    private fun maybeFlash(item: NotifItem) {
        if (!SuiteStore.settings.value.islandEnabled) return
        val pm = getSystemService(PowerManager::class.java)
        if (pm?.isInteractive != true) return
        IslandState.flash(IslandTransient(IslandModule.NOTIFICATION, item), 4500)
    }
}
