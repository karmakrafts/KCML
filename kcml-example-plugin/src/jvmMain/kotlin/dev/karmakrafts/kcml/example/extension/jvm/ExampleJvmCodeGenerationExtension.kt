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

package dev.karmakrafts.kcml.example.extension.jvm

import dev.karmakrafts.kcml.api.backend.jvm.JvmCodeGenerator
import dev.karmakrafts.kcml.api.backend.jvm.LateJvmBackend
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.jvm.JvmCodeGenerationExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrReturn
import dev.karmakrafts.kcml.api.ir.element.IrVariable
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import org.jetbrains.kotlin.backend.jvm.codegen.PromisedValue
import org.jetbrains.org.objectweb.asm.Type

@OnlyOn(JvmCompileTarget::class)
@ExtensionId("example_jvm_code_generation_extension")
internal class ExampleJvmCodeGenerationExtension : JvmCodeGenerationExtension {
    override fun shouldProcess(element: IrElement, backend: LateJvmBackend): Boolean {
        return when (element) {
            is IrConstant -> element.value == 0x4B434D4C
            is IrReturn -> (element.value as? IrConstant)?.value == 0x4B434D4D
            is IrVariable -> element.name == "jvmLocalTransform"
            else -> false
        }
    }

    override fun JvmCodeGenerator.process(element: IrElement): PromisedValue? {
        when (element) {
            is IrConstant -> {
                instructionAdapter.iconst(45)
                return materialValue(Type.INT_TYPE, element.type)
            }

            is IrReturn -> element.value = IrApi.factory.createConstant(46)
            is IrVariable -> element.initializer = IrApi.factory.createConstant(48)
        }
        return null
    }
}