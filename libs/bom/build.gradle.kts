plugins {
    `java-platform`
    id("konitor.publish")
}

// Read version from gradle.properties so BOM constraints carry an explicit version
// at configuration time (before KonitorPublishPlugin's afterEvaluate runs).
val bomVersion: String = project.rootProject.findProperty("VERSION_NAME")?.toString()
    ?: error("VERSION_NAME not found in gradle.properties")

dependencies {
    constraints {
        api("io.github.smellouk.konitor:api:$bomVersion")
        api("io.github.smellouk.konitor:engine:$bomVersion")
        api("io.github.smellouk.konitor:cpu-module:$bomVersion")
        api("io.github.smellouk.konitor:fps-module:$bomVersion")
        api("io.github.smellouk.konitor:memory-module:$bomVersion")
        api("io.github.smellouk.konitor:network-module:$bomVersion")
        api("io.github.smellouk.konitor:issues-module:$bomVersion")
        api("io.github.smellouk.konitor:jank-module:$bomVersion")
        api("io.github.smellouk.konitor:gc-module:$bomVersion")
        api("io.github.smellouk.konitor:thermal-module:$bomVersion")
        api("io.github.smellouk.konitor:gpu-module:$bomVersion")
        api("io.github.smellouk.konitor:ui:$bomVersion")
        api("io.github.smellouk.konitor:rn:$bomVersion")
        api("io.github.smellouk.konitor:sentry-integration:$bomVersion")
        api("io.github.smellouk.konitor:firebase-integration:$bomVersion")
        api("io.github.smellouk.konitor:opentelemetry-integration:$bomVersion")
    }
}
