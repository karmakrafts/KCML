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

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import dev.karmakrafts.conventions.configureJava
import dev.karmakrafts.conventions.kotlin.defaultCompilerOptions

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow)
    signing
}

configureJava(rootProject.libs.versions.java)

java {
    withSourcesJar()
    withJavadocJar() // We don't use Dokka here but we still need a javadoc JAR
}

kotlin {
    defaultCompilerOptions()
}

val shadeImplementation = configurations.create("shadeImplementation") {
    isTransitive = false
}

val shadeApi = configurations.create("shadeApi") {
    isTransitive = false
}

configurations {
    implementation { extendsFrom(shadeImplementation) }
    api { extendsFrom(shadeApi) }
}

dependencies {
    compileOnly(libs.kotlin.compiler.embeddable)
    compileOnly(libs.kotlin.native.compiler.embeddable)
    compileOnly(projects.kcmlMixinBridge)

    shadeApi(projects.kcmlPluginApi)
    shadeApi(projects.kcmlPsiApi)
    shadeApi(projects.kcmlFirApi)
    shadeApi(projects.kcmlIrApi)

    shadeImplementation(projects.kcmlPluginMetadata)
    shadeImplementation(projects.kcmlPsiK2)
    shadeImplementation(projects.kcmlFirK2)
    shadeImplementation(projects.kcmlIrK2)
    shadeImplementation(projects.kcmlHacks)
    shadeImplementation(projects.kcmlTargetProtocol)

    shadeApi(libs.semver)
    shadeApi(libs.ow2.asm.core)
    shadeApi(libs.ow2.asm.commons)
    compileOnly(libs.kotlin.reflect)
    shadeImplementation(libs.kotlinx.serialization.core)
    shadeImplementation(libs.kotlinx.serialization.json)
    shadeImplementation(libs.kotlinGraphs)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.iridium)
}

tasks {
    test {
        useJUnitPlatform()
        maxParallelForks = Runtime.getRuntime().availableProcessors()
    }
    jar {
        archiveClassifier = "slim"
    }
    shadowJar {
        configurations = setOf(shadeImplementation, shadeApi)
        archiveClassifier = ""
        filesMatching("META-INF/*.kotlin_module") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
        val relocationPrefix = "${rootProject.group}.internal"
        relocate("io.github.z4kn4fein.semver", "$relocationPrefix.io.github.z4kn4fein.semver")
        relocate("io.github.alexandrepiveteau.graphs", "$relocationPrefix.io.github.alexandrepiveteau.graphs")
        relocate("kotlinx.serialization", "$relocationPrefix.kotlinx.serialization")
        relocate("org.objectweb.asm", "$relocationPrefix.org.objectweb.asm")
    }
}

val ideaJar by tasks.registering(ShadowJar::class) {
    dependsOn(tasks.shadowJar)
    archiveClassifier = "idea"
    configurations = emptySet()
    from(tasks.shadowJar.map { shadow -> zipTree(shadow.archiveFile) })
    relocate("org.jetbrains.kotlin.com.intellij", "com.intellij")
}

configurations.create("ideaRuntimeElements") {
    isCanBeConsumed = true
    isCanBeResolved = false
    outgoing.artifact(ideaJar)
}