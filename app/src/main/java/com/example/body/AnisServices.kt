package com.example.body

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.accessibility.AccessibilityEvent
import com.example.core.SensitiveDataGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotification(
    val id: String,
    val appPackage: String,
    val title: String,
    val text: String,
    val timestampMillis: Long
)

object AnisServiceBridge {
    private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
    val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()

    private val _notificationListenerConnected = MutableStateFlow(false)
    val notificationListenerConnected: StateFlow<Boolean> = _notificationListenerConnected.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _lastScreenPackage = MutableStateFlow("None")
    val lastScreenPackage: StateFlow<String> = _lastScreenPackage.asStateFlow()

    private var accessibilityRef: AnisAccessibilityService? = null

    fun setNotificationListenerConnected(connected: Boolean) {
        _notificationListenerConnected.value = connected
    }

    fun recordNotification(item: CapturedNotification) {
        if (SensitiveDataGuard.containsSensitiveSecret(item.text) ||
            SensitiveDataGuard.containsSensitiveSecret(item.title)
        ) {
            return // Security rule: never cache OTPs/passwords in assistant notification buffer
        }
        val current = _notifications.value.filterNot { it.id == item.id }
        _notifications.value = (listOf(item) + current).take(30)
    }

    fun removeNotification(id: String) {
        _notifications.value = _notifications.value.filterNot { it.id == id }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    fun attachAccessibility(service: AnisAccessibilityService?) {
        accessibilityRef = service
        _accessibilityConnected.value = service != null
    }

    fun updateActiveScreen(packageName: String) {
        _lastScreenPackage.value = packageName
    }

    fun performGlobalActionSafe(action: Int): Boolean {
        return accessibilityRef?.performGlobalAction(action) ?: false
    }
}

class AnisNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        AnisServiceBridge.setNotificationListenerConnected(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        AnisServiceBridge.setNotificationListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val item = sbn ?: return
        val extras = item.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        AnisServiceBridge.recordNotification(
            CapturedNotification(
                id = item.key ?: "${item.packageName}_${item.postTime}",
                appPackage = item.packageName,
                title = title.ifBlank { item.packageName },
                text = text,
                timestampMillis = item.postTime
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        AnisServiceBridge.removeNotification(key)
    }
}

class AnisAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        AnisServiceBridge.attachAccessibility(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) {
            AnisServiceBridge.updateActiveScreen(pkg)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        AnisServiceBridge.attachAccessibility(null)
        super.onDestroy()
    }
}
