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

import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionReferenceImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrMemberAccessTest {
    @Test
    fun exposesCallableTargetAndPreservesTypeArgumentSlots() {
        withIr(
            """
            fun <T> identity(value: T): T = value
            fun reference(): (Int) -> Int = ::identity
        """.trimIndent()
        ) {
            val target = function("identity")
            val expressionType = function("reference").returnType
            val reference =
                IrFunctionReferenceImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, expressionType, target.symbol, 1)
            val wrapped = reference.wrap<K2IrMemberAccess<*>>()
            val intType = IrApi.builtinTypes.intType
            assertSame(target.symbol, wrapped.target.asK2IrSymbol())
            assertEquals(listOf(null), wrapped.typeArguments)
            assertFailsWith<IllegalArgumentException> { wrapped.typeArguments = emptyList() }

            wrapped.typeArguments = listOf(intType)
            assertEquals(builtIns.intType, reference.typeArguments.single())
            assertEquals(listOf(intType), wrapped.typeArguments)
            assertSame(expressionType, reference.type)

            wrapped.typeArguments = listOf(null)
            assertNull(reference.typeArguments.single())
        }
    }
}