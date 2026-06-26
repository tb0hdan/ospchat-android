pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OSPChat"
include(":app")

// `ospchat-shared` is built from source via a Gradle composite build. The
// `ospchat-shared/` git submodule (pinned to a release tag) is wired in with
// includeBuild, so Gradle transparently substitutes the
// `com.ospchat:ospchat-shared` dependency declared in app/build.gradle.kts
// with the local project and compiles it from source. This keeps the whole
// app reproducible from source — no GitHub Packages / mavenLocal binary
// fetch and no `read:packages` auth token — which is also what F-Droid
// requires to build (the prior `maven.pkg.github.com` repo was an
// unknown/auth-gated Maven repo that the F-Droid scanner rejects).
//
// After cloning, run `git submodule update --init` (or clone with
// `--recurse-submodules`) so the source is present. To move to a newer
// shared release, advance the submodule to the new tag:
//   git -C ospchat-shared fetch --tags && git -C ospchat-shared checkout vX.Y.Z
// and keep the `ospchatShared` coordinate in gradle/libs.versions.toml in sync.
//
// The composite build is a separate Gradle build, so the Android Gradle Plugin
// inside ospchat-shared resolves the SDK location independently — from
// ANDROID_HOME / ANDROID_SDK_ROOT, or its own local.properties. CI and F-Droid
// set ANDROID_HOME, but a plain local checkout that only has `sdk.dir` in this
// project's local.properties would leave the included build unable to find the
// SDK. Mirror it across so `./gradlew` works without an env var. (`local.properties`
// is git-ignored in ospchat-shared, so this never dirties the submodule.)
val sdkEnv = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
val rootLocalProps = file("local.properties")
val sharedLocalProps = file("ospchat-shared/local.properties")
if (sdkEnv == null && rootLocalProps.exists() && !sharedLocalProps.exists()) {
    sharedLocalProps.writeText(rootLocalProps.readText())
}

includeBuild("ospchat-shared")
