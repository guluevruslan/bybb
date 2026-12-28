import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

val versionCodeFromEnv = providers.environmentVariable("VERSION_CODE")
    .orElse("1")
    .map { it.toInt() }
val versionNameFromEnv = providers.environmentVariable("VERSION_NAME")
    .orElse("1.0.0")
val keystoreFile = providers.environmentVariable("KEYSTORE_FILE")
val keystorePassword = providers.environmentVariable("KEYSTORE_PASSWORD")
val keystoreKeyAlias = providers.environmentVariable("KEY_ALIAS")
val keystoreKeyPassword = providers.environmentVariable("KEY_PASSWORD")
val testKeystoreFile = providers.environmentVariable("TEST_KEYSTORE_FILE")
    .map { it.trim() }
    .orNull
    ?.takeIf { it.isNotEmpty() }
val testKeystorePassword = providers.environmentVariable("TEST_KEYSTORE_PASSWORD")

android {
    namespace = "io.github.guluevruslan.bybb.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.guluevruslan.bybb"
        minSdk = 29
        targetSdk = 36
        versionCode = versionCodeFromEnv.get()
        versionName = versionNameFromEnv.get()
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    signingConfigs {
        if (testKeystoreFile != null) {
            create("test") {
                storeFile = file(testKeystoreFile)
                storePassword = testKeystorePassword.orNull
                keyAlias = "bybb-test"
                keyPassword = testKeystorePassword.orNull
                storeType = "PKCS12"
            }
        }
        if (keystoreFile.isPresent) {
            create("release") {
                storeFile = file(keystoreFile.get())
                storePassword = keystorePassword.orNull
                keyAlias = keystoreKeyAlias.orNull
                keyPassword = keystoreKeyPassword.orNull
            }
        }
    }

    buildTypes {
        debug {
            if (testKeystoreFile != null) {
                signingConfig = signingConfigs.getByName("test")
            }
            versionNameSuffix = "-test.${versionCodeFromEnv.get()}"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystoreFile.isPresent) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    lint {
        textReport = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(project(":data"))
    implementation(libs.compose.foundation)
    implementation(libs.androidx.activity.compose)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.junit)
}
