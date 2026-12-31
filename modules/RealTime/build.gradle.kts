import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.library)
}

abstract class DownloadModel : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    abstract val assetPath: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun download() {
        val file = outputDirectory.file(assetPath).get().asFile
        file.parentFile.mkdirs()
        URI(url.get()).toURL().openStream().use { input -> file.outputStream().use(input::copyTo) }
        val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        val actual = digest.joinToString("") { "%02x".format(it) }
        if (actual != sha256.get()) {
            file.delete()
            throw GradleException("Unexpected model checksum: $actual")
        }
    }
}

val downloadModel = tasks.register<DownloadModel>("downloadModel") {
    url = "https://huggingface.co/Miwa-Keita/zenz-v3.2-xsmall-gguf/resolve/" +
        "4f5423f0fad41a73b1242eb96fe5c12ae4fdca83/ggml-model-Q5_K_M.gguf"
    sha256 = "00c64b3d318045a708d0cad5434faccab10f5481a49e6362864551fd0995fa58"
    assetPath = "realtime/ggml-model-Q5_K_M.gguf"
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadModel, DownloadModel::outputDirectory)
    }
}

val hostBuild = layout.buildDirectory.dir("host")
val cmake = providers.environmentVariable("CMAKE").orElse("cmake")

val configureHostLibrary = tasks.register<Exec>("configureHostLibrary") {
    commandLine(
        cmake.get(),
        "-S", file("src/main/cpp").absolutePath,
        "-B", hostBuild.get().asFile.absolutePath,
        "-DCMAKE_POSITION_INDEPENDENT_CODE=ON",
    )
}

val buildHostLibrary = tasks.register<Exec>("buildHostLibrary") {
    dependsOn(configureHostLibrary)
    commandLine(cmake.get(), "--build", hostBuild.get().asFile.absolutePath, "--target", "realtime", "--parallel")
}

tasks.withType<Test>().configureEach {
    dependsOn(buildHostLibrary, downloadModel)
    systemProperty("java.library.path", hostBuild.get().asFile.absolutePath)
    systemProperty(
        "realtime.model",
        downloadModel.get().outputDirectory.file("realtime/ggml-model-Q5_K_M.gguf").get().asFile.absolutePath,
    )
    testLogging.showStandardStreams = true
}

dependencies {
    testImplementation(libs.junit)
}

android {
    ndkVersion = "29.0.14206865"

    defaultConfig {
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }
}
