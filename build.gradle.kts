import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "dev.alexp953"
version = "0.1.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    intellijPlatform {
        webstorm("2026.2.5.1")
        bundledPlugin("JavaScript")
        testFramework(TestFrameworkType.Platform, "262.12573.58")
    }
}

intellijPlatform {
    buildSearchableOptions = false

    pluginConfiguration {
        ideaVersion {
            sinceBuild = "261.22158.274"
            untilBuild = "263.7307.348"
        }
    }
}

tasks.test {
    val pluginZip = tasks.buildPlugin.flatMap { it.archiveFile }
    inputs.file(pluginZip)
    systemProperty("projectSearch.pluginZip", pluginZip.get().asFile.absolutePath)
}
