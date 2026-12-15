import org.gradle.kotlin.dsl.wrapper

plugins {
    id("java-library")
    id("maven-publish")
    id("io.github.apdevteam.github-packages") version "1.2.3"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    gradlePluginPortal()
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven {
        name = "GitHubPackages"
        url = uri("https://maven.pkg.github.com/apdevteam/movecraft")
        credentials {
            username = System.getenv("GITHUB_ACTOR")
            password = System.getenv("GITHUB_TOKEN")
        }
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.+")
    compileOnly("net.countercraft:movecraft:+")
    compileOnly("net.countercraft.movecraft.combat:movecraft-combat:+")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    jar {
        archiveBaseName.set("Movecraft-Autopilot")
        archiveClassifier.set("")
        archiveVersion.set("")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    wrapper  {
        gradleVersion = "9.4"
    }
}
