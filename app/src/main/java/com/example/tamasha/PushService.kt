package com.example.tamasha

import android.os.Bundle
import com.clevertap.android.sdk.CleverTapAPI
import com.clevertap.android.sdk.pushnotification.fcm.CTFcmMessageHandler
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM messages for BOTH CleverTap projects. The SDK renders a push through the instance
 * whose account id equals the payload's wzrk_acct_id (exact match).
 *
 * The dashboard stamps parent pushes with the project's base id (e.g. XXX-XXX-XXXX) while this
 * app's parent instance may use a suffixed id (e.g. XXX-XXX-XXXX-SUFFIX). We map base -> configured id
 * so the push finds its instance instead of being dropped ("cleverTapAPI is null").
 */
class PushService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        App.pushTokenToBoth(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Make sure both instances exist before the SDK looks one up by account id.
        App.parent(applicationContext)
        App.child(applicationContext)

        val extras = Bundle().apply { message.data.forEach { (k, v) -> putString(k, v) } }
        val acct = extras.getString("wzrk_acct_id")
        val parentId = BuildConfig.PARENT_ACCOUNT_ID
        if (acct != null && acct != parentId && parentId.startsWith("$acct-")) {
            extras.putString("wzrk_acct_id", parentId)
        }

        if (CleverTapAPI.getNotificationInfo(extras).fromCleverTap) {
            CleverTapAPI.createNotification(applicationContext, extras)
        } else {
            CTFcmMessageHandler().createNotification(applicationContext, message)
        }
    }
}
