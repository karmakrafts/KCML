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

package dev.karmakrafts.kcml.gradle.util

import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact

internal object BuildInfo {
    const val GROUP: String = "dev.karmakrafts.kcml"
    const val PLUGIN_NAME: String = "kcml-plugin-processor"
    const val PLUGIN_ID: String = "kcml-processor"

    val version: String by lazy {
        BuildInfo::class.java.getResourceAsStream("/dev/karmakrafts/kcml/dev/gradle/kcml.dev.version")
            ?.bufferedReader()
            .use {
                it?.readText()
            }!!
    }

    val pluginArtifact: SubpluginArtifact = SubpluginArtifact(
        GROUP, PLUGIN_NAME, version
    )
}