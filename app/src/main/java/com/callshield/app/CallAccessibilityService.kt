package com.callshield.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class CallAccessibilityService : AccessibilityService() {
    companion object {
        var lastApp = "Other"
        private val apps = mapOf(
            "com.whatsapp" to "WhatsApp", "com.whatsapp.w4b" to "WhatsApp",
            "org.telegram.messenger" to "Telegram", "com.instagram.android" to "Instagram"
        )
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val p = event?.packageName?.toString() ?: return
        apps[p]?.let { lastApp = it }
    }
    override fun onInterrupt() {}
}
