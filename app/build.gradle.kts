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
        versionCode = 3
        versionName = "0.3.0"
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
                    require(target.length() > 1_000_000L) { "Downloaded GLB is incomplete: " + name }
                    target.inputStream().use { input ->
                        val header = ByteArray(12)
                        require(input.read(header) == 12) { "GLB header is truncated: " + name }
                        val magic = (header[0].toInt() and 255) or ((header[1].toInt() and 255) shl 8) or ((header[2].toInt() and 255) shl 16) or ((header[3].toInt() and 255) shl 24)
                        val version = (header[4].toInt() and 255) or ((header[5].toInt() and 255) shl 8) or ((header[6].toInt() and 255) shl 16) or ((header[7].toInt() and 255) shl 24)
                        require(magic == 0x46546C67 && version == 2) { "Invalid GLB 2.0 asset: " + name }
                    }
                    logger.lifecycle("Verified GLB 2.0 asset " + name + " (" + target.length() + " bytes)")
                } catch (error: Exception) {
                    target.delete()
                    throw GradleException("Required flight asset failed verification: " + name, error)
                }
            }
        }
    }
    models.forEach { (name, _) ->
        val target = layout.projectDirectory.file("src/main/assets/aircraft/" + name).asFile
        require(target.exists() && target.length() > 1_000_000L) { "Required GLB asset missing or too small: " + name }
        target.inputStream().use { input ->
            val header = ByteArray(12)
            require(input.read(header) == 12) { "GLB header is truncated: " + name }
            val magic = (header[0].toInt() and 255) or ((header[1].toInt() and 255) shl 8) or ((header[2].toInt() and 255) shl 16) or ((header[3].toInt() and 255) shl 24)
            val version = (header[4].toInt() and 255) or ((header[5].toInt() and 255) shl 8) or ((header[6].toInt() and 255) shl 16) or ((header[7].toInt() and 255) shl 24)
            require(magic == 0x46546C67 && version == 2) { "Invalid GLB 2.0 asset: " + name }
        }
        logger.lifecycle("Verified required GLB: " + name)
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadAircraftModels)
}
