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

package dev.karmakrafts.kcml.backend

import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.log.LoggerFactory
import dev.karmakrafts.kcml.api.plugin.PluginLoader
import dev.karmakrafts.kcml.config.K2CompilerConfig
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.config.CompilerConfiguration

internal abstract class AbstractIrBackend( // @formatter:off
    override val pluginId: String,
    protected val context: IrPluginContext,
    configuration: CompilerConfiguration,
    override val loggerFactory: LoggerFactory,
    override val logger: Logger,
    override val loader: PluginLoader
) : IrBackend { // @formatter:on
    override val config: CompilerConfig = K2CompilerConfig(configuration)
}