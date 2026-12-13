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

package dev.karmakrafts.kcml.example.extension.llvm

import dev.karmakrafts.kcml.api.backend.llvm.LateNativeBackend
import dev.karmakrafts.kcml.api.backend.llvm.NativeCodeGenerator
import dev.karmakrafts.kcml.api.backend.llvm.llvm
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.llvm.NativeCodeGenerationExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrReturn
import dev.karmakrafts.kcml.api.ir.element.IrVariable
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import kotlinx.cinterop.ExperimentalForeignApi
import llvm.LLVMValueRef

@OnlyOn(NativeCompileTarget::class)
@OptIn(ExperimentalForeignApi::class)
@ExtensionId("example_native_code_generation_extension")
internal class ExampleNativeCodeGenerationExtension : NativeCodeGenerationExtension {
    override fun shouldProcess(element: IrElement, backend: LateNativeBackend): Boolean {
        return when (element) {
            is IrConstant -> element.value == 0x4B434D4C
            is IrReturn -> (element.value as? IrConstant)?.value == 0x4B434D4D
            is IrFunction -> !element.isConstructor && element.name == "nativeDeclarationTransform"
            is IrVariable -> element.name == "nativeLocalTransform"
            else -> false
        }
    }

    override fun NativeCodeGenerator.process(element: IrElement): LLVMValueRef? {
        val factory = IrApi.factory
        when (element) {
            is IrConstant -> return 45.llvm
            is IrReturn -> element.value = factory.createConstant(46)

            is IrFunction -> element.body?.let { body ->
                factory.transformExpressions(body) { expression ->
                    if (expression is IrConstant && expression.value == 43) factory.createConstant(47) else expression
                }
            }

            is IrVariable -> element.initializer = factory.createConstant(48)
        }
        return null
    }
}