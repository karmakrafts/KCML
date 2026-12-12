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

package dev.karmakrafts.kcml.backend.wasm

import dev.karmakrafts.kcml.api.backend.wasm.LateWasmBackend
import dev.karmakrafts.kcml.api.backend.wasm.WasmCodeGenerator
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.api.target.WasmCompileTarget
import dev.karmakrafts.kcml.hooks.KCMLHookApi
import dev.karmakrafts.kcml.hooks.wasm.BodyGeneratorView
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.backend.wasm.ir2wasm.WasmFunctionCodegenContext
import org.jetbrains.kotlin.wasm.ir.WasmExpressionBuilder
import org.jetbrains.kotlin.ir.expressions.IrExpression as K2IrExpression

@OnlyOn(WasmCompileTarget::class)
internal class WasmCodeGeneratorImpl( // @formatter:off
    override val backend: LateWasmBackend,
    private val functionContext: WasmFunctionCodegenContext? = null,
    private val body: WasmExpressionBuilder? = null,
    private val generateExpressionCallback: ((K2IrExpression) -> Unit)? = null
) : WasmCodeGenerator {
    // @formatter:on
    companion object {
        @OptIn(KCMLHookApi::class)
        fun fromView( // @formatter:off
            backend: LateWasmBackend,
            view: BodyGeneratorView
        ): WasmCodeGeneratorImpl = WasmCodeGeneratorImpl( // @formatter:on
            backend = backend,
            functionContext = view.functionContext,
            body = view.body,
            generateExpressionCallback = view.generateExpressionCallback
        )
    }

    override val context: WasmFunctionCodegenContext
        get() = checkNotNull(functionContext) { "No active WebAssembly function body" }

    override val currentFunction: IrFunction?
        get() = functionContext?.irFunction?.asKcmlIrElement(backend.context.irBuiltIns) as IrFunction?

    override val expressionBuilder: WasmExpressionBuilder
        get() = checkNotNull(body) { "No active WebAssembly function body" }

    override fun generateExpression(expression: IrExpression) {
        val generate = checkNotNull(generateExpressionCallback) { "No active WebAssembly function body" }
        val delegate = requireNotNull(expression.asK2IrElement() as? K2IrExpression) { "Expected a K2 IR expression" }
        generate(delegate)
    }
}