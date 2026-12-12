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

import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class K2IrDeclarationTest {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun exposesEnumEntryNameOriginParentAndSymbolOwner() = withIr("enum class State { READY }") {
        val owner = klass("State")
        val entry = owner.declarations.filterIsInstance<IrEnumEntry>().single()
        val wrapped = entry.wrap<K2IrEnumEntry>()

        assertEquals("READY", wrapped.name)
        assertEquals(entry.origin.toString(), wrapped.origin)
        assertSame(owner, wrapped.parent?.asK2IrElement())
        assertSame(entry.symbol, wrapped.symbol.asK2IrSymbol())
        assertEquals(wrapped, wrapped.symbol.owner)
    }
}