plugins { java }

dependencies {
    implementation(project(":runtime"))
    implementation(libs.gdx)
    implementation(libs.gdx.backend.lwjgl3)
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

// Primera prueba de F1: captura la pantalla fixture y escribe el .ui.json
// en build/capture/fixture.ui.json (ejecutar bajo Xvfb).
tasks.register<JavaExec>("runCapture") {
    group = "verification"
    description = "Captura FixtureScreen y escribe build/capture/fixture.ui.json"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.gdxstudio.capture.CaptureMain")
    systemProperty("capture.screen", "com.gdxstudio.capture.fixture.FixtureScreen")
    systemProperty("capture.out", layout.buildDirectory.file("capture/fixture.ui.json").get().asFile.absolutePath)
    systemProperty("capture.resolutions", "1280x720,800x480,1920x1080")
}
