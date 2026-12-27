plugins { java }

dependencies {
    implementation(project(":runtime"))
    implementation(libs.gdx)
    implementation(libs.gdx.backend.lwjgl3)
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")
}

tasks.register<JavaExec>("runSample") {
    group = "application"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.gdxstudio.sample.SampleMain")
}
