import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kover)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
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

room3 {
    schemaDirectory("$projectDir/schemas")
}

kotlin {
    jvm()

    if (ios) {
        iosArm64()
        iosSimulatorArm64()
    }

    if (hasAndroid) {
        extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = "io.github.guluevruslan.bybb.data"
            compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            minSdk = 29
        }
    }

    sourceSets {
        jvmMain {
            kotlin.srcDir("src/jcaMain/kotlin")
        }
        if (hasAndroid) {
            getByName("androidMain") {
                kotlin.srcDir("src/jcaMain/kotlin")
            }
        }
        commonMain.dependencies {
            api(project(":core"))
            api(libs.androidx.room3.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

tasks.named<org.gradle.api.tasks.testing.Test>("jvmTest") {
    val writeGolden = providers.gradleProperty("writeGolden").orElse("false")
    systemProperty("bybb.writeGolden", writeGolden.get())
    systemProperty("bybb.schemaDir", layout.projectDirectory.dir("schemas").asFile.absolutePath)
    systemProperty(
        "bybb.goldenDir",
        layout.projectDirectory.dir("src/jvmTest/resources/golden").asFile.absolutePath,
    )
    systemProperty(
        "bybb.contractDir",
        layout.projectDirectory.dir("src/jvmTest/resources/contract").asFile.absolutePath,
    )
    inputs.property("bybb.writeGolden", writeGolden.get())
    outputs.upToDateWhen { writeGolden.get() != "true" }
}

dependencies {
    add("kspJvm", libs.androidx.room3.compiler)
    if (hasAndroid) {
        add("kspAndroid", libs.androidx.room3.compiler)
    }
    if (ios) {
        add("kspIosArm64", libs.androidx.room3.compiler)
        add("kspIosSimulatorArm64", libs.androidx.room3.compiler)
    }
}
