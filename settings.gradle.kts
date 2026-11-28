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
    }
}
rootProject.name = "NOVADESK"
include(
    ":app",
    ":core-model",
    ":core-data",
    ":core-ui",
    ":windowmanager",
    ":desktop",
    ":taskbar",
    ":startmenu",
    ":explorer",
    ":applications",
    ":browser",
    ":store",
    ":settings",
    ":security",
    ":users",
    ":workspaces",
    ":remote-windows",
    ":updates"
)
