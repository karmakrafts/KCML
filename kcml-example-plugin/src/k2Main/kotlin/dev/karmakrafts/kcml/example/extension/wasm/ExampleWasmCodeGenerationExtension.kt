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
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.wasm.WasmCodeGenerationExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrBlockBody
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrClass
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrField
import dev.karmakrafts.kcml.api.ir.element.IrFile
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrReturn
import dev.karmakrafts.kcml.api.ir.element.IrVariable
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.api.target.WasmCompileTarget

@OnlyOn(WasmCompileTarget::class)
@ExtensionId("example_wasm_code_generation_extension")
internal class ExampleWasmCodeGenerationExtension : WasmCodeGenerationExtension {
    override fun shouldProcess(element: IrElement, backend: LateWasmBackend): Boolean {
        return when (element) {
            is IrConstant -> element.value == 0x4B434D4C
            is IrReturn -> (element.value as? IrConstant)?.value == 0x4B434D4D
            is IrFunction -> element.name == "wasmDeclarationTransform"
            is IrVariable -> element.name == "wasmLocalTransform"
            is IrClass -> element.name == "WasmDeclarationTransformClass"
            is IrField -> element.name == "wasmFieldTransform"
            is IrFile -> element.path.endsWith("WasmCodeGenerationTest.kt")
            is IrBlockBody -> true
            is IrCall -> element.target.owner?.name == "wasmTransformedIntrinsic"
            else -> false
        }
    }

    override fun WasmCodeGenerator.process(element: IrElement): Boolean {
        val factory = IrApi.factory

        fun replaceConstants(root: IrElement, value: Int) {
            factory.transformExpressions(root) { expression ->
                if (expression is IrConstant && expression.value == 43) factory.createConstant(value)
                else expression
            }
        }

        when (element) {
            is IrConstant -> {
                const(45)
                return true
            }

            is IrReturn -> element.value = factory.createConstant(46)

            is IrFunction -> replaceConstants(element, 47)
            is IrVariable -> element.initializer = factory.createConstant(48)

            is IrFile -> element.declarations.filterIsInstance<IrFunction>()
                .filter { function -> function.name == "wasmFileTransform" }
                .forEach { function -> replaceConstants(function, 49) }

            is IrClass -> replaceConstants(element, 50)
            is IrField -> if (element.initializer != null) element.initializer = factory.createConstant(51)

            is IrBlockBody -> if (currentFunction?.name == "wasmBodyTransform") {
                replaceConstants(element, 52)
            }

            is IrCall -> {
                element.arguments = element.arguments.toMutableList().apply {
                    this[2] = factory.createConstant(53)
                }
            }
        }
        return false
    }
}