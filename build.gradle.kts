plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

tasks.register("dev") {
    group = "application"
    description = "Start the Ktor server (port 8081) and the web dashboard (port 8080) in parallel"

    doLast {
        val gradlew = if (System.getProperty("os.name").lowercase().contains("win"))
            "${rootDir}/gradlew.bat" else "${rootDir}/gradlew"

        val server = ProcessBuilder(gradlew, "--no-daemon", ":server:run")
            .directory(rootDir)
            .inheritIO()
            .start()

        val dashboard =
            ProcessBuilder(gradlew, "--no-daemon", ":composeApp:wasmJsBrowserDevelopmentRun")
                .directory(rootDir)
                .inheritIO()
                .start()

        Runtime.getRuntime().addShutdownHook(Thread {
            server.destroy()
            dashboard.destroy()
        })

        listOf(server, dashboard).forEach { it.waitFor() }
    }
}