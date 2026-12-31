plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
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
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
