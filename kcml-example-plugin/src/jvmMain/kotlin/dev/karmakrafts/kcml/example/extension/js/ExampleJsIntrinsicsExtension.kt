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
import dev.karmakrafts.kcml.api.extension.ExtensionDependsOn
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.js.JsIntrinsicsExtension
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import org.jetbrains.kotlin.js.backend.ast.JsBinaryOperation
import org.jetbrains.kotlin.js.backend.ast.JsBinaryOperator
import org.jetbrains.kotlin.js.backend.ast.JsExpression
import org.jetbrains.kotlin.js.backend.ast.JsIntLiteral

@OnlyOn(JsCompileTarget::class)
@ExtensionId("example_js_intrinsics_extension")
@ExtensionDependsOn("example_js_code_generation_extension")
internal class ExampleJsIntrinsicsExtension : JsIntrinsicsExtension {
    companion object {
        private const val annotationName = "dev.karmakrafts.example.CustomIntrinsic"
    }

    override fun shouldProcess(call: IrFunctionAccess, backend: LateJsBackend): Boolean {
        return call.hasTargetAnnotation(annotationName)
    }

    override fun JsCodeGenerator.process(call: IrFunctionAccess): JsExpression {
        val arguments = call.arguments.filterNotNull().map { argument -> generateExpression(argument) }
        val expressions = if (call.target.owner?.name == "jsTransformedIntrinsic") {
            arguments
        }
        else arguments + JsIntLiteral(44)
        return expressions.reduce { left, right -> JsBinaryOperation(JsBinaryOperator.COMMA, left, right) }
    }
}