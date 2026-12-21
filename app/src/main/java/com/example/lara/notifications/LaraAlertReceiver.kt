package com.example.lara.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class LaraAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(LaraNotificationHelper.EXTRA_TITLE) ?: "Lara"
        val body = intent.getStringExtra(LaraNotificationHelper.EXTRA_BODY) ?: "Your alert is ready."
        val notifId = intent.getIntExtra(LaraNotificationHelper.EXTRA_NOTIF_ID, 1001)
        LaraNotificationHelper.showNotification(context, notifId, title, body)
    }
}
