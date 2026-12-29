# Bridge ASM
Bridge transforms compiled Java classes to add language features using existing Java semantics.
* [**Redirection of constructors, methods, &amp; fields**](https://github.com/ME1312/Bridge/wiki/Features#bridges) *with* `@Bridge`
* [**Unsafe native referencing of classes, constructors, methods, &amp; fields**](https://github.com/ME1312/Bridge/wiki/Features#invocations) *with* `Invocation`
* [**Unrestricted `goto` execution jumping**](https://github.com/ME1312/Bridge/wiki/Features#jumps) *with* `Label` &amp; `Jump`
* [**Automatic multi-release class forking**](https://github.com/ME1312/Bridge/wiki/Features#forks) *with* `Invocation.LANGUAGE_LEVEL`
* [**Native unchecked casting, throwing, &amp; handling**](https://github.com/ME1312/Bridge/wiki/Features#unchecked) *with* `Unchecked`
* [**Post-compile class hierarchy modification**](https://github.com/ME1312/Bridge/wiki/Features#type-adoption) *with* `@Adopt`
* [**Public implementation hiding**](https://github.com/ME1312/Bridge/wiki/Features#appending-the-synthetic-modifier) *with* `@Synthetic`
* [**Optional stripping of debug metadata**](https://github.com/ME1312/Bridge/wiki/Features#removing-debug-metadata)

*This project can always benefit from your submission of [additional automated testing](https://github.com/ME1312/Bridge/issues/1)!*
<br><br>

## Building and using Bridge

Run `gradle build` from this directory with Gradle 9 and JDK 17 or later.
For a Gradle project that embeds this repository at `dependency/bridge`, include the plugin build and API project in `settings.gradle.kts`.

```kotlin
includeBuild("dependency/bridge/bridge-plugin")
include(":bridge")
project(":bridge").projectDir = file("dependency/bridge/bridge")
```

Apply the plugin in the Java project's `build.gradle.kts` to transform its main classes after compilation.

```kotlin
plugins {
    java
    id("net.me1312.bridge")
}

dependencies {
    compileOnly(project(":bridge"))
}
```
