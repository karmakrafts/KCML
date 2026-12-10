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

import dev.karmakrafts.conventions.configureJava
import dev.karmakrafts.conventions.dokka.configureDokka
import dev.karmakrafts.conventions.dokka.withJava
import dev.karmakrafts.conventions.dokka.withKotlin
import dev.karmakrafts.conventions.kotlin.defaultCompilerOptions
import dev.karmakrafts.conventions.setProjectInfo
import dev.karmakrafts.kcml.gradle.GenerateK2FirTree

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka)
    id("dev.karmakrafts.kcml.buildtooling")
    signing
    `maven-publish`
}

val generateK2FirTree = tasks.register<GenerateK2FirTree>("generateK2FirTree") {
    description = "Generates the K2-backed KCML FIR node and type wrappers."
    sources = layout.buildDirectory.dir("generated/sources/$name")
}

configureJava(rootProject.libs.versions.java)

configureDokka {
    withJava()
    withKotlin()
    dependsOn(projects.kcmlFirApi)
}

java {
    withSourcesJar()
}

kotlin {
    defaultCompilerOptions()
    sourceSets.named("main") {
        kotlin.srcDir(generateK2FirTree.flatMap { it.sources })
    }
}

dependencies {
    api(projects.kcmlFirApi)
    implementation(libs.kotlin.compiler.embeddable)
    implementation(libs.kotlin.native.compiler.embeddable)
    testImplementation(libs.kotlin.test)
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    setProjectInfo(
        name = "KCML FIR K2",
        description = "K2 FIR layer implementation for the KCML plugin API",
        url = "https://git.karmakrafts.dev/kk/kcml"
    )
    publications {
        create<MavenPublication>("firK2") {
            from(components["kotlin"])
        }
    }
}