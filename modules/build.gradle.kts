import com.android.build.api.dsl.LibraryExtension

subprojects {
    pluginManager.apply("com.android.library")
    extensions.configure<LibraryExtension> {
        namespace = "com.karasu256.kboard.${project.name.lowercase()}"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        defaultConfig {
            minSdk = 24
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
        }
    }
}
