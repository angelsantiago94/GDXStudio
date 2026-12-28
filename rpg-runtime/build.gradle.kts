plugins { java }

tasks.withType<JavaCompile>().configureEach {
    if (name == "compileJava") options.release.set(8) // rpg-runtime: Java 8 (Android); tests: toolchain 25
}
tasks.withType<Test> { useJUnitPlatform() }

dependencies {
    implementation(project(":runtime"))
    implementation(libs.gdx)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
