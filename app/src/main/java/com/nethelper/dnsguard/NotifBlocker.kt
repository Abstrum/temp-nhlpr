package com.nethelper.dnsguard

import android.app.Notification
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Hosts the Private DNS enforcement (instant revert) and removes the Android
 * system's "Private DNS server cannot be accessed" message. Runs as a
 * notification listener rather than an accessibility service, so it does not
 * appear in the enabled-accessibility-services list that some banking apps
 * check for. It only looks at notifications from the Android system itself
 * and never opens or stores any other app's notifications.
 */
class NotifBlocker : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            DnsEnforcer.enforce(this@NotifBlocker)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            DnsEnforcer.enforce(this@NotifBlocker)
            handler.postDelayed(this, 5_000)
        }
    }

    private val systemPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.networkstack",
        "com.google.android.networkstack"
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        DnsEnforcer.enforce(this)
        val r = contentResolver
        try {
            r.registerContentObserver(Settings.Global.getUriFor(DnsEnforcer.MODE_KEY), false, observer)
            r.registerContentObserver(Settings.Global.getUriFor(DnsEnforcer.SPEC_KEY), false, observer)
        } catch (_: Exception) {
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        try {
            activeNotifications?.forEach { check(it) }
        } catch (_: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) check(sbn)
    }

    private fun check(sbn: StatusBarNotification) {
        if (DnsEnforcer.host(this).isBlank()) return
        if (sbn.packageName !in systemPackages) return
        val extras = sbn.notification?.extras ?: return
        val text = listOf(
            extras.getCharSequence(Notification.EXTRA_TITLE),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
        ).joinToString(" ") { it?.toString() ?: "" }
        if (text.contains("private dns", true)) {
            try {
                cancelNotification(sbn.key)
            } catch (_: Exception) {
            }
        }
    }

    override fun onListenerDisconnected() {
        // Switched off while the guard is meant to be running: switch it back on at once.
        if (DnsEnforcer.host(this).isNotBlank()) NotifAccess.enable(this)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        try {
            contentResolver.unregisterContentObserver(observer)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
