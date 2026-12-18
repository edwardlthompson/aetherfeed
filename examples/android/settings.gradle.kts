pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        google()
        maven { url = uri("https://plugins.gradle.org/m2/") }
    }
    plugins {
        id("app.cash.sqldelight") version "2.4.1"
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "aetherfeed-android"
include(":app")
include(":shared-domain")
project(":shared-domain").projectDir = file("../../shared/domain")
include(":shared-vault")
project(":shared-vault").projectDir = file("../../shared/vault")
include(":shared-ui")
project(":shared-ui").projectDir = file("../../shared/ui")
