plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  // Google Services is applied conditionally below so builds succeed even without
  // a google-services.json (guest-only mode). See the setup guide for the file.
}

android {
  namespace = "com.example"
  compileSdk = 36
  // Pinned to the NDK actually installed in this SDK. The project has no native
  // code, but without an explicit version some IDE tooling (Gradle Tooling API
  // "phased" sync) probes for AGP's built-in default NDK version and fails hard
  // if that exact version isn't installed (surfaces as an opaque "25.0.1" error
  // with no further context). Pinning removes the ambiguity.
  ndkVersion = "28.2.13676358"

  defaultConfig {
    applicationId = "com.aistudio.plantiaai.kqnxzy"
    minSdk = 24
    targetSdk = 34
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // A release keystore is only wired up when its environment variables are set
  // (KEYSTORE_PATH / STORE_PASSWORD / KEY_PASSWORD). This lets anyone build a
  // debug APK — and even a release APK — without first creating a keystore.
  val releaseKeystorePath = System.getenv("KEYSTORE_PATH")
  val hasReleaseKeystore = releaseKeystorePath != null && file(releaseKeystorePath).exists()

  signingConfigs {
    if (hasReleaseKeystore) {
      create("release") {
        storeFile = file(releaseKeystorePath!!)
        storePassword = System.getenv("STORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
        keyPassword = System.getenv("KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // R8 full mode: shrink + obfuscate the code and strip unused resources so the
      // shipped APK is hard to decompile/analyse (class, method and field names are
      // renamed; dead code removed). Keep rules live in proguard-rules.pro.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Sign with the real upload key when it is available, otherwise fall back
      // to the auto-generated debug key so `assembleRelease` never hard-fails.
      signingConfig = if (hasReleaseKeystore) {
        signingConfigs.getByName("release")
      } else {
        signingConfigs.getByName("debug")
      }
    }
    debug {
      // Uses the default debug keystore Android generates automatically —
      // no manual debug.keystore file required.
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  // Safety net: provider keys belong to the relay (relay/.dev.vars or Cloudflare
  // secrets). Even if an old .env still lists them, they never reach the APK.
  ignoreList.add("GEMINI_API_KEY")
  ignoreList.add("PLANTNET_API_KEY")
  ignoreList.add("PERENUAL_API_KEY")
  ignoreList.add("TREFLE_API_KEY")
  ignoreList.add("ADMIN_EMAIL")
  ignoreList.add("sdk.*")
}

// Room exports its schema so database migrations can be reviewed and tested.
ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

// Apply Google Services only when google-services.json is present. This lets
// contributors build the APK in guest-only mode without configuring Firebase.
// The runtime falls back to guest mode if FirebaseApp.getApps() is empty.
if (file("google-services.json").exists()) {
  apply(plugin = "com.google.gms.google-services")
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
