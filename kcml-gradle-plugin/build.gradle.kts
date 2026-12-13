/*
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import dev.karmakrafts.conventions.GitLabCI
import dev.karmakrafts.conventions.apache2License
import dev.karmakrafts.conventions.configureJava
import dev.karmakrafts.conventions.defaultDependencyLocking
import dev.karmakrafts.conventions.dokka.configureDokka
import dev.karmakrafts.conventions.dokka.withGradle
import dev.karmakrafts.conventions.dokka.withJava
import dev.karmakrafts.conventions.dokka.withKotlin
import dev.karmakrafts.conventions.dokka.withKotlinGradle
import dev.karmakrafts.conventions.kotlin.defaultCompilerOptions
import dev.karmakrafts.conventions.setProjectInfo
import dev.karmakrafts.conventions.setRepository
import dev.karmakrafts.conventions.signPublications
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.div
import kotlin.io.path.writeText

plugins {
    alias(libs.plugins.karmaConventions)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka)
    alias(libs.plugins.shadow)
    `java-gradle-plugin`
    `maven-publish`
    signing
}

group = "dev.karmakrafts.kcml"
version = GitLabCI.getDefaultVersion(libs.versions.kcml)
if (GitLabCI.isCI) defaultDependencyLocking()

configureJava(rootProject.libs.versions.java)

configureDokka {
    withJava()
    withKotlin()
    withKotlinGradle()
    withGradle()
    dependsOn(projects.kcmlGradleApi)
}

subprojects {
    group = rootProject.group
    version = rootProject.version
    layout.buildDirectory = rootProject.layout.buildDirectory.dir("shared/$name")
}

val shade = configurations.create("shade") {
    isTransitive = true
}

configurations {
    compileOnly { extendsFrom(shade) }
    testImplementation { extendsFrom(shade) }
    apiElements {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.shadowJar)
    }
    runtimeElements {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.shadowJar)
    }
}

dependencies {
    compileOnly(gradleApi())
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly("org.jetbrains.kotlin:kotlin-klib-commonizer-api:${libs.versions.kotlin.get()}")

    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    shade(projects.kcmlAgentProtocol)
    shade(projects.kcmlTargetProtocol)
    shade(projects.kcmlGradleApi)
    shade(projects.kcmlHacks)

    testImplementation(libs.kotlin.gradle.plugin)
    testImplementation(libs.kotlin.test)
}

kotlin {
    defaultCompilerOptions()
    sourceSets {
        main {
            resources.srcDir("build/generated")
        }
    }
}

tasks {
    check {
        dependsOn(subprojects.map { "${it.path}:check" })
    }
    test {
        useJUnitPlatform()
    }
    val version = version.toString()
    val createVersionFile = register("createVersionFile") {
        group = "build"
        description = "Generate the version file embedded in the finished plugin JAR"
        outputs.file(
            layout.buildDirectory.asFile.get()
                .toPath() / "generated" / "dev" / "karmakrafts" / "kcml" / "gradle" / "kcml.version"
        )
        inputs.property("version", version)
        doFirst {
            val path = outputs.files.singleFile.toPath()
            path.deleteIfExists()
            path.parent.createDirectories()
            path.writeText(version)
        }
        outputs.upToDateWhen { false } // Always re-generate this file
    }
    processResources {
        dependsOn(createVersionFile)
    }
    compileKotlin {
        dependsOn(processResources)
    }
    jar {
        archiveClassifier = "slim"
    }
    shadowJar {
        archiveClassifier = ""
        configurations = listOf(shade)
        relocate("org.objectweb.asm", "dev.karmakrafts.kcml.gradle.internal.asm")
        dependencies {
            exclude { "kotlin-stdlib" in it.moduleName }
            exclude { "kotlin-reflect" in it.moduleName }
            exclude { "kotlinx-serialization" in it.moduleName }
        }
    }
    assemble {
        dependsOn(shadowJar)
    }
}

gradlePlugin {
    System.getenv("CI_PROJECT_URL")?.let {
        website = it
        vcsUrl = it
    }
    plugins {
        create("gradlePlugin") {
            id = "$group.kcml-gradle-plugin"
            implementationClass = "$group.gradle.KCMLGradlePlugin"
            displayName = "KCML Gradle Plugin"
            description = "Gradle plugin for applying the KCML compiler plugin"
            tags.addAll("kotlin", "native", "interop", "codegen")
        }
    }
}

publishing {
    apache2License()
    setRepository("github.com", "karmakrafts/kcml")
    with(GitLabCI) { karmaKraftsDefaults() }
    setProjectInfo(
        name = "KCML Gradle Plugin",
        description = "Gradle plugin for the Kotlin Compiler Meta Loader",
        url = "https://git.karmakrafts.dev/kk/kcml"
    )
    publications {
        withType<MavenPublication>().configureEach {
            pom.withXml {
                val dependenciesNode = asNode().children().filterIsInstance<groovy.util.Node>().find {
                    val name = it.name()
                    name == "dependencies" || (name is groovy.namespace.QName && name.localPart == "dependencies")
                }
                dependenciesNode?.children()?.filterIsInstance<groovy.util.Node>()?.filter { dep ->
                    val artifactId = dep.children().filterIsInstance<groovy.util.Node>().find {
                        val name = it.name()
                        name == "artifactId" || (name is groovy.namespace.QName && name.localPart == "artifactId")
                    }?.text()
                    artifactId in setOf( // @formatter:off
                        "kcml-agent-protocol",
                        "kcml-target-protocol",
                        "kcml-gradle-api",
                        "kcml-hacks",
                        "asm"
                    ) // @formatter:on
                }?.forEach { dependenciesNode.remove(it) }
            }
        }
    }
}

signing {
    signPublications()
}