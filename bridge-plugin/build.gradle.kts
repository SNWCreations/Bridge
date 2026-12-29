plugins {
    `java-gradle-plugin`
}

apply(from = "../gradle/java.gradle.kts")

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

dependencies {
    implementation(project(":bridge-asm"))
    implementation("org.ow2.asm:asm-commons:9.7")
    implementation("org.codehaus.plexus:plexus-utils:3.5.1")
}

gradlePlugin {
    plugins {
        create("bridge") {
            id = "net.me1312.bridge"
            implementationClass = "bridge.gradle.BridgePlugin"
            displayName = "Bridge"
            description = "Transforms compiled Java classes with Bridge."
        }
    }
}

tasks.jar {
    from("../LICENSE")
}
