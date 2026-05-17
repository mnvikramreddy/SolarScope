pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SolarScope"

// App
include(":app")

// Core modules
include(":core")   // domain models + use cases + UI components + utilities
include(":data")   // Retrofit, Room, DataStore, Paging, repository implementations

// Feature modules
include(":feature:home")
include(":feature:detail")
include(":feature:favorites")
include(":feature:settings")
