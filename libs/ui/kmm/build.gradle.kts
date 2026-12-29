import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.compose")
    alias(libs.plugins.kotlin.compose)
    id("konitor.android.config")
    id("konitor.publish")
}

android {
    namespace = "com.smellouk.konitor.ui"
    // compileSdk, minSdk, compileOptions provided by konitor.android.config

    testOptions {
        unitTests {
            // Prevents RuntimeException("Method not mocked") when JVM unit tests call
            // Android framework methods (e.g., SystemClock.elapsedRealtimeNanos()).
            isReturnDefaultValues = true
            // Enable Robolectric for @RunWith(AndroidJUnit4::class) tests.
            isIncludeAndroidResources = true
        }
    }
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    androidTarget {
        publishLibraryVariants("release")
    }
    iosArm64()
    iosSimulatorArm64()
    tvosArm64()
    tvosSimulatorArm64()

    // Compose foundation, material3 and ui have no tvOS builds, so the Compose overlay lives in
    // composeMain, shared by Android and iOS. The tvOS overlay in tvosMain is plain UIKit.
    applyDefaultHierarchyTemplate {
        common {
            group("compose") {
                withAndroidTarget()
                group("ios") { withIos() }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":libs:engine"))
            implementation(project(":libs:modules:cpu"))
            implementation(project(":libs:modules:fps"))
            implementation(project(":libs:modules:memory"))
            implementation(project(":libs:modules:network"))
            implementation(project(":libs:modules:issues"))
            implementation(project(":libs:modules:jank"))
            implementation(project(":libs:modules:gc"))
            implementation(project(":libs:modules:thermal"))
            implementation(project(":libs:modules:gpu"))
            implementation(libs.kotlinx.coroutines.core)
            // Needed on every target by the Compose compiler plugin.
            implementation(compose.runtime)
        }
        // Compiled once for iOS and once for tvOS instead of living in appleMain: Konitor and the
        // module functions are declared per platform, so a shared Apple source set cannot see them.
        listOf("iosMain", "tvosMain").forEach { getByName(it).kotlin.srcDir("src/appleShared/kotlin") }
        getByName("composeMain").dependencies {
            implementation(compose.foundation)
            implementation(compose.animation)
            implementation(compose.material3)
            implementation(compose.ui)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.appcompat)
        }
        commonTest.dependencies {
            implementation(kotlin("test-common"))
            implementation(kotlin("test-annotations-common"))
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidUnitTest").dependencies {
            implementation(kotlin("test-junit"))
            implementation(libs.androidx.test.core)
            implementation(libs.androidx.test.ext.junit)
            implementation(libs.robolectric)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
