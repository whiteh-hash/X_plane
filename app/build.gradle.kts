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

val downloadAircraftModels by tasks.registering {
    val models = listOf(
        "high-wing-bush-plane.glb" to "https://cdn.mint.gg/owned-artifacts/bb1f5617d524125352d09a9f1883c434d0cd2de45f6b2ed1c8b3ee44b00ee15b",
        "vintage-propeller-airliner.glb" to "https://cdn.mint.gg/owned-artifacts/c73797aee6aa7ff82ee4f60dd23307197a4efd1f97f509e2fd9b7d53f19748ca",
        "commercial-passenger-airliner.glb" to "https://cdn.mint.gg/owned-artifacts/2f90c9ea2438df6de3852745948e02bdd1d4df1a662cb8b12c14a043eb5fc2cc",
        "regional-jet-airliner.glb" to "https://cdn.mint.gg/owned-artifacts/fcbe275fef6c1ee96aa19c4251de4fb5fe7a9689a9b40f5948b271a5ba278cc7",
        "airport-terminal.glb" to "https://cdn.mint.gg/owned-artifacts/3ff748b22f7e8c63afecdd97421bcf81c8d9490cd3100fcbd8b06037a730db85",
        "airport-control-tower.glb" to "https://cdn.mint.gg/owned-artifacts/c9c9b1b9a43743bdd6a8a2b709f1251912cc5521fe824a6c489f9c107366b5d4",
        "palm-tree.glb" to "https://cdn.mint.gg/owned-artifacts/0a2d550bda23727dbfe230ea8859ae7fe8587d850e653f1fe4bcbc9f9b60f25f",
        "airliner-cockpit.glb" to "https://cdn.mint.gg/owned-artifacts/fef243ff8c6a6ea9d4664f84b8f5cdf6f5890de0badfde3a72678ba5e5950dde"
    )
    val modelFiles = models.map { layout.projectDirectory.file("src/main/assets/aircraft/" + it.first) }
    outputs.files(modelFiles)
    doLast {
        models.forEach { (name, source) ->
            val target = layout.projectDirectory.file("src/main/assets/aircraft/" + name).asFile
            if (!target.exists() || target.length() < 1_000_000L) {
                target.parentFile.mkdirs()
                try {
                    URL(source).openStream().use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    require(target.length() > 1_000_000L) { "Downloaded aircraft GLB is incomplete: " + name }
                    logger.lifecycle("Downloaded CC0 aircraft model " + name + " (" + target.length() + " bytes)")
                } catch (error: Exception) {
                    target.delete()
                    logger.warn("CC0 aircraft model unavailable; procedural fallback will be used for " + name + ": " + error.message)
                }
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadAircraftModels)
}
