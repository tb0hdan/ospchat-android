plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val projectVersion: String =
    providers
        .fileContents(rootProject.layout.projectDirectory.file("VERSION"))
        .asText
        .get()
        .trim()

// Derive a monotonically increasing versionCode from the semantic VERSION
// (major.minor.patch) so every release ships a unique, increasing code —
// required by F-Droid (and Android) to offer updates. Scheme:
// major*10000 + minor*100 + patch, which preserves the version history's
// ordering (e.g. 0.2.6 -> 206, 0.2.7 -> 207, 1.0.0 -> 10000). Assumes minor
// and patch each stay below 100, which matches the project's versioning.
val projectVersionCode: Int =
    projectVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
        major * 10000 + minor * 100 + patch
    }

android {
    namespace = "com.ospchat.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ospchat.android"
        minSdk = 26
        targetSdk = 35
        versionCode = projectVersionCode
        versionName = projectVersion
        // Exposes the project version as `R.string.app_version_name` so the
        // About screen can render it without enabling BuildConfig.
        resValue("string", "app_version_name", projectVersion)
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources.excludes +=
            listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/INDEX.LIST",
                "/META-INF/io.netty.versions.properties",
                // BouncyCastle (bcprov-jdk18on, added by ospchat-shared 0.2.8
                // for Ed25519) ships an OSGi manifest under a JDK 9
                // multi-release path that collides with another jar's copy
                // during APK packaging. Android doesn't use OSGi, so the
                // safe move is to drop it. Phase 2a multi-network bridging.
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            )
    }
}

// Match the Makefile's expected output path:
// app/build/outputs/apk/debug/ospchat-<VERSION>-debug.apk
base {
    archivesName.set("ospchat-$projectVersion")
}

dependencies {
    // Shared Kotlin Multiplatform module: DTOs, wire protocol, Room data
    // layer, identity, peer discovery, attachment + avatar stores,
    // repositories, use cases, MessageClient + MessageServer. Built from
    // source: the `ospchat-shared/` git submodule is wired in as a Gradle
    // composite build (`includeBuild` in settings.gradle.kts), which
    // substitutes this `com.ospchat:ospchat-shared` coordinate with the local
    // project. To move to a newer shared release, advance the submodule to the
    // new tag and bump `ospchatShared` in gradle/libs.versions.toml to match.
    implementation(libs.ospchat.shared)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    // Extended icon set — pulls in the long-tail icons we need for the
    // call UI (CallEnd, Mic, MicOff). Adds ~5 MB to the APK but isn't
    // worth maintaining custom vector drawables for half a dozen icons.
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.emoji2.bundled)
    implementation(libs.androidx.emoji2.emojipicker)
    implementation(libs.coil.compose)
    implementation(libs.androidx.exifinterface)
    // libwebrtc Android bindings via Stream's actively-maintained fork
    // (Google abandoned the official google-webrtc Android library in 2019).
    // Keeps the `org.webrtc.*` package namespace so the wrapping code looks
    // identical to any other WebRTC Android integration.
    implementation(libs.stream.webrtc.android)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.status.pages)
    // Range-request streaming for Seed Mode large-file downloads — browsers
    // and download managers can resume an interrupted APK / DMG pull.
    implementation(libs.ktor.server.partial.content)
    implementation(libs.ktor.server.auto.head.response)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)

    implementation(libs.zxing.core)

    runtimeOnly(libs.slf4j.nop)
}
