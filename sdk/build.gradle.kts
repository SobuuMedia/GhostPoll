import org.gradle.api.publish.maven.tasks.AbstractPublishToMaven
import org.gradle.api.tasks.bundling.Jar
import org.gradle.plugins.signing.Sign
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.HttpURLConnection
import java.net.URI
import java.util.Base64

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlin.serialization)
    `maven-publish`
    signing
    // Version registered on the classpath by the root build (nmcp aggregation).
    id("com.gradleup.nmcp")
}

// ---------------------------------------------------------------------------
// Coordinates — bump version here before each release
// ---------------------------------------------------------------------------

group = "io.github.sobuumedia"
version = "0.2.5"

// ---------------------------------------------------------------------------
// Kotlin Multiplatform targets
// ---------------------------------------------------------------------------

kotlin {
    android {
        namespace = "com.ghostpoll.sdk"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }

        androidResources { enable = true }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
        iosX64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "GhostPollSDK"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
        nodejs()
        compilations["main"].packageJson {
            name = "@ghostpoll/sdk"
            version = project.version.toString()
            description = "GhostPoll JS/WASM SDK"
            customField(
                "repository",
                mapOf("type" to "git", "url" to "https://github.com/sobuu/ghostpoll")
            )
            customField("license", "MIT")
            customField("main", "ghostpoll-sdk.js")
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.fragment.ktx)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.cio)
        }
        jsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.wasm)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "com.ghostpoll.sdk.resources"
    generateResClass = auto
}

// ---------------------------------------------------------------------------
// Javadoc JAR — Maven Central rejects any publication that lacks a javadoc
// artifact ("Javadocs must be provided but not found in entries"). KMP has no
// real Javadoc, so we attach an empty javadoc jar to every publication, which
// is the accepted convention for Kotlin libraries.
// ---------------------------------------------------------------------------

val javadocJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
}

// ---------------------------------------------------------------------------
// Publish target — a Maven repository named "Sonatype" so that
//   ./gradlew :ghostpoll-sdk:publishAllPublicationsToSonatypeRepository
// uploads the SDK straight to Sonatype without going through the root nmcp
// aggregation. Classic OSSRH is sunset, so this points at the Central Portal's
// OSSRH Staging API compatibility endpoint. Credentials come from
// ossrhUsername / ossrhToken in ~/.gradle/gradle.properties (or env vars).
// ---------------------------------------------------------------------------

publishing {
    repositories {
        maven {
            name = "Sonatype"
            url = if (version.toString().endsWith("SNAPSHOT")) {
                uri("https://central.sonatype.com/repository/maven-snapshots/")
            } else {
                uri("https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/")
            }
            credentials {
                username =
                    (findProperty("ossrhUsername") as? String) ?: System.getenv("OSSRH_USERNAME")
                password = (findProperty("ossrhToken") as? String) ?: System.getenv("OSSRH_TOKEN")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// One-shot release task:
//   ./gradlew :ghostpoll-sdk:publishToCentralPortal
// Runs both release steps — (1) uploads the signed publications to the Sonatype
// staging area, then (2) triggers the OSSRH Staging API to forward the
// deployment to the Central Portal, where it shows up under Deployments for
// review/publish. Replaces the manual `publish… + curl` two-step.
// ---------------------------------------------------------------------------

// Captured at configuration time so the task stays configuration-cache safe.
val centralNamespace = group.toString()
val centralUser = (findProperty("ossrhUsername") as? String) ?: System.getenv("OSSRH_USERNAME")
val centralPassword = (findProperty("ossrhToken") as? String) ?: System.getenv("OSSRH_PASSWORD")
?: System.getenv("OSSRH_TOKEN")

tasks.register("publishToCentralPortal") {
    group = "publishing"
    description =
        "Publishes the SDK to Sonatype staging and forwards the deployment to the Central Portal."
    dependsOn("publishAllPublicationsToSonatypeRepository")

    doLast {
        require(!centralUser.isNullOrBlank() && !centralPassword.isNullOrBlank()) {
            "Missing Sonatype credentials. Set ossrhUsername/ossrhToken in " +
                    "~/.gradle/gradle.properties, or OSSRH_USERNAME/OSSRH_PASSWORD env vars."
        }
        val token = Base64.getEncoder()
            .encodeToString("$centralUser:$centralPassword".toByteArray())
        val endpoint = URI(
            "https://ossrh-staging-api.central.sonatype.com" +
                    "/manual/upload/defaultRepository/$centralNamespace?publishing_type=user_managed"
        ).toURL()

        logger.lifecycle("→ Forwarding staged deployment for '$centralNamespace' to the Central Portal…")
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer $token")
            doOutput = true
            outputStream.close()
        }
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()

        if (code in 200..299) {
            logger.lifecycle("✅ Deployment forwarded (HTTP $code). ${body.ifBlank { "" }}")
        } else {
            // The OSSRH compat endpoint has been seen to forward the deployment
            // even on a non-2xx status, so surface the response instead of
            // failing the build outright.
            logger.warn("⚠ Trigger returned HTTP $code: ${body.ifBlank { "(no body)" }}")
        }
        logger.lifecycle("Review and publish at https://central.sonatype.com → Deployments.")
    }
}

// ---------------------------------------------------------------------------
// Maven publishing — POM metadata applied to all KMP publications
// ---------------------------------------------------------------------------

afterEvaluate {
    publishing {
        publications.withType<MavenPublication>().configureEach {
            artifact(javadocJar)
            pom {
                name.set("GhostPoll SDK")
                description.set("Multiplatform SDK for embedding GhostPoll surveys into Android, iOS (KMP), JVM, and web apps.")
                url.set("https://github.com/sobuu/ghostpoll")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("sobuu")
                        name.set("GhostPoll")
                        email.set("dev@ghostpoll.com")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/sobuu/ghostpoll.git")
                    developerConnection.set("scm:git:ssh://github.com/sobuu/ghostpoll.git")
                    url.set("https://github.com/sobuu/ghostpoll")
                }
            }
        }

        // Upload to Maven Central goes through the Central Portal, wired via the
        // `nmcp` aggregation plugin in the root build. No staging repository is
        // declared here; `publishToMavenLocal` still works for local checks.
    }

    // Sign every publication. Keys are injected via env vars in CI; locally
    // you can put them in ~/.gradle/gradle.properties.
    signing {
        val signingKey = System.getenv("GPG_SIGNING_KEY") ?: findProperty("signingKey") as? String
        val signingPassword =
            System.getenv("GPG_SIGNING_PASSWORD") ?: findProperty("signingPassword") as? String
        if (signingKey != null && signingPassword != null) {
            useInMemoryPgpKeys(signingKey, signingPassword)
            sign(publishing.publications)
        }
    }

    // KMP registers per-target sign/publish tasks whose cross-dependencies
    // Gradle can't infer, so every publish task must explicitly run after every
    // signing task. Without this, `publishToMavenLocal` and the Sonatype upload
    // fail with "uses this output of task ...:sign... without declaring a
    // dependency".
    tasks.withType<AbstractPublishToMaven>().configureEach {
        mustRunAfter(tasks.withType<Sign>())
    }
}
