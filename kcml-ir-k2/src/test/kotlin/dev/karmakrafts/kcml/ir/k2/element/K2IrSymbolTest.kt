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

import dev.karmakrafts.kcml.api.ir.element.IrDeclaration
import dev.karmakrafts.kcml.api.ir.element.IrSymbol
import org.jetbrains.kotlin.ir.symbols.impl.IrSimpleFunctionSymbolImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrSymbolTest {
    @Test
    fun wrapsBoundAndUnboundSymbolsByIdentity() = withIr("fun sample() = Unit") {
        val declaration = function("sample")
        val raw = declaration.symbol
        val symbol = raw.asKcmlIrSymbol(builtIns)
        val sameSymbol = raw.asKcmlIrSymbol(builtIns)
        val unbound = IrSimpleFunctionSymbolImpl()
        val wrappedUnbound = unbound.asKcmlIrSymbol(builtIns)

        assertSame(raw, symbol.asK2IrSymbol())
        assertEquals<IrDeclaration?>(declaration.wrap<K2IrFunction>(), symbol.owner)
        assertEquals(sameSymbol, symbol)
        assertEquals(sameSymbol.hashCode(), symbol.hashCode())
        assertNotEquals(symbol, wrappedUnbound)
        assertSame(unbound, wrappedUnbound.asK2IrSymbol())
        assertNull(wrappedUnbound.owner)
        assertNull(file.symbol.asKcmlIrSymbol(builtIns).owner)
    }

    @Test
    fun rejectsSymbolsFromAnotherProvider() {
        val foreign = object : IrSymbol {
            override val owner: IrDeclaration? = null
        }
        assertFailsWith<IllegalArgumentException> { foreign.asK2IrSymbol() }
    }
}