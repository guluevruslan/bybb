import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.GradleException
import org.gradle.api.tasks.testing.Test
import java.time.Duration

plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.androidKmpLibrary) apply false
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
        listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
            // The Xcode project in iosApp embeds this framework.
            target.binaries.framework {
                baseName = "BybbUi"
                isStatic = true
                binaryOption("bundleId", "io.github.guluevruslan.bybb.ui")
            }
        }
    }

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
        if (ios) {
            iosMain.dependencies {
                implementation(libs.navigationevent.compose)
            }
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(compose.desktop.currentOs)
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

compose.resources {
    packageOfResClass = "io.github.guluevruslan.bybb.ui.generated.resources"
}

// UI tests render Compose frames with Skia on the test JVM. They are only safe in GitHub
// Actions (or when explicitly allowed with -PuiTests=true): an unbounded render loop can
// exhaust the memory of a development machine. Use providers so the configuration cache
// does not touch the project at execution time.
val uiTestsAllowed: Boolean = providers.environmentVariable("CI")
    .map { it == "true" }
    .orElse(false)
    .zip(
        providers.gradleProperty("uiTests").map { it == "true" }.orElse(false),
    ) { inCi, allowedByFlag -> inCi || allowedByFlag }
    .get()
val uiTestMemoryReport = layout.buildDirectory.file("ui-test-memory.txt").get().asFile.absolutePath
val uiTestMemoryLimitMb = providers.gradleProperty("uiTestMemoryLimitMb").orElse("2048").get()

tasks.named<Test>("jvmTest") {
    val allowed = uiTestsAllowed
    // PrivacyTextTest reads the policy document to keep the app text in step with it.
    inputs.file(rootProject.file("docs/PRIVACY.md"))
    outputs.upToDateWhen { false }
    timeout.set(Duration.ofMinutes(10))
    maxHeapSize = "512m"
    systemProperty("bybb.memoryReport", uiTestMemoryReport)
    systemProperty("bybb.memoryLimitMb", uiTestMemoryLimitMb)
    doFirst {
        if (!allowed) {
            throw GradleException(
                "UI tests run only in GitHub Actions: Compose UI tests can use gigabytes of " +
                    "native Skia memory and hang a development machine. Set CI=true or pass " +
                    "-PuiTests=true to run them locally.",
            )
        }
    }
}
