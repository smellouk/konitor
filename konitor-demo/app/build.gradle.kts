import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

fun intProperty(name: String): Int = providers.gradleProperty(name).get().toInt()

android {
    namespace = "com.smellouk.konitordemo"
    compileSdk = intProperty("android.compileSdk")

    defaultConfig {
        applicationId = "com.smellouk.konitordemo"
        minSdk = intProperty("android.minSdk")
        targetSdk = intProperty("android.targetSdk")
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val konitorVersion = providers.gradleProperty("konitorVersion").get()

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    implementation("io.github.smellouk.konitor:engine:$konitorVersion")
    listOf("cpu", "fps", "memory", "network", "issues", "jank", "gc", "thermal").forEach { name ->
        implementation("io.github.smellouk.konitor:$name-module:$konitorVersion")
    }

    // The overlay attaches itself through a ContentProvider in debuggable builds. Konitor has no
    // publishing setup for this artifact, so it is available from local source only.
    if (gradle.extra["useLocalKonitor"] as Boolean) {
        debugImplementation("io.github.smellouk.konitor:ui:$konitorVersion")
    }
}
