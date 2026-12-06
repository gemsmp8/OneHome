plugins {
 id("com.android.application") version "9.5.3"
 id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}
android {
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 namespace = "io.onehome.launcher"
 compileSdk { version = release(37) { minorApiLevel = 2 } }
 defaultConfig {
  applicationId = "io.onehome.launcher"
  minSdk = 26
  targetSdk = 35
  versionCode = 1
  versionName = "0.1-alpha"
  resValue("string", "app_name", "OneHome")
 }
 flavorDimensions += "distribution"
 productFlavors {
  create("deviceTest") {
   dimension = "distribution"
   applicationIdSuffix = ".devicetest"
   versionNameSuffix = "-device-test"
   resValue("string", "app_name", "OneHome Device Test")
  }
 }
 buildFeatures { compose = true }
}

dependencies {
 implementation("androidx.activity:activity-compose:1.13.0")
 implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
 implementation("org.jetbrains.compose.material:material:1.13.0")
 implementation("org.jetbrains.compose.ui:ui:1.13.0")
 implementation("org.jetbrains.compose.ui:ui-tooling-preview:1.13.0")
 implementation("io.github.kyant0:backdrop:2.0.2")
 debugImplementation("org.jetbrains.compose.ui:ui-tooling:1.13.0")
}
