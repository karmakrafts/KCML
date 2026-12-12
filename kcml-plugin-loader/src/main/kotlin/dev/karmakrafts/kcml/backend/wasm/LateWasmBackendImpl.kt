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

package dev.karmakrafts.kcml.backend.wasm

import dev.karmakrafts.kcml.api.backend.wasm.LateWasmBackend
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.log.LoggerFactory
import dev.karmakrafts.kcml.api.plugin.PluginLoader
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.api.target.WasmCompileTarget
import dev.karmakrafts.kcml.config.K2CompilerConfig
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.plugin.PluginLoaderImpl
import org.jetbrains.kotlin.backend.wasm.WasmBackendContext
import org.jetbrains.kotlin.backend.wasm.ir2wasm.WasmDeclarationCodegenContext
import org.jetbrains.kotlin.backend.wasm.ir2wasm.WasmTypeCodegenContext
import org.jetbrains.kotlin.config.MessageCollectorAccess
import org.jetbrains.kotlin.config.messageCollector

@OnlyOn(WasmCompileTarget::class)
internal class LateWasmBackendImpl(
    override val pluginId: String,
    override val context: WasmBackendContext,
    override val typeContext: WasmTypeCodegenContext,
    override val declarationContext: WasmDeclarationCodegenContext?,
    override val loader: PluginLoader
) : LateWasmBackend {
    override val config: CompilerConfig = K2CompilerConfig(context.configuration)
    override val compileTarget: WasmCompileTarget by lazy {
        PluginLoaderImpl.getCompileTarget(context.configuration) as WasmCompileTarget
    }

    @OptIn(MessageCollectorAccess::class)
    override val loggerFactory: LoggerFactory by lazy {
        MessageCollectorLoggerFactory(loader, context.configuration.messageCollector)
    }
    override val logger: Logger by lazy { loggerFactory.getForPlugin(pluginId) }
}