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

package dev.karmakrafts.kcml.ir.k2.element

import dev.karmakrafts.kcml.api.ir.IrBuiltinType
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrReturn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class K2IrExpressionTest {
    @Test
    fun exposesReturnTypeAndValueChildThroughExpressionFallback() {
        withIr("fun sample(): Int { return 17 }") {
            val body = assertIs<IrBlockBody>(function("sample").body)
            val expression = assertIs<IrReturn>(body.statements.single())
            val wrapped = expression.wrap<K2IrExpression<*>>()
            val value = expression.value.wrap<K2IrConstant>()
            val originalType = wrapped.type
            assertEquals(builtIns.nothingType, originalType.asK2IrType())
            assertEquals(listOf(value), wrapped.children)

            try {
                wrapped.type = factory.builtinType(IrBuiltinType.UNIT)
                assertEquals(builtIns.unitType, expression.type)
                assertEquals(listOf(value), wrapped.children)
            }
            finally {
                wrapped.type = originalType
            }
        }
    }
}