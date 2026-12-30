pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack serves the Liquid Glass library (not Maven Central)
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "LiquidGlassGallery"
include(":app")
