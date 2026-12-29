import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    val xcf = XCFramework("Konitor")
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { target ->
        target.binaries.framework {
            baseName = "Konitor"
            isStatic = true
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
