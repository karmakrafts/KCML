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

package dev.karmakrafts.kcml.example

import dev.karmakrafts.kcml.api.plugin.CompilerPlugin
import dev.karmakrafts.kcml.api.plugin.InitializationContext
import dev.karmakrafts.kcml.api.plugin.Plugin
import dev.karmakrafts.kcml.api.target.CompileTargetRegistry
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.example.extension.ExampleFirExtension
import dev.karmakrafts.kcml.example.extension.ExampleIrExtension
import dev.karmakrafts.kcml.example.extension.ExampleIrIntrinsicsExtension
import dev.karmakrafts.kcml.example.extension.syntax.ExampleSyntaxExtension
import dev.karmakrafts.kcml.example.target.ExampleJsCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleJsCompileTarget.Type
import dev.karmakrafts.kcml.example.target.ExampleJvmCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleJvmCompileTarget.AndroidType
import dev.karmakrafts.kcml.example.target.ExampleNativeCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleWasmCompileTarget

internal expect fun initPlatform(context: InitializationContext)

@Plugin("example")
class ExamplePlugin : CompilerPlugin {
    override fun registerTargets(registry: CompileTargetRegistry) {
        val nativeFactory = registry.factories.getValue(NativeCompileTarget)
        registry.apply {
            register(ExampleJvmCompileTarget) { ExampleJvmCompileTarget(false) }
            register(AndroidType) { ExampleJvmCompileTarget(true) }
            register(Type) { ExampleJsCompileTarget }
            register(ExampleWasmCompileTarget.Type) { ExampleWasmCompileTarget }
            register(ExampleNativeCompileTarget) { config ->
                @Suppress("KCML_TARGET_SPECIFIC_CODE") // TODO: find a way to avoid this
                ExampleNativeCompileTarget(nativeFactory(config) as NativeCompileTarget)
            }
        }
    }

    override fun init(context: InitializationContext) {
        context.logger.info("Loading example plugin!")
        context.extensionRegistry.apply {
            // Target-agnostic extensions
            register(ExampleSyntaxExtension())
            register(ExampleFirExtension())
            register(ExampleIrExtension())
            register(ExampleIrIntrinsicsExtension())
        }
        initPlatform(context)
    }
}