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
import dev.karmakrafts.conventions.kotlin.withAndroidLibrary
import dev.karmakrafts.conventions.kotlin.withBrowser
import dev.karmakrafts.conventions.kotlin.withDefaultDeviceTests
import dev.karmakrafts.conventions.kotlin.withDefaultHostTests
import dev.karmakrafts.conventions.kotlin.withJvm
import dev.karmakrafts.conventions.kotlin.withLinuxArm64StandaloneTests
import dev.karmakrafts.conventions.kotlin.withNative
import dev.karmakrafts.conventions.kotlin.withNodeJs
import dev.karmakrafts.conventions.kotlin.withWasmWasi
import dev.karmakrafts.conventions.kotlin.withWasmtime
import dev.karmakrafts.conventions.kotlin.withWeb
import dev.karmakrafts.conventions.setProjectInfo
import dev.karmakrafts.kcml.gradle.GenerateBuiltinElementTypes
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.jvm.tasks.KotlinJvmTest

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.dokka)
    id("dev.karmakrafts.kcml.buildtooling")
    signing
    `maven-publish`
}

val psiCatalogCompilerClasspath = configurations.named("psiCatalogCompilerClasspath")
val generateBuiltinElementTypes = tasks.register<GenerateBuiltinElementTypes>("generateBuiltinElementTypes") {
    description = "Generates built-in Kotlin PSI element types from the compiler catalog."
    compilerClasspath.from(psiCatalogCompilerClasspath)
    kind = GenerateBuiltinElementTypes.Kind.API
    sources = layout.buildDirectory.dir("generated/sources/$name")
}

configureJava(libs.versions.java)

configureDokka {
    withJava()
    withKotlin()
}

kotlin {
    explicitApi()
    defaultCompilerOptions()
    withSourcesJar()
    withAndroidLibrary("$group.api.psi") {
        withDefaultHostTests()
        withDefaultDeviceTests()
    }
    withNative()
    withLinuxArm64StandaloneTests()
    withJvm()
    withWeb {
        compilerOptions {
            target = "es2020"
        }
        useEsModules()
        withBrowser()
        withNodeJs()
    }
    withWasmWasi {
        @OptIn(ExperimentalWasmDsl::class) //
        withWasmtime()
    }
    applyDefaultHierarchyTemplate()
    sourceSets {
        commonMain {
            kotlin.srcDir(generateBuiltinElementTypes.flatMap { it.sources })
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}

tasks {
    withType<KotlinJvmTest>().configureEach {
        jvmArgs("-Xms2G", "-Xmx2G")
    }
}

publishing {
    setProjectInfo(
        name = "KCML PSI API",
        description = "PSI API layer for the KCML plugin API",
        url = "https://git.karmakrafts.dev/kk/kcml"
    )
}