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

package dev.karmakrafts.kcml.backend.jvm

import dev.karmakrafts.kcml.api.backend.jvm.LateJvmBackend
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.log.LoggerFactory
import dev.karmakrafts.kcml.api.plugin.PluginLoader
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.config.K2CompilerConfig
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.plugin.PluginLoaderImpl
import org.jetbrains.kotlin.backend.jvm.JvmBackendContext
import org.jetbrains.kotlin.codegen.state.GenerationState
import org.jetbrains.kotlin.config.MessageCollectorAccess
import org.jetbrains.kotlin.config.messageCollector

@OnlyOn(JvmCompileTarget::class)
internal class LateJvmBackendImpl(
    override val pluginId: String, private val context: JvmBackendContext, override val loader: PluginLoader
) : LateJvmBackend {
    override val state: GenerationState get() = context.state
    override val config: CompilerConfig = K2CompilerConfig(context.configuration)
    override val compileTarget: JvmCompileTarget by lazy {
        PluginLoaderImpl.getCompileTarget(context.configuration) as JvmCompileTarget
    }

    @OptIn(MessageCollectorAccess::class)
    override val loggerFactory: LoggerFactory by lazy {
        MessageCollectorLoggerFactory(loader, context.configuration.messageCollector)
    }
    override val logger: Logger by lazy { loggerFactory.getForPlugin(pluginId) }
}