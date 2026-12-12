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

package dev.karmakrafts.kcml.iridium

import dev.karmakrafts.iridium.pipeline.CompilerTarget
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.config.CompilerConfigKey
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

internal class TestCompilerConfig(
    private val configuration: CompilerConfiguration, target: CompilerTarget
) : CompilerConfig {
    companion object {
        private val valuesKey = CompilerConfigurationKey.create<Map<CompilerConfigKey<*>, Any>>("Iridium plugin settings")
    }

    override val targetName: String = target.name.lowercase()

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(key: CompilerConfigKey<T>): T? = configuration[valuesKey]?.get(key) as T?

    override fun <T : Any> put(key: CompilerConfigKey<T>, value: T) {
        configuration.put(valuesKey, configuration[valuesKey].orEmpty() + (key to value))
    }
}