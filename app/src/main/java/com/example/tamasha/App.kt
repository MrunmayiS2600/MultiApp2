package com.example.tamasha

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.clevertap.android.sdk.ActivityLifecycleCallback
import com.clevertap.android.sdk.CleverTapAPI
import com.clevertap.android.sdk.CleverTapInstanceConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

class App : Application() {

    override fun onCreate() {
        ActivityLifecycleCallback.register(this)
        super.onCreate()
        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE)
        createNotificationChannel()
        // Create BOTH instances at launch: a push can arrive before any screen opens.
        parent(this)
        child(this)
        registerFcmToken()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(PUSH_CHANNEL_ID, PUSH_CHANNEL_ID, NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** One device = one FCM token; hand the same token to both CleverTap projects. */
    private fun registerFcmToken() {
        if (FirebaseApp.getApps(this).isEmpty()) {
            Log.w(TAG, "Firebase not configured (app/google-services.json missing): push is disabled")
            return
        }
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            task.result?.let { pushTokenToBoth(this, it) }
        }
    }

    companion object {
        private const val TAG = "TamashaApp"
        /** Channel id to select in the CleverTap push campaign (Advanced > Channel ID). */
        const val PUSH_CHANNEL_ID = "HI"

        /** PARENT project: default instance, configured through the manifest. */
        fun parent(ctx: Context): CleverTapAPI? = CleverTapAPI.getDefaultInstance(ctx)

        /** CHILD project: additional instance created from BuildConfig credentials. */
        fun child(ctx: Context): CleverTapAPI? {
            val region = BuildConfig.CHILD_REGION
            val cfg = if (region.isBlank()) {
                CleverTapInstanceConfig.createInstance(ctx, BuildConfig.CHILD_ACCOUNT_ID, BuildConfig.CHILD_TOKEN)
            } else {
                CleverTapInstanceConfig.createInstance(ctx, BuildConfig.CHILD_ACCOUNT_ID, BuildConfig.CHILD_TOKEN, region)
            }
            return CleverTapAPI.instanceWithConfig(ctx, cfg)
        }

        fun pushTokenToBoth(ctx: Context, token: String) {
            parent(ctx)?.pushFcmRegistrationId(token, true)
            child(ctx)?.pushFcmRegistrationId(token, true)
            Log.d(TAG, "FCM token registered with parent + child")
        }
    }
}
