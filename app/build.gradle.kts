plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.glitchik.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.glitchik.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 22
        versionName = "0.20.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0-beta02")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("com.google.guava:guava:33.4.8-android")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// Compile the Rust JNI library before Android packaging. Generated .so files
// under app/src/main/jniLibs are build outputs and must not be committed.
val buildRustAndroid by tasks.registering(Exec::class) {
    group = "build"
    description = "Build Glitchik Rust core for supported Android ABIs."
    // cargo-ndk resolves the workspace metadata from its working directory.
    workingDir(rootProject.file("native"))
    commandLine(
        "cargo", "ndk",
        "-t", "arm64-v8a",
        "-t", "armeabi-v7a",
        "-t", "x86_64",
        "-p", "24",
        "-o", rootProject.file("app/src/main/jniLibs").absolutePath,
        "build",
        "--manifest-path", rootProject.file("native/Cargo.toml").absolutePath,
        "--package", "glitchik-android",
        "--release"
    )
}

tasks.named("preBuild").configure {
    dependsOn(buildRustAndroid)
}
