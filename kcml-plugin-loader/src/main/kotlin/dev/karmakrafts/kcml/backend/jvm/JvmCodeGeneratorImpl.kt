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

package dev.karmakrafts.kcml.backend.jvm

import dev.karmakrafts.kcml.api.backend.jvm.JvmCodeGenerator
import dev.karmakrafts.kcml.api.backend.jvm.LateJvmBackend
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import org.jetbrains.kotlin.backend.jvm.codegen.BlockInfo
import org.jetbrains.kotlin.backend.jvm.codegen.ExpressionCodegen
import org.jetbrains.kotlin.backend.jvm.codegen.MaterialValue
import org.jetbrains.kotlin.backend.jvm.codegen.PromisedValue
import org.jetbrains.kotlin.ir.expressions.IrExpression as K2Expression
import org.jetbrains.org.objectweb.asm.Type
import org.jetbrains.org.objectweb.asm.commons.InstructionAdapter

@OnlyOn(JvmCompileTarget::class)
internal class JvmCodeGeneratorImpl(
    override val backend: LateJvmBackend, private val context: ExpressionCodegen, private val blockInfo: BlockInfo
) : JvmCodeGenerator {
    override val instructionAdapter: InstructionAdapter
        get() = context.mv

    override fun generateExpression(expression: IrExpression): PromisedValue =
        (expression.asK2IrElement() as K2Expression).accept(context, blockInfo)

    override fun materialize(value: PromisedValue, jvmType: Type, irType: IrType, boxed: Boolean) {
        value.materializeAt(jvmType, requireNotNull(irType.asK2IrType()) { "Expected a K2-backed IR type" }, boxed)
    }

    override fun materialValue(jvmType: Type, irType: IrType): PromisedValue =
        MaterialValue(context, jvmType, requireNotNull(irType.asK2IrType()) { "Expected a K2-backed IR type" })
}