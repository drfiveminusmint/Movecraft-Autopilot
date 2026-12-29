import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar.Companion.shadowJar
import org.gradle.kotlin.dsl.wrapper

plugins {

    java
    id("maven-publish")
    id("io.github.apdevteam.github-packages") version "1.2.3"
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("com.gradleup.shadow") version "9.6.1"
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
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.+")
    compileOnly("net.countercraft:movecraft:+")
    compileOnly("net.countercraft.movecraft.combat:movecraft-combat:+")
    implementation("com.github.bsommerfeld.pathetic-bukkit:core:5.5.2")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    shadowJar {
        archiveBaseName.set("Movecraft-Autopilot")
        archiveClassifier.set("")
        archiveVersion.set("")
        relocate (
            "de.bsommerfeld.pathetic", "net.countercraft.movecraft.libs.pathetic"
        )
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    build {
        dependsOn(shadowJar)
    }
}
