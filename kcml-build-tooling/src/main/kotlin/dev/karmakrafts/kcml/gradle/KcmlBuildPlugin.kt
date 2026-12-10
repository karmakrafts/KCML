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

package dev.karmakrafts.kcml.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

@Suppress("UNUSED")
class KcmlBuildPlugin : Plugin<Project> {
    @Suppress("UnstableApiUsage")
    override fun apply(target: Project) {
        val compilerDependencies = target.configurations.dependencyScope("psiCatalogCompilerDependencies")
        target.configurations.resolvable("psiCatalogCompilerClasspath") {
            extendsFrom(compilerDependencies.get())
        }
        val libs = target.extensions.getByType<VersionCatalogsExtension>().named("libs")
        target.dependencies.addProvider(compilerDependencies.name, libs.findLibrary("kotlin-compiler-embeddable").get())
    }
}