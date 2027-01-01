plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.glitchik.app"
    compileSdk = 37
    compileSdkMinor = 0

    defaultConfig {
        applicationId = "com.glitchik.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 25
        versionName = "0.22.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

}

dependencies {
    implementation("io.github.kyant0:backdrop:2.0.1")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")
    implementation("com.github.teamnewpipe:NewPipeExtractor:v0.26.5")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    // Explicit beta is required for the public Material 3 Expressive theme and motion APIs.
    implementation("androidx.compose.material3:material3:1.5.0-beta02")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt.coil3:coil-compose:3.4.0") // Apache-2.0: local/embedded album artwork loading

    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("com.google.guava:guava:33.4.8-android")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}

// Optional Rust JNI build. The Android app works without the native library
// (GlitchikRustBridge reports unavailable); when cargo-ndk and an Android NDK
// are installed, preBuild compiles libglitchik_ffi.so for the supported ABIs.
// Correct cargo invocation: `-p` only selects the package after `build`.
val buildRustJni by tasks.registering(Exec::class) {
    group = "build"
    description = "Build the Glitchik Rust core JNI library for Android ABIs."
    workingDir(rootProject.file("rust"))
    val outputDir = rootProject.file("app/src/main/jniLibs")
    commandLine(
        "cargo", "ndk",
        "-t", "arm64-v8a",
        "-t", "armeabi-v7a",
        "-t", "x86_64",
        "-o", outputDir.absolutePath,
        "build", "--release", "-p", "glitchik-ffi"
    )
    onlyIf {
        try {
            val process = ProcessBuilder("cargo", "ndk", "--version")
                .redirectErrorStream(true)
                .start()
            process.inputStream.use { it.readBytes() }
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(buildRustJni)
}

