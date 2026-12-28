plugins {
    alias(libs.plugins.intellij.platform)
    java
}

dependencies {
    implementation(project(":runtime"))
    implementation(project(":rpg-runtime"))
    implementation(project(":renderer"))
    implementation(project(":export"))
    implementation(libs.gdx)
    implementation(libs.gdx.tools)
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-jnigen-loader:2.5.2")
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    intellijPlatform {
        intellijIdea("2026.3.2") {}
    }
}

tasks.processResources {
    // Plantillas del asistente: wrapper propio y fuentes del runtime.
    from(rootProject.file("gradle/wrapper")) { into("project-template/gradle/wrapper") }
    from(rootProject.file("gradlew")) { into("project-template") }
    from(rootProject.file("gradlew.bat")) { into("project-template") }
    from(rootProject.file("runtime/src/main/java")) { into("project-template/gdxstudio/src/main/java") }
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
