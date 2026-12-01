import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.jarvis.assistant"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jarvis.assistant"
        minSdk = 26
        targetSdk = 35
        ndk {
            abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        versionCode = 1
        versionName = "0.1.0"
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    // Release signing comes from environment variables (set by the release workflow from repository
    // secrets). Without them, release builds are unsigned and only debug builds can be installed.
    val keystore = System.getenv("JARVIS_KEYSTORE")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("JARVIS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("JARVIS_KEY_ALIAS")
                keyPassword = System.getenv("JARVIS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    // Lists the app's languages so Android 13+ offers Jarvis under Settings > Apps > Language.
    androidResources {
        generateLocaleConfig = true
    }

    buildFeatures {
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
            it.systemProperty("robolectric.dependency.repo.id", "mavenCentral")
            it.maxHeapSize = "3g"
            val native = rootProject.file("test-native")
            val lib = native.resolve("sherpa-onnx-v2.0.1-linux-x64-jni/sherpa-onnx/native/linux-x64").absolutePath
            if (project.hasProperty("realPersian")) {
                // ./gradlew testDebugUnitTest -PrealPersian : real Persian Zipformer inference.
                it.systemProperty("jarvis.nativeDir", native.absolutePath)
                it.systemProperty("jarvis.nativeLibDir", lib)
                it.environment("LD_LIBRARY_PATH", lib)
                it.systemProperty("java.library.path", lib)
                it.filter.includeTestsMatching("com.jarvis.assistant.PersianRealEngineTest")
            } else if (project.hasProperty("real")) {
                // ./gradlew testDebugUnitTest -Preal : real English voice-engine tests.
                it.systemProperty("jarvis.nativeDir", native.absolutePath)
                it.systemProperty("jarvis.nativeLibDir", lib)
                it.environment("LD_LIBRARY_PATH", lib)
                it.systemProperty("java.library.path", lib)
                it.filter.includeTestsMatching("com.jarvis.assistant.RealEngineTest")
            } else {
                // The normal suite simulates phones where the native engine can't load at all.
                it.exclude("**/*RealEngineTest*")
            }
        }
    }
    packaging {
        jniLibs {
            pickFirsts += "**/libonnxruntime.so" // sherpa-onnx and the ONNX Runtime Java API share the same 1.28.2 native runtime.
            excludes += setOf("**/x86/**", "lib/x86/**") // Keep the universal APK limited to the three supported ABIs.
            useLegacyPackaging = true // compress native libraries: much smaller APK to sideload
        }
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*",
                "META-INF/INDEX.LIST", "META-INF/*.kotlin_module", "META-INF/versions/**",
            )
        }
    }
}

val sherpaLock = rootProject.file("scripts/sherpa-onnx.lock").readLines()
    .filter { it.isNotBlank() && !it.trim().startsWith("#") }
    .associate { line ->
        val parts = line.split("=", limit = 2)
        parts[0].trim() to parts[1].trim()
    }
val sherpaVersion = sherpaLock.getValue("SHERPA_ONNX_VERSION")
val sherpaAar = file("libs/sherpa-onnx-$sherpaVersion.aar")
val sherpaSha256 = sherpaLock.getValue("SHERPA_ONNX_SHA256")

val fetchSherpaOnnx by tasks.registering {
    description = "Downloads or verifies the pinned sherpa-onnx Android library."
    outputs.file(sherpaAar)
    // Cache restore is not proof of integrity. Always hash an existing AAR before Gradle uses it.
    outputs.upToDateWhen { false }
    doLast {
        sherpaAar.parentFile.mkdirs()
        fun sha256(file: File): String =
            MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                .joinToString("") { "%02x".format(it) }

        if (sherpaAar.isFile) {
            val existingDigest = sha256(sherpaAar)
            if (existingDigest == sherpaSha256) {
                logger.lifecycle("Verified cached sherpa-onnx $sherpaVersion AAR (SHA-256 $existingDigest)")
                return@doLast
            }
            logger.warn("Cached sherpa-onnx AAR failed SHA-256 verification; downloading a clean copy.")
            if (!sherpaAar.delete()) throw GradleException("Could not remove invalid sherpa-onnx AAR")
        }

        val url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaVersion/sherpa-onnx-$sherpaVersion.aar"
        logger.lifecycle("Downloading $url")
        val part = File(sherpaAar.path + ".part")
        part.delete()
        URI(url).toURL().openStream().use { input -> part.outputStream().use { input.copyTo(it) } }
        val digest = sha256(part)
        if (digest != sherpaSha256) {
            part.delete()
            throw GradleException("sherpa-onnx download is corrupt (sha256 $digest)")
        }
        if (!part.renameTo(sherpaAar)) {
            part.delete()
            throw GradleException("Could not install verified sherpa-onnx AAR")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Claude (official Anthropic Java SDK)
    implementation("com.anthropic:anthropic-java:2.34.0")
    // Kokoro voice, "Hey Jarvis" and offline speech recognition: the official sherpa-onnx Android build,
    // downloaded on the first build (too big to keep in git).
    implementation(files(sherpaAar).builtBy(fetchSherpaOnnx))
    // Tiny-Ava Persian TTS uses the published 1.28.0 Java API; packaging prefers sherpa 2.0.1's ONNX Runtime 1.28.2 native library.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")
    implementation("org.apache.commons:commons-compress:1.27.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
