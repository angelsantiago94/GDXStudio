plugins { java }

tasks.withType<JavaCompile>().configureEach {
    if (name == "compileJava") options.release.set(8) // runtime: Java 8; tests: toolchain 25
}
tasks.withType<Test> { useJUnitPlatform() }

dependencies {
    implementation(libs.gdx)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
