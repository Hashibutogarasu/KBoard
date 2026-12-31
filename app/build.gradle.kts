import groovy.json.JsonOutput

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.aboutlibraries)
}

abstract class CollectSubmoduleLicenses : DefaultTask() {
    @get:Internal
    abstract val rootDirectory: DirectoryProperty

    @get:InputFile
    abstract val gitmodules: RegularFileProperty

    @get:InputFiles
    abstract val licenses: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun collect() {
        val output = outputDirectory.get().asFile
        output.deleteRecursively()
        val libraries = output.resolve("libraries").apply { mkdirs() }
        val definitions = output.resolve("licenses").apply { mkdirs() }
        val root = rootDirectory.get().asFile
        licenses.forEach { license ->
            val path = license.parentFile.relativeTo(root).invariantSeparatorsPath
            val url = url(path)
            val name = url.substringAfterLast('/').removeSuffix(".git")
            val id = "submodule-$name"
            val content = license.readText()
            libraries.resolve("$name.json").writeText(
                JsonOutput.toJson(
                    mapOf("uniqueId" to id, "name" to name, "website" to url, "licenses" to listOf(id))
                )
            )
            definitions.resolve("$name.json").writeText(
                JsonOutput.toJson(
                    mapOf(
                        "hash" to id,
                        "name" to content.lineSequence().first(String::isNotBlank).trim(),
                        "url" to url,
                        "content" to content,
                    )
                )
            )
        }
    }

    private fun url(path: String): String {
        val lines = gitmodules.get().asFile.readLines().map(String::trim)
        val start = lines.indexOf("path = $path")
        return lines.drop(start + 1).first { it.startsWith("url = ") }.removePrefix("url = ")
    }
}

val collectSubmoduleLicenses = tasks.register<CollectSubmoduleLicenses>("collectSubmoduleLicenses") {
    val root = rootProject.layout.projectDirectory
    rootDirectory = root
    gitmodules = root.file(".gitmodules")
    licenses.from(
        providers.fileContents(root.file(".gitmodules")).asText.map { text ->
            text.lines().map(String::trim)
                .filter { it.startsWith("path = ") }
                .map { root.file("${it.removePrefix("path = ")}/LICENSE") }
        }
    )
    outputDirectory = layout.buildDirectory.dir("aboutLibrariesConfig")
}

aboutLibraries {
    collect {
        configPath = layout.buildDirectory.dir("aboutLibrariesConfig").get().asFile
    }
}

tasks.matching { it.name.startsWith("prepareLibraryDefinitions") }.configureEach {
    dependsOn(collectSubmoduleLicenses)
}

android {
    namespace = "com.karasu256.kboard"
    sourceSets.named("main") {
        kotlin.srcDir("src/commonMain/kotlin")
    }
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.karasu256.kboard"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    androidResources {
        noCompress += "bin"
    }
    buildFeatures {
        compose = true
    }
}

tasks.withType<Test>().configureEach {
    val root = rootProject.layout.projectDirectory
    dependsOn(
        ":modules:Mozc:buildHostLibrary",
        ":modules:RealTime:buildHostLibrary",
        ":modules:RealTime:downloadModel",
        ":modules:ShuntiIME:buildHostLibrary",
        ":modules:ShuntiIME:downloadModel",
    )
    systemProperty(
        "java.library.path",
        listOf("modules/Mozc/build/host", "modules/RealTime/build/host", "modules/ShuntiIME/build/host")
            .joinToString(File.pathSeparator) { root.dir(it).asFile.absolutePath },
    )
    systemProperty("mozc.dictionary", root.file("modules/Mozc/src/main/assets/mozc/mozc.data").asFile.absolutePath)
    systemProperty("mozc.table", root.file("modules/Mozc/src/main/assets/mozc/flick.tsv").asFile.absolutePath)
    systemProperty(
        "realtime.model",
        root.file("modules/RealTime/build/generated/assets/downloadModel/realtime/ggml-model-Q5_K_M.gguf")
            .asFile.absolutePath,
    )
    val shuntiAssets = "modules/ShuntiIME/build/generated/assets/downloadModel/shunti"
    systemProperty("shunti.lex", root.file("$shuntiAssets/kkc_lex.bin").asFile.absolutePath)
    systemProperty("shunti.model", root.file("$shuntiAssets/kkc_model.bin").asFile.absolutePath)
    testLogging.showStandardStreams = true
}

dependencies {
    implementation(project(":modules:Mozc"))
    implementation(project(":modules:Twemoji"))
    implementation(project(":modules:RealTime"))
    implementation(project(":modules:ShuntiIME"))
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.material)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.colorpicker.compose)
    implementation(libs.aboutlibraries.core)
    implementation(libs.markdown.renderer.m3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
