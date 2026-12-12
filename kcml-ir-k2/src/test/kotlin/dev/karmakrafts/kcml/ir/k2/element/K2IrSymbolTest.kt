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

import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFileSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrSymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import dev.karmakrafts.kcml.ir.k2.symbol.asKcmlIrSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.symbols.impl.IrClassSymbolImpl
import org.jetbrains.kotlin.ir.symbols.impl.IrSimpleFunctionSymbolImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrSymbolTest {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun wrapsBoundAndUnboundSymbolsByIdentity() = withIr("fun sample() = Unit") {
        val declaration = function("sample")
        val raw = declaration.symbol
        val symbol: IrFunctionSymbol = raw.asKcmlIrSymbol(builtIns)
        val sameSymbol = raw.asKcmlIrSymbol(builtIns)
        val unbound = IrSimpleFunctionSymbolImpl()
        val wrappedUnbound: IrFunctionSymbol = unbound.asKcmlIrSymbol(builtIns)
        val unboundClass: IrClassSymbol = IrClassSymbolImpl().asKcmlIrSymbol(builtIns)
        val fileSymbol: IrFileSymbol = file.symbol.asKcmlIrSymbol(builtIns)

        assertSame(raw, symbol.asK2IrSymbol())
        val owner: IrFunction? = symbol.owner
        assertEquals<IrFunction?>(declaration.wrap<K2IrFunction<*>>(), owner)
        assertEquals(symbol, owner?.symbol)
        assertEquals(sameSymbol, symbol)
        assertEquals(sameSymbol.hashCode(), symbol.hashCode())
        assertNotEquals(symbol, wrappedUnbound)
        assertSame(unbound, wrappedUnbound.asK2IrSymbol())
        assertNull(wrappedUnbound.owner)
        assertNull(unboundClass.owner)
        assertEquals(file.wrap<K2IrFile>(), fileSymbol.owner)
    }

    @Test
    fun rejectsSymbolsFromAnotherProvider() {
        val foreign = object : IrSymbol {
            override val owner: IrElement? = null
        }
        assertFailsWith<IllegalArgumentException> { foreign.asK2IrSymbol() }
    }
}