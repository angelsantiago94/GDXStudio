plugins {
    java
    `maven-publish`
}

group = "com.gdxstudio"
version = "1.3.1"

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    if (name == "compileJava") options.release.set(8) // runtime: Java 8; tests: toolchain 25
}
tasks.withType<Test> { useJUnitPlatform() }

dependencies {
    implementation(libs.gdx)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    // BitmapFont/Pixmap en tests headless (StageCapture).
    testRuntimeOnly("com.badlogicgames.gdx:gdx-platform:${libs.versions.gdx.get()}:natives-desktop")
    testImplementation("com.badlogicgames.gdx:gdx-backend-headless:${libs.versions.gdx.get()}")
    testImplementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:${libs.versions.gdx.get()}")
}
