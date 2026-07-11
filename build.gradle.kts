import java.net.Socket

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKmpLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    // Aggregates the SDK's signed publications and uploads them to the
    // Sonatype Central Portal (the OSSRH replacement) via `nmcp`.
    alias(libs.plugins.nmcpAggregation)
    // Registers the per-module nmcp plugin version on the classpath so the
    // `:ghostpoll-sdk` module can apply it without restating the version.
    alias(libs.plugins.nmcp) apply false
}

// Publish the SDK to Maven Central through the Central Portal:
//   ./gradlew publishAggregationToCentralPortal
// Credentials come from a Central Portal user token.
nmcpAggregation {
    centralPortal {
        username = System.getenv("CENTRAL_USERNAME") ?: findProperty("centralUsername") as? String
        password = System.getenv("CENTRAL_PASSWORD") ?: findProperty("centralPassword") as? String
    }
}

dependencies {
    nmcpAggregation(project(":ghostpoll-sdk"))
}

fun waitForPort(port: Int, timeoutMs: Long = 120000) {
    val start = System.currentTimeMillis()
    while (System.currentTimeMillis() - start < timeoutMs) {
        try {
            Socket("localhost", port).use { return }
        } catch (_: Exception) {
            Thread.sleep(200)
        }
    }
    throw RuntimeException("❌ Port $port did not open within ${timeoutMs}ms")
}

tasks.register("dev") {
    group = "application"
    description = "Start backend (9000) and frontend (8080) with proper orchestration"

    doLast {
        val isWindows = System.getProperty("os.name").lowercase().contains("win")
        val gradlew = if (isWindows) "${rootDir}/gradlew.bat" else "${rootDir}/gradlew"

        println("🧹 Cleaning up ports 8080 & 9000...")

        if (!isWindows) {
            for (port in listOf(8080, 9000)) {
                ProcessBuilder(
                    "sh",
                    "-c",
                    "kill \$(lsof -ti :$port) 2>/dev/null || true"
                ).start().waitFor()
            }
        }

        println("🚀 Starting backend on port 9000...")

        val server = ProcessBuilder(
            gradlew,
            "--no-daemon",
            ":server:run"
        )
            .directory(rootDir)
            .inheritIO()
            .apply {
                environment()["ADMIN_USERNAME"] = "admin"
                environment()["ADMIN_PASSWORD"] = "admin"
                environment()["PORT"] = "9000"
            }
            .start()

        // Wait until backend is actually ready
        waitForPort(9000)
        println("✅ Backend is up on 9000")

        println("🌐 Starting frontend on port 8080...")

        val dashboard = ProcessBuilder(
            gradlew,
            "--no-daemon",
            ":composeApp:wasmJsBrowserDevelopmentRun"
        )
            .directory(rootDir)
            .inheritIO()
            .start()

        Runtime.getRuntime().addShutdownHook(Thread {
            println("\n🛑 Shutting down dev environment...")

            listOf(server, dashboard).forEach {
                it.destroy()
            }

            listOf(server, dashboard).forEach {
                it.waitFor(3, TimeUnit.SECONDS)
            }

            listOf(server, dashboard).forEach {
                if (it.isAlive) it.destroyForcibly()
            }

            println("✅ Shutdown complete")
        })

        // Proper parallel waiting
        val threads = listOf(server, dashboard).map { process ->
            Thread {
                process.waitFor()
            }.apply { start() }
        }

        threads.forEach { it.join() }
    }
}