plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

fun readGoldenPathAppVersion(): String {
    val file = rootProject.file("../../schemas/golden-path/app-version.json")
    check(file.isFile) { "Missing Golden Path app version SoT: ${file.invariantSeparatorsPath}" }
    val match = Regex(""""version"\s*:\s*"([^"]+)"""").find(file.readText())
    val version = match?.groupValues?.get(1)?.trim().orEmpty()
    check(version.isNotEmpty()) { "schemas/golden-path/app-version.json missing version" }
    return version
}

android {
    namespace = "org.aetherfeed.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "org.aetherfeed.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = readGoldenPathAppVersion()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    val uploadStoreFile = System.getenv("GOLDENPATH_UPLOAD_STORE_FILE")?.trim()
    if (!uploadStoreFile.isNullOrBlank()) {
        signingConfigs.create("upload") {
            storeFile = file(uploadStoreFile)
            storePassword = System.getenv("GOLDENPATH_UPLOAD_STORE_PASSWORD")?.trim().orEmpty()
            keyAlias = System.getenv("GOLDENPATH_UPLOAD_KEY_ALIAS")?.trim() ?: "upload"
            keyPassword = System.getenv("GOLDENPATH_UPLOAD_KEY_PASSWORD")?.trim().orEmpty()
        }
        buildTypes.named("release").configure {
            signingConfig = signingConfigs.getByName("upload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":shared-domain"))
    implementation(project(":shared-vault"))
    implementation(project(":shared-ui"))

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    val room = "2.8.5"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    implementation("net.zetetic:sqlcipher-android:4.21.0")
    implementation("androidx.sqlite:sqlite:2.4.0")
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("app.cash.sqldelight:android-driver:2.4.1")
    implementation("app.cash.sqldelight:sqlite-driver:2.4.1")
    implementation("app.cash.sqldelight:coroutines-extensions:2.4.1")
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")
    implementation("com.google.crypto.tink:tink-android:1.24.0")

    implementation("com.google.dagger:hilt-android:2.61")
    ksp("com.google.dagger:hilt-compiler:2.61")
    ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")

    implementation("org.unifiedpush.android:connector:3.3.6") {
        // Connector pulls JVM tink; app already uses tink-android — exclude to avoid duplicate classes.
        exclude(group = "com.google.crypto.tink", module = "tink")
    }

    // FOSS Apache-2.0 QR scanner for pairing
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    testImplementation("androidx.test:core:1.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("androidx.room:room-testing:$room")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:rules:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    // FOSS ONLY: No proprietary Play Services or closed telemetry SDKs
}
