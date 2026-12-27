plugins { java }

tasks.withType<JavaCompile> { options.release.set(8) }
tasks.withType<Test> { useJUnitPlatform() }

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
