plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.umair.glassnotify"
    compileSdk = 35
    defaultConfig { applicationId = "com.umair.glassnotify"; minSdk = 33; targetSdk = 35; versionCode = 1; versionName = "0.1" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
