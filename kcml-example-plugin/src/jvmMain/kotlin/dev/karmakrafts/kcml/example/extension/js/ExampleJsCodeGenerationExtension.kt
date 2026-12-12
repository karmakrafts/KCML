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

package dev.karmakrafts.kcml.example.extension.js

import dev.karmakrafts.kcml.api.backend.js.JsCodeGenerator
import dev.karmakrafts.kcml.api.backend.js.LateJsBackend
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.js.JsCodeGenerationExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrBlockBody
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrReturn
import dev.karmakrafts.kcml.api.ir.element.IrVariable
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import org.jetbrains.kotlin.js.backend.ast.JsBlock
import org.jetbrains.kotlin.js.backend.ast.JsIntLiteral
import org.jetbrains.kotlin.js.backend.ast.JsNode
import org.jetbrains.kotlin.js.backend.ast.JsReturn

@OnlyOn(JsCompileTarget::class)
@ExtensionId("example_js_code_generation_extension")
internal class ExampleJsCodeGenerationExtension : JsCodeGenerationExtension {
    override fun shouldProcess(element: IrElement, backend: LateJsBackend): Boolean {
        return when (element) {
            is IrConstant -> element.value == 0x4B434D4C
            is IrReturn -> (element.value as? IrConstant)?.value in listOf(0x4B434D4D, 0x4B434D4E)
            is IrVariable -> element.name == "jsLocalTransform"
            is IrBlockBody -> true
            is IrCall -> element.target.owner?.name == "jsTransformedIntrinsic"
            else -> false
        }
    }

    override fun JsCodeGenerator.process(element: IrElement): JsNode? {
        when (element) {
            is IrConstant -> return JsIntLiteral(45)
            is IrReturn -> {
                if ((element.value as? IrConstant)?.value == 0x4B434D4E) return JsReturn(JsIntLiteral(47))
                element.value = IrApi.factory.createConstant(46)
            }

            is IrVariable -> element.initializer = IrApi.factory.createConstant(48)

            is IrBlockBody -> if (currentFunction?.name == "jsBodyTransform") {
                val statement = element.statements.single() as IrReturn
                statement.value = IrApi.factory.createConstant(52)
                return JsBlock(element.statements.map { generateStatement(it) })
            }

            is IrCall -> {
                element.arguments =
                    element.arguments.toMutableList().apply { this[2] = IrApi.factory.createConstant(53) }
            }
        }
        return null
    }
}