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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import dev.karmakrafts.kcml.api.ir.element.IrExpression as KcmlIrExpression

internal class K2IrExpressionTransformer(
    private val builtIns: IrBuiltIns, private val transform: (KcmlIrExpression) -> KcmlIrExpression
) : IrElementTransformerVoid() {
    override fun visitExpression(expression: IrExpression): IrExpression {
        val visited = super.visitExpression(expression)
        return requireNotNull(transform(visited.asKcmlIrElement(builtIns) as KcmlIrExpression).asK2IrElement() as? IrExpression) {
            "Expected a K2 IR expression replacement"
        }
    }
}