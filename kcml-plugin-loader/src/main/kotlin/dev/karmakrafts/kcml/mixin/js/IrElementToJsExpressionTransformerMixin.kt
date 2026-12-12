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
import org.jetbrains.kotlin.ir.backend.js.transformers.irToJs.IrElementToJsExpressionTransformer
import org.jetbrains.kotlin.ir.backend.js.utils.JsGenerationContext
import org.jetbrains.kotlin.js.backend.ast.JsExpression

@OnlyOn(JsCompileTarget::class)
@OptIn(KCMLHookApi::class)
@DirectMixin(IrElementToJsExpressionTransformer::class, -999)
internal class IrElementToJsExpressionTransformerMixin {
    @Inject(name = "visitComposite", order = Order.BEFORE)
    fun visitComposite(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitVararg", order = Order.BEFORE)
    fun visitVararg(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitExpressionBody", order = Order.BEFORE)
    fun visitExpressionBody(
        @Capture(name = "body") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitFunctionExpression", order = Order.BEFORE)
    fun visitFunctionExpression(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitConst", order = Order.BEFORE)
    fun visitConst(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitStringConcatenation", order = Order.BEFORE)
    fun visitStringConcatenation(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitGetField", order = Order.BEFORE)
    fun visitGetField(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitGetValue", order = Order.BEFORE)
    fun visitGetValue(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitGetObjectValue", order = Order.BEFORE)
    fun visitGetObjectValue(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitSetField", order = Order.BEFORE)
    fun visitSetField(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitSetValue", order = Order.BEFORE)
    fun visitSetValue(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitDelegatingConstructorCall", order = Order.BEFORE)
    fun visitDelegatingConstructorCall(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitConstructorCall", order = Order.BEFORE)
    fun visitConstructorCall(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitCall", order = Order.BEFORE)
    fun visitCall(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitWhen", order = Order.BEFORE)
    fun visitWhen(
        @Capture(name = "expression") element: IrElement,
        @Capture context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitTypeOperator", order = Order.BEFORE)
    fun visitTypeOperator(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitDynamicMemberExpression", order = Order.BEFORE)
    fun visitDynamicMemberExpression(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitDynamicOperatorExpression", order = Order.BEFORE)
    fun visitDynamicOperatorExpression(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }

    @Inject(name = "visitRawFunctionReference", order = Order.BEFORE)
    fun visitRawFunctionReference(
        @Capture(name = "expression") element: IrElement,
        @Capture(name = "data") context: JsGenerationContext,
        result: ReturnContext<JsExpression>
    ) {
        val expression = JSHooks.onGenerateExpression(element, context) ?: return
        result.returnFromTarget(expression)
    }
}