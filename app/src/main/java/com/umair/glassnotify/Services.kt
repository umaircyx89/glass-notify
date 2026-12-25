package com.umair.glassnotify

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.Notification
import android.content.*
import android.graphics.PixelFormat
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout

class Listener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        if (sbn.packageName == packageName || sbn.isOngoing || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val app = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        Store.add(this, Item(app, title, text, sbn.postTime))
    }
}

class LockOverlay : AccessibilityService() {
    private var view: View? = null
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_ON && getSystemService(KeyguardManager::class.java).isKeyguardLocked) show() else hide()
        }
    }

    override fun onServiceConnected() {
        val f = IntentFilter()
        f.addAction(Intent.ACTION_SCREEN_ON)
        f.addAction(Intent.ACTION_SCREEN_OFF)
        f.addAction(Intent.ACTION_USER_PRESENT)
        registerReceiver(receiver, f)
    }

    private fun show() {
        hide()
        val items = Store.all(this).take(3)
        if (items.isEmpty()) return
        val wall = Wall.load(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        items.forEach {
            val card = GlassCard(this, wall, "${it.app}: ${it.title}", it.text)
            card.setOnClickListener { hide() }
            box.addView(card, cardParams())
        }
        val p = WindowManager.LayoutParams(-1, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP
        p.y = wall.height * 28 / 100
        getSystemService(WindowManager::class.java).addView(box, p)
        view = box
    }

    private fun hide() {
        view?.let { getSystemService(WindowManager::class.java).removeView(it) }
        view = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        hide()
        super.onDestroy()
    }
}
