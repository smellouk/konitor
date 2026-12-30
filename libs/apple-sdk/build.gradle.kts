import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    alias(libs.plugins.kotlin.compose)
}

// The framework carries the version of the release. Its build number must be a plain number that
// grows with every release: 1.2.3 becomes 10203.
val versionName = providers.gradleProperty("VERSION_NAME").get()
val versionCode = versionName.substringBefore('-').split('.').map(String::toInt)
    .let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

kotlin {
    val xcf = XCFramework("Konitor")
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { target ->
        target.binaries.framework {
            baseName = "Konitor"
            isStatic = true
            binaryOption("bundleShortVersionString", versionName)
            binaryOption("bundleVersion", versionCode.toString())
            xcf.add(this)
            export(project(":libs:engine"))
            export(project(":libs:modules:cpu"))
            export(project(":libs:modules:fps"))
            export(project(":libs:modules:memory"))
            export(project(":libs:modules:network"))
            export(project(":libs:modules:issues"))
            export(project(":libs:ui:kmm"))
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":libs:engine"))
                api(project(":libs:modules:cpu"))
                api(project(":libs:modules:fps"))
                api(project(":libs:modules:memory"))
                api(project(":libs:modules:network"))
                api(project(":libs:modules:issues"))
                api(project(":libs:ui:kmm"))
                implementation(libs.kotlinx.coroutines.core)
            }
        }
    }
}
