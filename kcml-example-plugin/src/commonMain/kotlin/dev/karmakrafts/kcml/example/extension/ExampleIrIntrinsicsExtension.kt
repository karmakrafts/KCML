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

package dev.karmakrafts.kcml.example.extension

import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.IrIntrinsicsExtension
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation

@ExtensionId("example_ir_intrinsics_extension")
internal class ExampleIrIntrinsicsExtension : IrIntrinsicsExtension {
    companion object {
        private const val annotationName = "dev.karmakrafts.example.CustomIrIntrinsic"
    }

    override fun shouldProcess(call: IrCall, backend: IrBackend): Boolean {
        return call.hasTargetAnnotation(annotationName)
    }

    override fun process(call: IrCall, backend: IrBackend): IrExpression {
        val value = when (call.target.owner?.name) {
            "customCompileTargetName" -> backend.compileTarget.name
            "customCompileTargetAlias" -> backend.compileTarget.type.aliases.single()
            else -> 44
        }
        return IrApi.factory.createConstant(value)
    }
}