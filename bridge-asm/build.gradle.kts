plugins {
    `java-library`
}

apply(from = "../gradle/java.gradle.kts")

dependencies {
    compileOnlyApi("org.ow2.asm:asm:9.7")
}
