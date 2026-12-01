package com.example.tamasha

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : Activity() {

    companion object {
        /** Fixed event name for this app; only the properties are user-entered. */
        const val EVENT_NAME = "video_watched"
    }

    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        log = findViewById(R.id.tvLog)

        // Android 13+ needs a runtime permission to show push notifications
        if (android.os.Build.VERSION.SDK_INT >= 33) {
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
    }

    private fun text(id: Int) = findViewById<TextView>(id).text.toString().trim()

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
        // CHILD: Tamasha ID -> customerid
        val childProfile = HashMap(base).apply { if (brandId.isNotEmpty()) put("customerId", brandId) }

        App.parent(this)?.onUserLogin(parentProfile)
        App.child(this)?.onUserLogin(childProfile)

        findViewById<TextView>(R.id.tvStatus).text = "● Logged in as $composite"
        append("onUserLogin sent\n  PARENT: $parentProfile\n  CHILD : $childProfile")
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

    private fun append(msg: String) {
        log.text = if (log.text.toString() == "Nothing sent yet.") msg else msg + "\n\n" + log.text
    }
}
