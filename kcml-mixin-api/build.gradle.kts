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

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka)
    `maven-publish`
    signing
}

configureJava(rootProject.libs.versions.java)

configureDokka {
    withJava()
    withKotlin()
    dependsOn(projects.kcmlMixinBridge)
    dependsOn("https://asm.ow2.io/javadoc", "element-list")
}

java {
    withSourcesJar()
    withJavadocJar() // We don't use Dokka here but we still need a javadoc JAR
}

kotlin {
    defaultCompilerOptions()
    explicitApi()
}

dependencies {
    api(projects.kcmlMixinBridge)
    api(libs.ow2.asm.core)
    api(libs.ow2.asm.tree)
    testImplementation(libs.kotlin.test)
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    setProjectInfo(
        name = "KCML Mixin API",
        description = "JVM Mixin API layer for the KCML plugin API",
        url = "https://git.karmakrafts.dev/kk/kcml"
    )
    publications {
        create<MavenPublication>("mixinApi") {
            from(components["kotlin"])
        }
    }
}