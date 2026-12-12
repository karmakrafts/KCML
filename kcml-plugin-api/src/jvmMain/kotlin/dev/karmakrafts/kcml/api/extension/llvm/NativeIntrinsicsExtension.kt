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

package dev.karmakrafts.kcml.api.extension.llvm

import dev.karmakrafts.kcml.api.backend.llvm.LateNativeBackend
import dev.karmakrafts.kcml.api.backend.llvm.NativeCodeGenerator
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import kotlinx.cinterop.ExperimentalForeignApi
import llvm.LLVMValueRef

/**
 * Contributes custom intrinsic handling to Kotlin/Native code generation.
 *
 * KCML consults implementations while lowering IR calls to LLVM so an extension can replace a
 * recognized call with its own LLVM value.
 */
@OnlyOn(NativeCompileTarget::class)
@OptIn(ExperimentalForeignApi::class)
public interface NativeIntrinsicsExtension : NativeCodeGenerationExtension {
    /**
     * Delegates non-constructor IR calls to the call-specific predicate.
     *
     * @param element IR element about to be generated.
     * @param backend KCML context exposing the active native compilation and LLVM state.
     * @return `false` for other elements, otherwise the call-specific predicate result.
     */
    override fun shouldProcess(element: IrElement, backend: LateNativeBackend): Boolean {
        return element is IrCall && !element.isConstructorCall && shouldProcess(element, backend)
    }

    /**
     * Evaluates a call's explicit arguments once before invoking the call-specific processor.
     *
     * @param element IR element selected for processing.
     * @return the replacement LLVM value, or `null` if [element] is not a non-constructor IR call.
     */
    override fun NativeCodeGenerator.process(element: IrElement): LLVMValueRef? {
        if (element !is IrCall || element.isConstructorCall) return null
        return process(element, evaluateExplicitArgs(element))
    }

    /**
     * Determines whether an IR call should be lowered as an intrinsic by this extension.
     *
     * @param call IR call being considered by Kotlin/Native code generation.
     * @param backend KCML context exposing the active native and LLVM backend state.
     * @return `true` when [process] should lower [call].
     */
    public fun shouldProcess(call: IrCall, backend: LateNativeBackend): Boolean

    /**
     * Lowers a recognized IR call to an LLVM value.
     *
     * @receiver generator for the active native function.
     * @param call IR call selected by [shouldProcess].
     * @param args already evaluated LLVM values for the call's explicit arguments, in evaluation order.
     * @return LLVM value that replaces [call] in the generated native code.
     */
    public fun NativeCodeGenerator.process(call: IrCall, args: List<LLVMValueRef>): LLVMValueRef
}