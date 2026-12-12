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

package dev.karmakrafts.kcml.mixin.js

import dev.karmakrafts.kcml.api.mixin.Capture
import dev.karmakrafts.kcml.api.mixin.DirectMixin
import dev.karmakrafts.kcml.api.mixin.Inject
import dev.karmakrafts.kcml.api.mixin.Inject.Order
import dev.karmakrafts.kcml.api.mixin.ReturnContext
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.hooks.KCMLHookApi
import dev.karmakrafts.kcml.hooks.js.JSHooks
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.backend.js.transformers.irToJs.IrElementToJsStatementTransformer
import org.jetbrains.kotlin.ir.backend.js.utils.JsGenerationContext
import org.jetbrains.kotlin.js.backend.ast.JsStatement

@OnlyOn(JsCompileTarget::class)
@OptIn(KCMLHookApi::class)
@DirectMixin(IrElementToJsStatementTransformer::class, -999)
internal class IrElementToJsStatementTransformerMixin {
    // The generic expression and delegating-constructor visitors already delegate to the expression transformer.
    @Inject(name = "visitBlockBody", order = Order.BEFORE)
    fun visitBlockBody(
        @Capture(name = "body") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitReturnableBlock", order = Order.BEFORE)
    fun visitReturnableBlock(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitBlock", order = Order.BEFORE)
    fun visitBlock(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitComposite", order = Order.BEFORE)
    fun visitComposite(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitFunctionExpression", order = Order.BEFORE)
    fun visitFunctionExpression(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitBreak", order = Order.BEFORE)
    fun visitBreak(
        @Capture(name = "jump") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitContinue", order = Order.BEFORE)
    fun visitContinue(
        @Capture(name = "jump") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitSetField", order = Order.BEFORE)
    fun visitSetField(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitSetValue", order = Order.BEFORE)
    fun visitSetValue(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitReturn", order = Order.BEFORE)
    fun visitReturn(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitThrow", order = Order.BEFORE)
    fun visitThrow(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitVariable", order = Order.BEFORE)
    fun visitVariable(
        @Capture(name = "declaration") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitCall", order = Order.BEFORE)
    fun visitCall(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitInstanceInitializerCall", order = Order.BEFORE)
    fun visitInstanceInitializerCall(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitTry", order = Order.BEFORE)
    fun visitTry(
        @Capture(name = "aTry") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitWhen", order = Order.BEFORE)
    fun visitWhen(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitWhileLoop", order = Order.BEFORE)
    fun visitWhileLoop(
        @Capture(name = "loop") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }

    @Inject(name = "visitDoWhileLoop", order = Order.BEFORE)
    fun visitDoWhileLoop(
        @Capture(name = "loop") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsStatement>
    ) {
        val statement = JSHooks.onGenerateStatement(element, context) ?: return
        result.returnFromTarget(statement)
    }
}