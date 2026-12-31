import groovy.json.JsonSlurper
import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.library)
}

val shunti = rootProject.layout.projectDirectory.dir("submodules/Japanese-IME-for-HarmonyOS-next")

abstract class DownloadShuntiAssets : DefaultTask() {
    @get:InputFile
    abstract val manifest: RegularFileProperty

    @get:InputFiles
    abstract val notices: ConfigurableFileCollection

    @get:Input
    abstract val names: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun download() {
        val target = outputDirectory.dir("shunti").get().asFile
        target.mkdirs()
        notices.forEach { it.copyTo(target.resolve(it.name), overwrite = true) }
        val json = JsonSlurper().parse(manifest.get().asFile) as Map<*, *>
        val files = json["files"] as Map<*, *>
        names.get().forEach { name ->
            val entry = files[name] as Map<*, *>
            val file = target.resolve(name)
            if (file.isFile && checksum(file) == entry["sha256"]) return@forEach
            val url = "${json["url"]}${entry["src"]}"
            URI(url).toURL().openStream().use { input -> file.outputStream().use(input::copyTo) }
            val actual = checksum(file)
            if (actual != entry["sha256"]) {
                file.delete()
                throw GradleException("Unexpected checksum of $name: $actual")
            }
        }
    }

    private fun checksum(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

val downloadModel = tasks.register<DownloadShuntiAssets>("downloadModel") {
    manifest = shunti.file("tools/ai_assets.json")
    notices.from(
        shunti.file("LICENSE"),
        shunti.file("THIRD_PARTY_NOTICES.md"),
        shunti.file("DATA_SOURCES.md"),
    )
    names = listOf("kkc_lex.bin", "kkc_model.bin")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadModel, DownloadShuntiAssets::outputDirectory)
    }
}

val hostBuild = layout.buildDirectory.dir("host")
val cmake = providers.environmentVariable("CMAKE").orElse("cmake")

val configureHostLibrary = tasks.register<Exec>("configureHostLibrary") {
    commandLine(
        cmake.get(),
        "-S", file("src/main/cpp").absolutePath,
        "-B", hostBuild.get().asFile.absolutePath,
    )
}

val buildHostLibrary = tasks.register<Exec>("buildHostLibrary") {
    dependsOn(configureHostLibrary)
    commandLine(cmake.get(), "--build", hostBuild.get().asFile.absolutePath, "--target", "shuntiime", "--parallel")
}

dependencies {
    api(project(":modules:RealTime"))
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
