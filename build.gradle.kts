subprojects {
    apply(plugin = "java")
    group = "com.gdxstudio"
    version = "0.1.0"
    repositories { mavenCentral() }
    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(25)) }
    }
}
