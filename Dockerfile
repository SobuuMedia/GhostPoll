# Single multi-stage build for the whole self-host stack.
# docker-compose builds two targets from this file:
#   target: server     -> Ktor fat-jar API
#   target: dashboard  -> Compose/Wasm admin SPA behind nginx
# Both reuse the `build-base` stage, so the JDK + Android SDK layer is built once.
#
# The Android SDK is required because the shared Compose modules (`:shared`,
# `:composeApp`) declare an Android target that Gradle configures on every
# invocation — even for the JVM server jar and the Wasm bundle.

# ---------------------------------------------------------------------------
# Shared build base: JDK + Android SDK + sources
# ---------------------------------------------------------------------------
# JDK 21 to match the project's Gradle daemon JVM criteria (daemon-jvm.properties
# requests version 21) so Gradle runs on the image's own JDK — no foojay download.
FROM eclipse-temurin:21-jdk AS build-base
ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_SDK_ROOT=/opt/android-sdk
# libatomic1 is required by the Node runtime the Kotlin/Wasm build downloads.
RUN apt-get update && apt-get install -y --no-install-recommends unzip curl libatomic1 \
    && rm -rf /var/lib/apt/lists/*
# compileSdk 37 is a preview/canary platform: the repo only ships it as
# "platforms;android-37.0" (on the canary channel), while AGP resolves it to a
# platforms/android-37 directory — so install 37.0 and symlink android-37 to it.
RUN mkdir -p ${ANDROID_HOME}/cmdline-tools \
    && curl -sSL https://dl.google.com/android/repository/commandlinetools-linux-15641748_latest.zip -o /tmp/cmdtools.zip \
    && unzip -q /tmp/cmdtools.zip -d ${ANDROID_HOME}/cmdline-tools \
    && mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/latest \
    && rm /tmp/cmdtools.zip \
    && yes | ${ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null \
    && yes | ${ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager --channel=3 \
        "platform-tools" "platforms;android-37.0" "build-tools;36.0.0" > /dev/null \
    && ln -s ${ANDROID_HOME}/platforms/android-37.0 ${ANDROID_HOME}/platforms/android-37
WORKDIR /build
COPY . .
# Drop the local JetBrains-Runtime daemon-JVM pin (a hot-reload dev convenience);
# it would otherwise force a flaky ~200 MB JBR download from foojay on every build.
RUN rm -f gradle/gradle-daemon-jvm.properties \
    && chmod +x gradlew

# ---------------------------------------------------------------------------
# Server: Ktor fat jar
# ---------------------------------------------------------------------------
FROM build-base AS server-build
RUN ./gradlew :server:buildFatJar --no-daemon --stacktrace

# Alpine JRE with multi-arch (incl. arm64) support; busybox provides wget for
# the healthcheck and adduser/addgroup for the non-root user.
FROM amazoncorretto:17-alpine AS server
RUN addgroup -S ghostpoll && adduser -S ghostpoll -G ghostpoll -u 1001
WORKDIR /app
COPY --from=server-build /build/server/build/libs/server-all.jar server.jar
USER ghostpoll
EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD wget -qO- http://localhost:8081/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/server.jar"]

# ---------------------------------------------------------------------------
# Dashboard: Compose/Wasm SPA served by nginx (also proxies /api -> server)
# ---------------------------------------------------------------------------
# wasmJsBrowserDistribution assembles the full servable directory (webpack
# bundle + index.html + resources) under build/dist/wasmJs/productionExecutable.
FROM build-base AS dashboard-build
RUN ./gradlew :composeApp:wasmJsBrowserDistribution --no-daemon --stacktrace

FROM nginx:alpine AS dashboard
COPY --from=dashboard-build /build/composeApp/build/dist/wasmJs/productionExecutable /usr/share/nginx/html
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
