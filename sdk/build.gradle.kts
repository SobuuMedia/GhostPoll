import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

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
// Maven publishing — POM metadata applied to all KMP publications
// ---------------------------------------------------------------------------

afterEvaluate {
    publishing {
        publications.withType<MavenPublication>().configureEach {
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
}
