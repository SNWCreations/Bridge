plugins {
    java
    id("net.me1312.bridge")
}

apply(from = "../gradle/java.gradle.kts")

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

sourceSets.test {
    java.setSrcDirs(listOf("tests"))
}

dependencies {
    compileOnly(project(":bridge"))
    testImplementation(project(":bridge"))
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

tasks.test {
    useJUnit()
}
