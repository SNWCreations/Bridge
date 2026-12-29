import org.gradle.external.javadoc.StandardJavadocDocletOptions

plugins {
    `java-library`
    id("net.me1312.bridge")
}

apply(from = "../gradle/java.gradle.kts")

dependencies {
    compileOnly("org.ow2.asm:asm:9.7")
}

tasks.javadoc {
    title = "Bridge $version"
    setDestinationDir(file("../javadoc"))
    (options as StandardJavadocDocletOptions).apply {
        windowTitle = "Bridge"
        showFromPackage()
        addBooleanOption("Xdoclint:none", true)
        tags("implNote:a:Notes:")
    }
}

tasks.assemble {
    dependsOn(tasks.javadoc)
}
