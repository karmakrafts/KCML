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
import dev.karmakrafts.kcml.gradle.k2
import dev.karmakrafts.kcml.gradle.komodo

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    id("dev.karmakrafts.kcml.kcml-gradle-dev-plugin")
}

if (!providers.gradleProperty("kcml.publishedDevPluginVersion").isPresent) {
    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("dev.karmakrafts.kcml:kcml-plugin-processor")).using(project(":kcml-plugin-processor"))
        }
    }
}

configureJava(libs.versions.java)

kotlin {
    defaultCompilerOptions()
    withSourcesJar()
    k2()
    komodo()
    applyDefaultHierarchyTemplate()
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.kcmlPluginApi)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}
