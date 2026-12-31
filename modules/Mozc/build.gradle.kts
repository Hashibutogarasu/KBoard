import com.google.protobuf.gradle.*
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.protobuf)
}

android {
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(libs.protobuf.javalite)
    protobuf(files("libs/mozc-protocol.zip"))
}

abstract class BuildHostMozc @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:Input
    abstract val patchelf: Property<String>

    @get:InputFile
    abstract val library: RegularFileProperty

    @get:InputFile
    abstract val compatibility: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun build() {
        val directory = outputDirectory.get().asFile
        val symbols = ByteArrayOutputStream()
        exec.exec {
            commandLine("readelf", "-W", "--dyn-syms", library.get().asFile.absolutePath)
            standardOutput = symbols
        }
        val versions = directory.resolve("compatibility.map").apply {
            val names = Regex("@(LIBC\\w*)").findAll(symbols.toString()).map { it.groupValues[1] }
            writeText(names.distinct().joinToString("") { "$it { };\n" })
        }
        val shim = directory.resolve("libbionic.so")
        exec.exec {
            commandLine(
                "cc", "-shared", "-fPIC", "-o", shim.absolutePath, compatibility.get().asFile.absolutePath,
                "-Wl,--version-script=${versions.absolutePath}", "-Wl,--no-as-needed", "-lm", "-lgcc_s",
            )
        }
        val renames = directory.resolve("renames").apply {
            val streamFunctions = listOf("fflush", "fputc", "fwrite", "vfprintf", "fprintf")
            writeText(
                "sysconf bionic_sysconf\nstrerror_r __xpg_strerror_r\n" +
                    streamFunctions.joinToString("") { "$it bionic_$it\n" },
            )
        }
        val arguments = Regex(" (\\w+)@LIBC").findAll(symbols.toString())
            .map { it.groupValues[1] }
            .distinct()
            .flatMap { listOf("--clear-symbol-version", it) }
            .toList()
        val patched = directory.resolve("libmozc.so")
        exec.exec {
            commandLine(
                listOf(patchelf.get()) + arguments +
                    listOf("--output", patched.absolutePath, library.get().asFile.absolutePath),
            )
        }
        listOf("libc.so", "libm.so", "libdl.so", "liblog.so").forEach { name ->
            exec.exec { commandLine(patchelf.get(), "--replace-needed", name, shim.name, patched.absolutePath) }
        }
        exec.exec { commandLine(patchelf.get(), "--set-rpath", "\$ORIGIN", patched.absolutePath) }
        exec.exec {
            commandLine(patchelf.get(), "--rename-dynamic-symbols", renames.absolutePath, patched.absolutePath)
        }
        useStandardRelativeRelocations(patched)
    }

    private fun useStandardRelativeRelocations(library: File) {
        val bytes = library.readBytes()
        val elf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val standardTags = mapOf(0x6fffe000L to 36L, 0x6fffe001L to 35L, 0x6fffe003L to 37L)
        val headers = elf.getLong(0x20).toInt()
        val headerSize = elf.getShort(0x36).toInt()
        repeat(elf.getShort(0x38).toInt()) { index ->
            val header = headers + index * headerSize
            if (elf.getInt(header) != 2) return@repeat
            val start = elf.getLong(header + 8).toInt()
            val end = start + elf.getLong(header + 32).toInt()
            for (entry in start until end step 16) {
                standardTags[elf.getLong(entry)]?.let { elf.putLong(entry, it) }
            }
        }
        library.writeBytes(bytes)
    }
}

tasks.register<BuildHostMozc>("buildHostLibrary") {
    patchelf = providers.environmentVariable("PATCHELF").orElse("patchelf")
    library = file("src/main/jniLibs/x86_64/libmozc.so")
    compatibility = file("src/test/cpp/bionic.c")
    outputDirectory = layout.buildDirectory.dir("host")
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }
    generateProtoTasks {
        all().configureEach {
            builtins {
                id("java") { option("lite") }
            }
        }
    }
}
