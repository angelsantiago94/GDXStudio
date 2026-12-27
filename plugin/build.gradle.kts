plugins {
    alias(libs.plugins.intellij.platform)
    java
}

dependencies {
    implementation(project(":runtime"))
    implementation(project(":renderer"))
    implementation(libs.gdx)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    intellijPlatform {
        intellijIdea("2026.3.2") {}
    }
}

tasks.test {
    useJUnitPlatform()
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
