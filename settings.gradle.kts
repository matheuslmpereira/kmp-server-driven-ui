pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "kmp-server-driven-ui"
include(":backend", ":shared", ":android-app", ":android-navigation", ":android-viewbuilder-v1", ":android-viewbuilder-v2")
