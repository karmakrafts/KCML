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
import dev.karmakrafts.conventions.kotlin.defaultCompilerOptions
import dev.karmakrafts.conventions.setProjectInfo
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.div
import kotlin.io.path.writeText

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.kotlin.serialization)
    signing
    `maven-publish`
}

configureJava(rootProject.libs.versions.java)

java {
    withSourcesJar()
    withJavadocJar() // We don't use Dokka here but we still need a javadoc JAR
}

kotlin {
    defaultCompilerOptions()
    sourceSets {
        main {
            resources.srcDir("build/generated")
        }
    }
}

dependencies {
    compileOnly(libs.kotlin.compiler.embeddable)
    compileOnly(libs.kotlin.native.compiler.embeddable)
    compileOnly(libs.autoService.annotations)
    kapt(libs.autoService.processor)
    testImplementation(libs.iridium)
    testImplementation(libs.kotlin.test)
    testImplementation(projects.kcmlPluginApi)
}

tasks {
    test {
        useJUnitPlatform()
        maxParallelForks = Runtime.getRuntime().availableProcessors()
    }
    val version = version.toString()
    val createVersionFile = register("createVersionFile") {
        group = "build"
        description = "Generate the version file embedded in the finished plugin JAR"
        outputs.file(
            layout.buildDirectory.asFile.get()
                .toPath() / "generated" / "dev" / "karmakrafts" / "kcml" / "processor" / "kcml.processor.version"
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
    named("sourcesJar") {
        dependsOn(createVersionFile)
        dependsOn("kaptKotlin")
        dependsOn(compileJava)
    }
    processResources {
        dependsOn(createVersionFile, "kaptKotlin")
    }
    compileKotlin { dependsOn(processResources) }
}

publishing {
    setProjectInfo(
        name = "KCML Plugin Processor",
        description = "Plugin processor compiler plugin for KCML",
        url = "https://git.karmakrafts.dev/kk/kcml"
    )
    publications {
        create<MavenPublication>("pluginProcessor") {
            from(components["kotlin"])
        }
    }
}