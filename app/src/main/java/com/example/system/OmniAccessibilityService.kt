package com.example.system

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class OmniAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Used passively for instant global split-screen actions and service readiness.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance == this) {
            instance = null
        }
        super.onDestroy()
    }

    fun triggerSplitScreen(): Boolean {
        return runCatching {
            performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        }.getOrDefault(false)
    }

    companion object {
        @Volatile
        var instance: OmniAccessibilityService? = null
            private set
    }
}
