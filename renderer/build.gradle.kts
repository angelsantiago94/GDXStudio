plugins { java }

dependencies {
    implementation(project(":runtime"))
    implementation(libs.gdx)
    implementation(libs.gdx.backend.lwjgl3)
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-desktop")
    // Natives de escritorio: el catálogo no admite classifier, va explícito.
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test> { useJUnitPlatform() }

// Fat jar: el plugin lo lanza como proceso aparte con un solo -cp.
tasks.jar {
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(sourceSets.main.get().output)
    from(configurations.runtimeClasspath.get()
        .filter { it.name.endsWith(".jar") }.map { zipTree(it) })
}
