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
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Weldrite"

// :app            Android application (UI, Room cache, live refresh, downloads, FCM)
// :content        Pure Kotlin catalogue model + weldrite.in HTML parser, shared by the app and the sync tool
// :tools:content-sync  JVM tool that rebuilds the bundled catalogue from the live site
include(":app", ":content", ":tools:content-sync")
