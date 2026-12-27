import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    alias(libs.plugins.androidKmpLibrary) apply false
}

val hasAndroid = System.getenv("ANDROID_HOME") != null
if (hasAndroid) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

kotlin {
    jvm()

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
}
