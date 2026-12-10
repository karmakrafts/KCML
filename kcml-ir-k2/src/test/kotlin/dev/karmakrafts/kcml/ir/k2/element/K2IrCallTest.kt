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

import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrReturn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrCallTest {
    @Test
    fun preservesArgumentSlotsIncludingOmittedDefaults() {
        withIr(
            """
            fun add(first: Int, second: Int = 2): Int = first + second
            fun sample(): Int { return add(7) }
        """.trimIndent()
        ) {
            val body = assertIs<IrBlockBody>(function("sample").body)
            val call = assertIs<IrCall>(assertIs<IrReturn>(body.statements.single()).value)
            val wrapped = call.wrap<K2IrCall>()
            val explicit = assertNotNull(call.arguments[0]).wrap<K2IrConstant>()
            assertEquals(7, explicit.value)
            assertSame(function("add").symbol, wrapped.target.asK2IrSymbol())
            assertEquals(listOf(explicit, null), wrapped.arguments)
            assertEquals(listOf(explicit), wrapped.children)

            val arguments = wrapped.arguments
            val replacement = factory.createConstant(9)
            try {
                assertFailsWith<IllegalArgumentException> { wrapped.arguments = listOf(replacement) }
                assertEquals(arguments, wrapped.arguments)
                wrapped.arguments = listOf(replacement, null)
                assertSame(replacement.requireK2IrElement<IrExpression>(), call.arguments[0])
                assertNull(call.arguments[1])
                assertEquals(listOf(replacement), wrapped.children)
            }
            finally {
                wrapped.arguments = arguments
            }
        }
    }
}