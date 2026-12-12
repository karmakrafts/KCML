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

import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol

import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2IrClassTest {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun exposesClassTypeAndMembersAndWritesSuperTypes() = withIr(
        """
        interface Marker
        class Box<T>(val item: T) : Marker
        """.trimIndent()
    ) {
        val native = klass("Box")
        val wrapped = native.wrap<K2IrClass>()
        assertEquals("Box", wrapped.name)
        assertSame(native.symbol, wrapped.defaultType.classifier?.asK2IrSymbol())
        assertSame(native.typeParameters.single(), wrapped.typeParameters.single().asK2IrElement())
        assertEquals(native.declarations, wrapped.declarations.map { it.asK2IrElement() })

        val original = native.superTypes
        assertEquals(original, wrapped.superTypes.map { it.asK2IrType() })
        val marker = klass("Marker").symbol
        assertTrue(wrapped.superTypes.any { it.classifier?.asK2IrSymbol() === marker })
        val replacement = builtIns.anyType
        try {
            wrapped.superTypes = listOf(replacement.asKcmlIrType(builtIns))
            assertSame(replacement, native.superTypes.single())
        }
        finally {
            native.superTypes = original
        }
    }
}