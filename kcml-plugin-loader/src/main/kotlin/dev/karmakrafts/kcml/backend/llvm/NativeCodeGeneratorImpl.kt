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

package dev.karmakrafts.kcml.backend.llvm

import dev.karmakrafts.kcml.api.backend.llvm.LateNativeBackend
import dev.karmakrafts.kcml.api.backend.llvm.NativeCodeGenerator
import dev.karmakrafts.kcml.api.backend.llvm.NativeTypes
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.hooks.llvm.CodeGeneratorVisitorView
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import kotlinx.cinterop.ExperimentalForeignApi
import llvm.LLVMBuilderRef
import llvm.LLVMTypeRef
import llvm.LLVMValueRef
import org.jetbrains.kotlin.backend.konan.llvm.LlvmCallable
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrFunctionAccessExpression
import org.jetbrains.kotlin.ir.types.IrType as K2IrType

@OnlyOn(NativeCompileTarget::class)
@OptIn(ExperimentalForeignApi::class)
internal class NativeCodeGeneratorImpl( // @formatter:off
    private val tryMaterializeFunctionCallback: (IrSimpleFunction) -> LlvmCallable?,
    private val tryMaterializeTypeCallback: (K2IrType) -> LLVMTypeRef?,
    private val evaluateExplicitArgsCallback: (IrFunctionAccessExpression) -> List<LLVMValueRef>,
    override val backend: LateNativeBackend,
    override val unitInstance: LLVMValueRef,
    private val functionBuilderGetter: () -> LLVMBuilderRef
) : NativeCodeGenerator { // @formatter:on
    companion object {
        fun fromView( // @formatter:off
            view: CodeGeneratorVisitorView,
            backend: LateNativeBackend
        ): NativeCodeGeneratorImpl = NativeCodeGeneratorImpl( // @formatter:on
            tryMaterializeFunctionCallback = view.codeGenerator.tryMaterializeFunctionCallback,
            tryMaterializeTypeCallback = view.codeGenerator.tryMaterializeTypeCallback,
            evaluateExplicitArgsCallback = view.evaluateExplicitArgsCallback,
            backend = backend,
            unitInstance = view.codeGenerator.unitInstance,
            functionBuilderGetter = { view.functionGenContextGetter().builderGetter() })
    }

    override val types: NativeTypes by lazy { NativeTypesImpl(backend.llvmContext) }

    override val functionBuilder: LLVMBuilderRef
        get() = functionBuilderGetter()

    override fun evaluateExplicitArgs(expression: IrFunctionAccess): List<LLVMValueRef> {
        return evaluateExplicitArgsCallback(expression.asK2IrElement() as IrFunctionAccessExpression)
    }

    override fun tryMaterializeFunction(function: IrFunction): LlvmCallable? {
        val simpleFunction = function.asK2IrElement() as? IrSimpleFunction ?: return null
        return tryMaterializeFunctionCallback(simpleFunction)
    }

    override fun tryMaterializeType(type: IrType): LLVMTypeRef? {
        return tryMaterializeTypeCallback(type.asK2IrType())
    }
}