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
import dev.karmakrafts.kcml.api.extension.llvm.NativeIntrinsicsExtension
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toLong
import llvm.LLVMValueRef

@OnlyOn(NativeCompileTarget::class)
@OptIn(ExperimentalForeignApi::class)
@ExtensionId("example_native_intrinsics_extension")
internal class ExampleNativeIntrinsicsExtension : NativeIntrinsicsExtension {
    companion object {
        private const val annotationName = "dev.karmakrafts.example.CustomIntrinsic"
    }

    override fun shouldProcess(call: IrCall, backend: LateNativeBackend): Boolean {
        return call.hasTargetAnnotation(annotationName)
    }

    override fun NativeCodeGenerator.process( // @formatter:off
        call: IrCall,
        args: List<LLVMValueRef>
    ): LLVMValueRef { // @formatter:on
        backend.logger.info("We are processing an intrinsic call: ${call.target.owner?.qualifiedName}")
        backend.logger.info("Function builder at 0x${functionBuilder.toLong().toHexString()}")
        return 44.llvm
    }
}