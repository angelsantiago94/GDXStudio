plugins {
    alias(libs.plugins.intellij.platform)
    java
}

dependencies {
    implementation(project(":renderer"))
    intellijPlatform {
        intellijIdea("2026.3.2") {}
    }
}

repositories {
    intellijPlatform {
        defaultRepositories()
    }
}

intellijPlatform {
    pluginConfiguration {
        name = "GdxStudio"
        version = "0.1.0"
        description = "Editor visual de Scene2D.UI para libGDX."
    }
}
