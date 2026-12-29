import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.kotlin.dsl.configure

/**
 * Convention plugin that wires Maven publishing for Konitor library modules.
 *
 * Applied as: id("konitor.publish") in publishing modules' plugins{} block.
 *
 * Coordinates are `io.github.smellouk.konitor:<artifact>:<VERSION_NAME>`. For multiplatform modules
 * the per-target suffix is kept (`cpu-module`, `cpu-module-jvm`, `cpu-module-android`, ...), so
 * targets never overwrite each other. The version comes from VERSION_NAME in the root
 * gradle.properties, which Release Please bumps.
 *
 * Repositories:
 *   - Maven Central, through the vanniktech plugin. It reads the
 *     ORG_GRADLE_PROJECT_mavenCentral* and ORG_GRADLE_PROJECT_signingInMemory* environment
 *     variables set by .github/workflows/publish-kotlin.yml.
 *   - GitHub Packages, only on CI and only when credentials are present.
 *   - LocalMaven (build/maven), for checking the published output without credentials.
 */
class KonitorPublishPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply("maven-publish")
        project.pluginManager.apply("com.vanniktech.maven.publish")

        val artifact = project.publishedArtifactId()
        project.group = GROUP
        project.version = project.rootProject.property("VERSION_NAME").toString()

        project.configure<MavenPublishBaseExtension> {
            // The version is not passed here: the vanniktech plugin reads VERSION_NAME by itself.
            coordinates(GROUP, artifact)
            publishToMavenCentral(automaticRelease = true)
            // Unsigned output is fine for LocalMaven. Maven Central rejects it, and the publish
            // workflow refuses to start without the signing secrets.
            if (project.providers.gradleProperty("signingInMemoryKey").isPresent) {
                signAllPublications()
            }
            pom {
                name.set("konitor:$artifact")
                description.set(
                    "Konitor is small KMM/KMP library that provides performance monitoring for your app."
                )
                url.set(REPOSITORY_URL)
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                issueManagement {
                    system.set("Github")
                    url.set("$REPOSITORY_URL/issues")
                }
                developers {
                    developer {
                        id.set("smellouk")
                        name.set("Sidali Mellouk")
                        email.set("s.mellouk@live.com")
                        url.set("https://github.com/smellouk/")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/smellouk/konitor.git")
                    developerConnection.set("scm:git:ssh://git@github.com/smellouk/konitor.git")
                    url.set(REPOSITORY_URL)
                }
            }
        }

        // The root build script fills these extras while it is configured, after this plugin runs.
        project.afterEvaluate { configureRepositories(project) }
    }

    private fun configureRepositories(project: Project) {
        val user = project.rootProject.extensions.extraProperties["KONITOR_GH_USER"]?.toString().orEmpty()
        val token = project.rootProject.extensions.extraProperties["KONITOR_GH_PAT"]?.toString().orEmpty()

        project.configure<PublishingExtension> {
            repositories {
                if (System.getenv().containsKey("CI") && user.isNotEmpty() && token.isNotEmpty()) {
                    maven {
                        name = "GithubPackages"
                        url = project.uri("https://maven.pkg.github.com/smellouk/konitor")
                        credentials {
                            username = user
                            password = token
                        }
                    }
                }

                maven {
                    name = "LocalMaven"
                    url = project.uri("file://${project.rootDir}/build/maven")
                }
            }
        }
    }

    private fun Project.publishedArtifactId(): String = when {
        path.startsWith(":libs:integrations:") -> "$name-integration"
        path.startsWith(":libs:modules:") -> "$name-module"
        path == ":libs:ui:kmm" -> "ui"
        else -> name
    }

    private companion object {
        const val GROUP = "io.github.smellouk.konitor"
        const val REPOSITORY_URL = "https://github.com/smellouk/konitor"
    }
}
