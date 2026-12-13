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

package dev.karmakrafts.kcml.example.extension.wasm

import dev.karmakrafts.kcml.api.backend.wasm.LateWasmBackend
import dev.karmakrafts.kcml.api.backend.wasm.WasmCodeGenerator
import dev.karmakrafts.kcml.api.backend.wasm.const
import dev.karmakrafts.kcml.api.extension.ExtensionDependsOn
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.wasm.WasmIntrinsicsExtension
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.api.target.WasmCompileTarget
import org.jetbrains.kotlin.wasm.ir.source.location.SourceLocation

@OnlyOn(WasmCompileTarget::class)
@ExtensionId("example_wasm_intrinsics_extension")
@ExtensionDependsOn("example_wasm_code_generation_extension")
internal class ExampleWasmIntrinsicsExtension : WasmIntrinsicsExtension {
    companion object {
        private const val ANNOTATION_NAME = "dev.karmakrafts.example.CustomIntrinsic"
    }

    override fun shouldProcess(call: IrFunctionAccess, backend: LateWasmBackend): Boolean {
        return call.hasTargetAnnotation(ANNOTATION_NAME)
    }

    override fun WasmCodeGenerator.process(call: IrFunctionAccess) {
        if (call.target.owner?.name == "wasmTransformedIntrinsic") {
            val arguments = call.arguments.filterNotNull()
            arguments.forEachIndexed { index, argument ->
                generateExpression(argument)
                if (index != arguments.lastIndex) expressionBuilder.buildDrop(SourceLocation.NoLocation("Unused argument"))
            }
            return
        }
        const(44)
    }
}