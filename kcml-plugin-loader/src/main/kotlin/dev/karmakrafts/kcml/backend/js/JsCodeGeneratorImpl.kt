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

package dev.karmakrafts.kcml.backend.js

import dev.karmakrafts.kcml.api.backend.js.JsCodeGenerator
import dev.karmakrafts.kcml.api.backend.js.LateJsBackend
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrStatement
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.ir.backend.js.transformers.irToJs.IrElementToJsExpressionTransformer
import org.jetbrains.kotlin.ir.backend.js.transformers.irToJs.IrElementToJsStatementTransformer
import org.jetbrains.kotlin.ir.backend.js.utils.JsGenerationContext
import org.jetbrains.kotlin.ir.IrStatement as K2Statement
import org.jetbrains.kotlin.ir.expressions.IrExpression as K2Expression
import org.jetbrains.kotlin.js.backend.ast.JsExpression
import org.jetbrains.kotlin.js.backend.ast.JsStatement

@OnlyOn(JsCompileTarget::class)
internal class JsCodeGeneratorImpl(
    override val backend: LateJsBackend, private val context: JsGenerationContext
) : JsCodeGenerator {
    override val currentFunction: IrFunction?
        get() = context.currentFunction?.asKcmlIrElement(context.staticContext.backendContext.irBuiltIns) as IrFunction?

    override fun generateExpression(expression: IrExpression): JsExpression {
        return (expression.asK2IrElement() as K2Expression).accept(IrElementToJsExpressionTransformer(), context)
    }

    override fun generateStatement(statement: IrStatement): JsStatement {
        return (statement.asK2IrElement() as K2Statement).accept(IrElementToJsStatementTransformer(), context)
    }
}