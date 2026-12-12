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

import dev.karmakrafts.kcml.api.backend.BackendType.LateJvm
import dev.karmakrafts.kcml.api.backend.jvm.JvmCodeGenerator
import dev.karmakrafts.kcml.api.backend.jvm.LateJvmBackend
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.jvm.JvmIntrinsicsExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.example.target.ExampleJvmCompileTarget
import org.jetbrains.kotlin.backend.jvm.codegen.PromisedValue
import org.jetbrains.org.objectweb.asm.Type

@OnlyOn(JvmCompileTarget::class)
@ExtensionId("example_jvm_intrinsics_extension")
internal class ExampleJvmIntrinsicsExtension : JvmIntrinsicsExtension {
    companion object {
        private const val intrinsicAnnotation = "dev.karmakrafts.kcml.test.JvmIntrinsic"
        private const val initializationCountAnnotation = "dev.karmakrafts.kcml.test.JvmInitializationCount"
    }

    private var initializationCount = 0

    override fun init(backend: LateJvmBackend) {
        check(backend.type == LateJvm)
        check(IrApi.builtinTypes.intType == IrApi.factory.createConstant(0).type)
        check(backend.compileTarget is ExampleJvmCompileTarget)
        initializationCount++
    }

    override fun shouldProcess(call: IrFunctionAccess, backend: LateJvmBackend): Boolean {
        return call.hasTargetAnnotation(intrinsicAnnotation) || call.hasTargetAnnotation(initializationCountAnnotation)
    }

    override fun JvmCodeGenerator.process(call: IrFunctionAccess): PromisedValue {
        if (call.hasTargetAnnotation(initializationCountAnnotation)) {
            instructionAdapter.iconst(initializationCount)
        }
        else {
            val argument = requireNotNull(call.arguments.single())
            materialize(generateExpression(argument), Type.INT_TYPE, argument.type)
            instructionAdapter.iconst(10)
            instructionAdapter.add(Type.INT_TYPE)
        }
        return materialValue(Type.INT_TYPE, call.type)
    }
}