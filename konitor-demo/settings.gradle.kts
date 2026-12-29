import java.io.StringReader
import java.util.Properties

pluginManagement {
    repositories {
        google()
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

rootProject.name = "konitor-demo"
include(":app")

// A Gradle property (-P or gradle.properties) wins over local.properties.
val localProperties = Properties().apply {
    val text = providers.fileContents(layout.rootDirectory.file("local.properties")).asText.orNull
    if (text != null) load(StringReader(text))
}

fun setting(name: String, default: String): String =
    providers.gradleProperty(name).orNull ?: localProperties.getProperty(name) ?: default

val useLocalKonitor = setting("useLocalKonitor", "true").toBoolean()
gradle.extra["useLocalKonitor"] = useLocalKonitor

if (useLocalKonitor) {
    val konitorDir = file(setting("konitorPath", ".."))
    require(konitorDir.resolve("libs/engine/build.gradle.kts").isFile) {
        "No Konitor checkout found at $konitorDir. Set konitorPath in local.properties " +
            "to the path of a clone of https://github.com/smellouk/konitor."
    }

    // Automatic substitution matches Gradle project names ("cpu"), not Maven artifact ids
    // ("cpu-module"), so every artifact is mapped explicitly.
    includeBuild(konitorDir) {
        dependencySubstitution {
            substitute(module("com.smellouk.konitor:api")).using(project(":libs:api"))
            substitute(module("com.smellouk.konitor:engine")).using(project(":libs:engine"))
            substitute(module("com.smellouk.konitor:cpu-module")).using(project(":libs:modules:cpu"))
            substitute(module("com.smellouk.konitor:fps-module")).using(project(":libs:modules:fps"))
            substitute(module("com.smellouk.konitor:memory-module")).using(project(":libs:modules:memory"))
            substitute(module("com.smellouk.konitor:network-module")).using(project(":libs:modules:network"))
            substitute(module("com.smellouk.konitor:issues-module")).using(project(":libs:modules:issues"))
            substitute(module("com.smellouk.konitor:jank-module")).using(project(":libs:modules:jank"))
            substitute(module("com.smellouk.konitor:gc-module")).using(project(":libs:modules:gc"))
            substitute(module("com.smellouk.konitor:thermal-module")).using(project(":libs:modules:thermal"))
            substitute(module("com.smellouk.konitor:kmm")).using(project(":libs:ui:kmm"))
        }
    }
}
