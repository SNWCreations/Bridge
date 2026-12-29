group = "net.ME1312.ASM"
version = "-PLACEHOLDER"

repositories {
    mavenCentral()
}

extensions.configure<SourceSetContainer> {
    named("main") { java.setSrcDirs(listOf("java")) }
}

extensions.configure<JavaPluginExtension> {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

tasks.withType<JavaCompile>().configureEach {
    options.release.convention(8)
    options.compilerArgs.add("-parameters")
}
