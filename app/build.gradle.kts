plugins { id("com.android.application") version "8.9.2"; id("org.jetbrains.kotlin.android") version "2.1.20" }
kotlin { jvmToolchain(17) }
android {
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 namespace = "io.onehome.launcher"; compileSdk = 35
 defaultConfig { applicationId = "io.onehome.launcher"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1-alpha" }
}
