plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing is controlled by CI secrets (see docs/SIGNING.md).
// When GLITCHIK_KEYSTORE_PATH is provided the release build is signed with
// the permanent project key so updates install over previous versions;
// without it the build stays a plain debug build.
val releaseKeystorePath = System.getenv("GLITCHIK_KEYSTORE_PATH")

android {
    namespace = "com.glitchik.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.glitchik.app"
        // Android 5.0: widest practical floor for Media3/Compose/Coil stack.
        minSdk = 21
        targetSdk = 36
        versionCode = 27
        versionName = "0.22.7"
    }

    signingConfigs {
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("GLITCHIK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("GLITCHIK_KEY_ALIAS")
                keyPassword = System.getenv("GLITCHIK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        jniLibs {
            // Modern packaging: AGP aligns bundled .so files to 16 KB pages (Android 15/16 devices).
            useLegacyPackaging = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

tasks.withType<org.gradle.api.tasks.testing.Test> {
    useJUnitPlatform()
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    // Pinned stable 1.3.1: last Material3 line with minSdk 21 (Android 5.0).
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt.coil3:coil-compose:3.0.4") // Apache-2.0: local/embedded album artwork loading

    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("com.google.guava:guava:33.4.8-android")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Pure-Kotlin extractor module (Audius/SoundCloud parsing/direct media).
    implementation(project(":extractors"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
