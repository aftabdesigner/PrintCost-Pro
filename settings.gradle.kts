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

rootProject.name = "PrintCostPro"

include(":app")
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:pdf")
include(":core:billing")
include(":core:analytics")
include(":feature:calculator")
include(":feature:quotes")
include(":feature:recipes")
include(":feature:paywall")
