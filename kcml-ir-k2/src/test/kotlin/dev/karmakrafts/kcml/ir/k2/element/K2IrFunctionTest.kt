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

import dev.karmakrafts.kcml.api.ir.IrParameterKind
import org.jetbrains.kotlin.ir.expressions.IrBody
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrFunctionTest {
    @Test
    fun exposesReceiverBeforeValueParameterAndWritesBodyAndReturnType() = withIr(
        "fun String.shift(amount: Int): Int = length + amount"
    ) {
        val native = function("shift")
        val wrapped = native.wrap<K2IrFunction>()
        assertEquals("shift", wrapped.name)
        assertEquals(native.parameters, wrapped.parameters.map { it.asK2IrElement() })
        assertEquals(
            listOf(IrParameterKind.EXTENSION_RECEIVER, IrParameterKind.REGULAR),
            wrapped.parameters.map { it.kind })
        assertEquals("amount", wrapped.parameters.last().name)

        val originalBody = assertNotNull(native.body)
        val originalType = native.returnType
        assertSame(originalBody, wrapped.body?.asK2IrElement())
        assertSame(originalType, wrapped.returnType.asK2IrType())

        val replacement = factory.createBlockBody(emptyList())
        val replacementType = builtIns.unitType
        try {
            wrapped.returnType = replacementType.asKcmlIrType(builtIns)
            wrapped.body = replacement
            assertSame(replacementType, native.returnType)
            assertSame(replacement.requireK2IrElement<IrBody>(), native.body)

            wrapped.body = null
            assertNull(native.body)
            assertNull(wrapped.body)
        }
        finally {
            native.body = originalBody
            native.returnType = originalType
        }
    }
}