import com.adarshr.gradle.testlogger.TestLoggerExtension
import com.adarshr.gradle.testlogger.theme.ThemeType
import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.DetektCreateBaselineTask
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootExtension
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension
import java.lang.System.getenv as Env

plugins {
    alias(libs.plugins.detekt)
    id("konitor.execution-time")
    alias(libs.plugins.test.logger) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.mokkery) apply false
}

extra.apply {
    val propertiesFile = rootDir.resolve("credentials.properties")
    when {
        propertiesFile.exists() -> {
            val properties = java.util.Properties()
            properties.load(propertiesFile.inputStream())

            set("KONITOR_GH_USER", properties["konitorGhUser"])
            set("KONITOR_GH_PAT", properties["konitorGhToken"])
        }
        Env().containsKey("KONITOR_GH_USER") && Env().containsKey("KONITOR_GH_PAT") -> {
            set("KONITOR_GH_USER", Env("KONITOR_GH_USER"))
            set("KONITOR_GH_PAT", Env("KONITOR_GH_PAT"))
        }
        else -> {
            set("KONITOR_GH_USER", "")
            set("KONITOR_GH_PAT", "")
        }
    }
}

allprojects {
    if (project.path != ":demos:web" && project.path != ":demos:compose") {
        apply(plugin = "com.adarshr.test-logger")
        testLoggerConfig {
            theme = ThemeType.MOCHA
        }
    }
}

// The Kotlin plugin chooses the npm tools that bundle and test the JS targets. These replace the
// versions with known security problems. Remove an entry once the plugin's own version is newer,
// and run `./gradlew kotlinUpgradeYarnLock` after a change.
plugins.withType<NodeJsRootPlugin> {
    the<NodeJsRootExtension>().versions.apply {
        webpack.version = "5.114.5"
        webpackDevServer.version = "5.2.6"
    }
}
plugins.withType<YarnPlugin> {
    the<YarnRootExtension>().apply {
        resolution("**/mocha/diff", "8.0.3")
        resolution("**/mocha/glob", "15.0.20")
        resolution("**/mocha/minimatch", "11.0.31")
        resolution("**/mocha/serialize-javascript", "7.1.7")
        resolution("**/karma-webpack/minimatch", "11.0.31")
        resolution("**/sockjs/uuid", "11.1.1")
        resolution("websocket-driver", "0.8.3")
    }
}

tasks.named<Detekt>("detekt") {
    description = "Runs a custom detekt build on all project modules"
    setSource(files("$projectDir"))
    config.setFrom(files("$rootDir/quality/code/detekt.yml"))
    baseline.set(file("$rootDir/quality/code/detekt-baseline.xml"))
    reports {
        html {
            required.set(true)
            outputLocation.set(file("build/reports/detekt.html"))
        }
    }
    include("**/*.kt")
    exclude("**/*.kts")
    exclude("**/resources/")
    exclude("**/build/")
    exclude("**/console/")
    exclude("**/android/")
    exclude("**/demos/")

    dependencies {
        detektPlugins(libs.detekt.formatting)
    }
}

tasks.named<DetektCreateBaselineTask>("detektBaseline") {
    description = "Creates a detekt baseline for all project modules"
    setSource(files("$projectDir"))
    config.setFrom(files("$rootDir/quality/code/detekt.yml"))
    baseline.set(file("$rootDir/quality/code/detekt-baseline.xml"))
    include("**/*.kt")
    exclude("**/*.kts")
    exclude("**/resources/")
    exclude("**/build/")
    exclude("**/console/")
    exclude("**/android/")
    exclude("**/demos/")

    dependencies {
        detektPlugins(libs.detekt.formatting)
    }
}

tasks.withType<Delete>().configureEach {
    if (name == "clean") delete(rootProject.layout.buildDirectory)
}

fun Project.testLoggerConfig(configure: Action<TestLoggerExtension>) =
    (this as ExtensionAware).extensions.configure("testlogger", configure)
