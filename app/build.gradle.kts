import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
// local.properties (gitignored) wins over gradle.properties placeholders
// OPT_REGION optional: blank/absent means the SDK default region
fun optProp(name: String) = localProps.getProperty(name) ?: (project.findProperty(name) as String?) ?: ""
fun prop(name: String) = localProps.getProperty(name) ?: (project.findProperty(name) as String?) ?: error("Missing property $name")

android {
    namespace = "com.example.tamasha"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.tamasha"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["PARENT_ACCOUNT_ID"] = prop("PARENT_ACCOUNT_ID")
        manifestPlaceholders["PARENT_TOKEN"] = prop("PARENT_TOKEN")
        manifestPlaceholders["PARENT_REGION"] = optProp("PARENT_REGION")
        buildConfigField("String", "PARENT_ACCOUNT_ID", "\"${prop("PARENT_ACCOUNT_ID")}\"")
        buildConfigField("String", "CHILD_ACCOUNT_ID", "\"${prop("CHILD_ACCOUNT_ID")}\"")
        buildConfigField("String", "CHILD_REGION", "\"${optProp("CHILD_REGION")}\"")
        buildConfigField("String", "CHILD_TOKEN", "\"${prop("CHILD_TOKEN")}\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.clevertap.android:clevertap-android-sdk:7.3.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.work:work-runtime:2.9.1")
    // Push: Firebase Cloud Messaging
    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-messaging")
}

// Push needs app/google-services.json (register this package in Firebase). Without it the app still builds, push is just off.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
