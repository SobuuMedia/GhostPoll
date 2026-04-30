import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlin.serialization)
    `maven-publish`
    signing
}

// ---------------------------------------------------------------------------
// Coordinates — bump version here before each release
// ---------------------------------------------------------------------------

group = "com.ghostpoll"
version = "0.1.0"

// ---------------------------------------------------------------------------
// Kotlin Multiplatform targets
// ---------------------------------------------------------------------------

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        // Publish only the release variant to Maven
        publishLibraryVariants("release")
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

android {
    namespace = "com.ghostpoll.sdk"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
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

        repositories {
            // Maven Central via Sonatype Central Portal
            maven {
                name = "sonatype"
                val isSnapshot = version.toString().endsWith("SNAPSHOT")
                url = uri(
                    if (isSnapshot)
                        "https://s01.oss.sonatype.org/content/repositories/snapshots/"
                    else
                        "https://s01.oss.sonatype.org/service/local/staging/deploy/maven2/"
                )
                credentials {
                    username =
                        System.getenv("OSSRH_USERNAME") ?: findProperty("ossrhUsername") as? String
                    password = System.getenv("OSSRH_TOKEN") ?: findProperty("ossrhToken") as? String
                }
            }

            // GitHub Packages — useful during development / CI checks
            maven {
                name = "githubPackages"
                url = uri("https://maven.pkg.github.com/sobuu/ghostpoll")
                credentials {
                    username =
                        System.getenv("GITHUB_ACTOR") ?: findProperty("githubActor") as? String
                    password =
                        System.getenv("GITHUB_TOKEN") ?: findProperty("githubToken") as? String
                }
            }
        }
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
