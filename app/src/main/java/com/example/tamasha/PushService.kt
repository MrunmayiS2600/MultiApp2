package com.example.tamasha

import com.clevertap.android.sdk.pushnotification.fcm.CTFcmMessageHandler
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM messages for BOTH CleverTap projects. The SDK reads wzrk_acct_id from the
 * payload and renders the push through the matching instance (parent or child).
 */
class PushService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        App.pushTokenToBoth(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Make sure both instances exist before the SDK looks one up by account id.
        App.parent(applicationContext)
        App.child(applicationContext)
        CTFcmMessageHandler().createNotification(applicationContext, message)
    }
}
