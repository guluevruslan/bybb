import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

val versionCodeFromEnv = providers.environmentVariable("VERSION_CODE")
    .orElse("1")
    .map { it.toInt() }
val keystoreFile = providers.environmentVariable("KEYSTORE_FILE")
val keystorePassword = providers.environmentVariable("KEYSTORE_PASSWORD")
val keystoreKeyAlias = providers.environmentVariable("KEY_ALIAS")
val keystoreKeyPassword = providers.environmentVariable("KEY_PASSWORD")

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
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    signingConfigs {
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
        release {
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
