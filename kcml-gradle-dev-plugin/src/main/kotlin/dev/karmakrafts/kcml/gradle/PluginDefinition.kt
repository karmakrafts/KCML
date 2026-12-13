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

import dev.karmakrafts.kcml.gradle.util.PluginIds
import org.gradle.api.Named
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import kotlin.io.path.div
import kotlin.jvm.java

class PluginDefinition(
    private val id: String,
    project: Project,
    objects: ObjectFactory
) : Named {
    val configPath: RegularFileProperty = objects.fileProperty().convention {
        val pluginManager = project.pluginManager
        val sourceSet = when {
            pluginManager.hasPlugin(PluginIds.KOTLIN_MP) -> {
                val extension = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
                extension.sourceSets.getByName("commonMain")
            }
            pluginManager.hasPlugin(PluginIds.KOTLIN_JVM) -> {
                val extension = project.extensions.getByType(KotlinJvmProjectExtension::class.java)
                extension.sourceSets.getByName("main")
            }
            else -> error("The Kotlin Multiplatform or Kotlin JVM plugin must be applied for KCML development")
        }
        (sourceSet.resources.singleFile.toPath() / "META-INF" / "$id.json").toFile()
    }
    
    override fun getName(): String = id
}