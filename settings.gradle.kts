pluginManagement {
    repositories {
        google()  // Firebase için gerekli repository
        mavenCentral()
        gradlePluginPortal()
    }
}

// settings.gradle.kts
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") } // <<-- BU SATIRIN OLDUĞUNDAN EMİN OLUN
    }
}

rootProject.name = "TasarimCalismasiMobil"

// Modülleri burada ekleyin
include(":app")
