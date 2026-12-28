import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kover)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary) apply false
}

kover {
    reports {
        filters {
            excludes {
                classes("*_Impl", "*_Impl\$*")
                packages("androidx.room3.*")
            }
        }
    }
}

val hasAndroid = System.getenv("ANDROID_HOME") != null
if (hasAndroid) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

// Kotlin/Native cannot run on Linux ARM64. The iOS targets are declared only when
// the property is set, so the default build on the Pi and in the Android workflow
// has no iOS target, task or toolchain download.
val ios: Boolean = providers.gradleProperty("ios")
    .map { it.toBoolean() }
    .orElse(false)
    .get()

kotlin {
    jvm()

    if (ios) {
        iosArm64()
        iosSimulatorArm64()
    }

    if (hasAndroid) {
        extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = "io.github.guluevruslan.bybb.core"
            compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            minSdk = 29
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
