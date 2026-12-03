pluginManagement {
    includeBuild("build-logic")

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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "BallisticSpec"
include(":core:designsystem")
include(":app:androidApp")
include(":app:shared")
include(":core:navigation")
include(":feature:target:api")
include(":feature:target:impl")
include(":feature:ballistics:api")
include(":feature:ballistics:impl")
include(":feature:favorites:api")
include(":feature:favorites:impl")
include(":feature:settings:api")
include(":feature:settings:impl") 
include(":feature:settings:presentation")
include(":core:common")
include(":core:model")
include(":core:preferences-model")
include(":core:units")
include(":core:ballistics-math")
include(":core:preferences-domain")
include(":core:preferences-data")
include(":core:localization")
include(":core:domain")
include(":core:data")
include(":core:database")
include(":core:network")
include(":core:hardware-ports")
include(":core:ui")
include(":feature:shottimer:api")
include(":feature:shottimer:domain")
include(":feature:shottimer:impl")
include(":feature:hitfactor:api")
include(":feature:hitfactor:domain")
include(":feature:hitfactor:impl")
include(":feature:sniper:api")
include(":feature:sniper:impl")
