package com.vishal.appletvlauncher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class HomeBridgeService : AccessibilityService() {

    companion object {
        @Volatile
        var allowStockFireOsUntil: Long = 0L

        fun temporarilyAllowFireOs(durationMs: Long = 10000L) {
            allowStockFireOsUntil = SystemClock.elapsedRealtime() + durationMs
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == "com.amazon.tv.launcher") {
            if (SystemClock.elapsedRealtime() < allowStockFireOsUntil) return
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            startActivity(launchIntent)
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_MENU && event.action == KeyEvent.ACTION_DOWN) {
            sendBroadcast(Intent(MainActivity.ACTION_TOGGLE_SIDE_MENU).setPackage(packageName))
        }
        return super.onKeyEvent(event)
    }

    override fun onInterrupt() {}
}
