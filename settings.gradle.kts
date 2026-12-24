pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "bybb"

include(":core")
include(":data")
include(":ui")

if (System.getenv("ANDROID_HOME") != null) {
    include(":app")
}
