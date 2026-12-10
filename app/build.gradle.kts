import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    id("com.google.gms.google-services")
}

// Geoapify key for place names (free plan, no card). It lives in local.properties, which git
// ignores, as geoapify.api.key=... Without it the place picker still offers GPS and the map.
val geoapifyApiKey: String = rootProject.file("local.properties")
    .takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use { load(it) } } }
    ?.getProperty("geoapify.api.key")
    .orEmpty()

android {
    namespace = "com.wergogo.travelnote"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.wergogo.travelnote"
        minSdk = 28
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GEOAPIFY_API_KEY", "\"$geoapifyApiKey\"")
    }

    buildTypes {
        release {
            // R8: removes unused code/resources and obfuscates (keep the mapping file per release).
            isMinifyEnabled = true
            isShrinkResources = true
            // MapLibre ships native code for four CPU types. The release keeps 64-bit ARM only,
            // which covers phones from the last several years and keeps the APK small.
            ndk { abiFilters += listOf("arm64-v8a") }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true   // BuildConfig.VERSION_NAME for the version label on Profile
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true   // Robolectric renders previews with the app's resources
            all { it.systemProperties["robolectric.pixelCopyRenderMode"] = "hardware" }
        }
    }
}

// Renders every @Preview to a PNG during unit tests (./gradlew :app:recordRoborazziDebug), so
// screen changes can be checked without a phone or a sign-in. Output: app/build/outputs/roborazzi.
roborazzi {
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    generateComposePreviewRobolectricTests {
        enable = true
        packages = listOf("com.wergogo.travelnote")
        includePrivatePreviews = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(platform("com.google.firebase:firebase-bom:34.14.1"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Material Icons (not included transitively with material3)
    implementation("androidx.compose.material:material-icons-extended")

    // Core library desugaring (java.time on API < 26 — not strictly needed at minSdk 28 but ensures full java.time support)
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Location
    implementation(libs.play.services.location)

    // Maps: MapLibre with OpenFreeMap tiles (free, no key)
    implementation(libs.maplibre.android)

    // Test
    testImplementation(libs.kotlinx.coroutines.test)
    // Android's org.json is a stub in plain JVM tests; this is the real implementation
    testImplementation(libs.org.json)

    // Screenshot tests: Roborazzi on Robolectric, one generated test per @Preview
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.compose.preview.scanner.support)
    testImplementation(libs.composable.preview.scanner)
}