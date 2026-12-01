package com.example.tamasha

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : Activity() {

    companion object {
        /** Fixed event name for this app; only the property values are user-entered. */
        const val EVENT_NAME = "video_watched"

        private const val PREFS = "session"
        private const val K_LOGGED_IN = "logged_in"
        private const val K_COMPOSITE = "composite"
        private const val K_PHONE = "phone"
        private const val K_EMAIL = "email"
        private const val K_BRAND_ID = "brand_id"

        // separate from the login session so logout does not touch it
        private const val APP_STATE = "app_state"
        private const val K_ASKED_NOTIF = "asked_notif_permission"
    }

    private lateinit var log: TextView
    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }
    private val appState by lazy { getSharedPreferences(APP_STATE, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        log = findViewById(R.id.tvLog)

        // Android 13+ needs a runtime permission to show push notifications
        // Ask at most once, and only if it isn't already granted (logout never resets it).
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !appState.getBoolean(K_ASKED_NOTIF, false)
        ) {
            appState.edit().putBoolean(K_ASKED_NOTIF, true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        // edge-to-edge: keep content clear of system bars and the keyboard
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scroll)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.btnLogin).setOnClickListener { login() }
        findViewById<Button>(R.id.btnEvent).setOnClickListener { pushEvent() }
        findViewById<Button>(R.id.btnLogout).setOnClickListener { confirmLogout() }

        render()
    }

    private fun text(id: Int) = findViewById<TextView>(id).text.toString().trim()

    private fun show(id: Int, visible: Boolean) {
        findViewById<View>(id).visibility = if (visible) View.VISIBLE else View.GONE
    }

    /** Logged out: login form only. Logged in: profile + event trigger + logout. */
    private fun render() {
        val loggedIn = prefs.getBoolean(K_LOGGED_IN, false)
        show(R.id.cardLogin, !loggedIn)
        show(R.id.cardProfile, loggedIn)
        show(R.id.cardEvent, loggedIn)
        show(R.id.btnLogout, loggedIn)
        if (loggedIn) {
            val composite = prefs.getString(K_COMPOSITE, "") ?: ""
            findViewById<TextView>(R.id.tvAvatar).text = composite.take(1).uppercase()
            findViewById<TextView>(R.id.tvProfileName).text = composite
            findViewById<TextView>(R.id.tvPhoneVal).text = prefs.getString(K_PHONE, "").orEmpty().ifEmpty { "-" }
            findViewById<TextView>(R.id.tvEmailVal).text = prefs.getString(K_EMAIL, "").orEmpty().ifEmpty { "-" }
            findViewById<TextView>(R.id.tvBrandVal).text = prefs.getString(K_BRAND_ID, "").orEmpty().ifEmpty { "-" }
        }
    }

    /** STEP 1: onUserLogin on BOTH instances. Composite ID is the Identity. */
    private fun login() {
        val composite = text(R.id.etComposite)
        val phone = text(R.id.etPhone)
        val email = text(R.id.etEmail)
        val brandId = text(R.id.etBrandId)
        if (composite.isEmpty()) { append("Composite ID is required"); return }

        val base = hashMapOf<String, Any>("Identity" to composite)
        if (phone.isNotEmpty()) base["Phone"] = phone
        if (email.isNotEmpty()) base["Email"] = email

        // PARENT: Tamasha ID -> customer_tamasha_id
        val parentProfile = HashMap(base).apply { if (brandId.isNotEmpty()) put("customer_tamasha_id", brandId) }
        // CHILD: Tamasha ID -> customerId
        val childProfile = HashMap(base).apply { if (brandId.isNotEmpty()) put("customerId", brandId) }

        App.parent(this)?.onUserLogin(parentProfile)
        App.child(this)?.onUserLogin(childProfile)

        // keep the session until the user logs out
        prefs.edit()
            .putBoolean(K_LOGGED_IN, true)
            .putString(K_COMPOSITE, composite)
            .putString(K_PHONE, phone)
            .putString(K_EMAIL, email)
            .putString(K_BRAND_ID, brandId)
            .commit()
        listOf(R.id.etComposite, R.id.etPhone, R.id.etEmail, R.id.etBrandId).forEach {
            findViewById<TextView>(it).text = ""
        }

        append("onUserLogin sent\n  PARENT: $parentProfile\n  CHILD : $childProfile")
        render()
    }

    /** STEP 2: event to BOTH. Parent gets "tamasha_<event>", child gets the plain name. */
    private fun pushEvent() {
        val name = EVENT_NAME

        val props = HashMap<String, Any>()
        listOf(R.id.etK1 to R.id.etV1, R.id.etK2 to R.id.etV2, R.id.etK3 to R.id.etV3).forEach { (k, v) ->
            val key = text(k)
            val value = text(v)
            if (key.isNotEmpty() && value.isNotEmpty()) {
                props[key] = value.toLongOrNull() ?: value.toDoubleOrNull() ?: value
            }
        }

        val parentName = "tamasha_$name"
        App.parent(this)?.pushEvent(parentName, props)
        App.child(this)?.pushEvent(name, props)

        append("pushEvent sent\n  PARENT: $parentName $props\n  CHILD : $name $props")
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Log out?")
            .setMessage("This removes the saved login details from this device. You will need to log in again.")
            .setPositiveButton("Log out") { _, _ -> logout() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /**
     * Removes the saved login details (the "creds") from this device and returns to the login form.
     * App data, the push permission and the FCM token are left alone, so nothing is re-asked.
     */
    private fun logout() {
        prefs.edit().clear().commit()
        log.text = "Nothing sent yet."
        render()
    }

    private fun append(msg: String) {
        log.text = if (log.text.toString() == "Nothing sent yet.") msg else msg + "\n\n" + log.text
    }
}
