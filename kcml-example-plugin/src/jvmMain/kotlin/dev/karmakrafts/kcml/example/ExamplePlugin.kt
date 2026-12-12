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

import dev.karmakrafts.kcml.api.plugin.InitializationContext
import dev.karmakrafts.kcml.api.target.whenCompilingFor
import dev.karmakrafts.kcml.example.extension.js.ExampleJsCodeGenerationExtension
import dev.karmakrafts.kcml.example.extension.js.ExampleJsIntrinsicsExtension
import dev.karmakrafts.kcml.example.extension.js.ExampleLateJsExtension
import dev.karmakrafts.kcml.example.extension.jvm.ExampleJvmCodeGenerationExtension
import dev.karmakrafts.kcml.example.extension.jvm.ExampleJvmIntrinsicsExtension
import dev.karmakrafts.kcml.example.extension.llvm.ExampleLateNativeExtension
import dev.karmakrafts.kcml.example.extension.llvm.ExampleNativeCodeGenerationExtension
import dev.karmakrafts.kcml.example.extension.llvm.ExampleNativeIntrinsicsExtension
import dev.karmakrafts.kcml.example.extension.wasm.ExampleLateWasmExtension
import dev.karmakrafts.kcml.example.extension.wasm.ExampleWasmCodeGenerationExtension
import dev.karmakrafts.kcml.example.extension.wasm.ExampleWasmIntrinsicsExtension
import dev.karmakrafts.kcml.example.target.ExampleJsCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleJvmCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleJvmCompileTarget.AndroidType
import dev.karmakrafts.kcml.example.target.ExampleNativeCompileTarget
import dev.karmakrafts.kcml.example.target.ExampleWasmCompileTarget

internal actual fun initPlatform(context: InitializationContext) {
    context.extensionRegistry.apply {
        // JVM
        context.whenCompilingFor(ExampleJvmCompileTarget, AndroidType) {
            register(ExampleJvmCodeGenerationExtension())
            register(ExampleJvmIntrinsicsExtension())
        }
        // JS
        context.whenCompilingFor(ExampleJsCompileTarget.Type) {
            register(ExampleLateJsExtension())
            register(ExampleJsCodeGenerationExtension())
            register(ExampleJsIntrinsicsExtension())
        }
        // LLVM
        context.whenCompilingFor(ExampleNativeCompileTarget) {
            register(ExampleLateNativeExtension())
            register(ExampleNativeCodeGenerationExtension())
            register(ExampleNativeIntrinsicsExtension())
        }
        // WASM
        context.whenCompilingFor(ExampleWasmCompileTarget.Type) {
            register(ExampleLateWasmExtension())
            register(ExampleWasmCodeGenerationExtension())
            register(ExampleWasmIntrinsicsExtension())
        }
    }
}