pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

val remoteBuildCacheUrl = providers.environmentVariable("GRADLE_REMOTE_BUILD_CACHE_URL").orNull
if (remoteBuildCacheUrl != null) {
    buildCache {
        remote<HttpBuildCache> {
            url = uri(remoteBuildCacheUrl)
            isAllowInsecureProtocol = true
            isPush = true
        }
    }
}

rootProject.name = "TypeType-Android"

include(":app")
include(":baseline-profile")
include(":core:data")
include(":core:model")
include(":core:notifications")
include(":core:playback")
include(":core:resources")
include(":core:testing")
include(":core:ui")
include(":feature:channel")
include(":feature:home")
include(":feature:library")
include(":feature:live")
include(":feature:menu")
include(":feature:notifications")
include(":feature:player")
include(":feature:podcast")
include(":feature:publicplaylist")
include(":feature:remote")
include(":feature:search")
include(":feature:settings")
include(":feature:setup")
include(":feature:shorts")
include(":feature:subscriptions")
include(":player")
