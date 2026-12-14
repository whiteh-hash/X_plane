import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.unboundplayhouse.xplane"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.unboundplayhouse.xplane"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

val downloadAircraftModel by tasks.registering {
    val modelFile = layout.projectDirectory.file("src/main/assets/aircraft/commercial-passenger-airliner.glb")
    outputs.file(modelFile)
    doLast {
        val target = modelFile.asFile
        if (!target.exists() || target.length() < 1_000_000L) {
            target.parentFile.mkdirs()
            try {
                URL("https://cdn.mint.gg/owned-artifacts/2f90c9ea2438df6de3852745948e02bdd1d4df1a662cb8b12c14a043eb5fc2cc").openStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                require(target.length() > 1_000_000L) { "Downloaded aircraft GLB is incomplete" }
                logger.lifecycle("Downloaded CC0 passenger aircraft model (${target.length()} bytes)")
            } catch (error: Exception) {
                target.delete()
                logger.warn("CC0 aircraft model unavailable; app will use its procedural fallback: ${error.message}")
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadAircraftModel)
}
