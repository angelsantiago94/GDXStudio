pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
rootProject.name = "GdxStudio"
include(":runtime", ":plugin", ":renderer", ":export", ":sample", ":rpg-runtime", ":capture")
