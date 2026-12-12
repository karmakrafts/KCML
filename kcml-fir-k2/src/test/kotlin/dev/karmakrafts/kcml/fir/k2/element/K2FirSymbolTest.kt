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

package dev.karmakrafts.kcml.fir.k2.element

import dev.karmakrafts.kcml.api.fir.element.FirDeclaration
import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirSymbol
import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol
import dev.karmakrafts.kcml.fir.k2.symbol.asKcmlFirSymbol
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2FirSymbolTest {
    @Test
    fun wrapsUnboundSymbolsByIdentityRatherThanClassId() {
        val id = ClassId.topLevel(FqName("sample.Owner"))
        val symbol = FirRegularClassSymbol(id)
        val wrapper = symbol.asKcmlFirSymbol()
        val generic: FirBasedSymbol<*> = symbol
        val sameSymbol = generic.asKcmlFirSymbol()

        assertSame(symbol, wrapper.asK2FirSymbol())
        assertIs<FirClassSymbol>(sameSymbol)
        assertNull(wrapper.owner)
        assertEquals(wrapper, sameSymbol)
        assertEquals(wrapper.hashCode(), sameSymbol.hashCode())
        assertNotEquals(wrapper, FirRegularClassSymbol(id).asKcmlFirSymbol())
    }

    @Test
    fun rejectsSymbolsFromOtherProviders() {
        val symbol = object : FirSymbol {
            override val owner: FirDeclaration? = null
        }
        assertFailsWith<IllegalArgumentException> { symbol.asK2FirSymbol() }
    }
}