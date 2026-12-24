import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.androidKmpLibrary) apply false
}

val hasAndroid = System.getenv("ANDROID_HOME") != null
if (hasAndroid) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

kotlin {
    jvm()

    if (hasAndroid) {
        extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = "io.github.guluevruslan.bybb.ui"
            compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            minSdk = 29
            androidResources {
                enable = true
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(compose.desktop.currentOs)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

compose.resources {
    packageOfResClass = "io.github.guluevruslan.bybb.ui.generated.resources"
}
