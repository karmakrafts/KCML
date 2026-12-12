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

import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol

import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirTypeParameterTypeTest {
    @Test
    fun preservesTheParameterSymbolWhenChangingNullability() {
        val symbol = FirTypeParameterSymbol()
        val nativeParameter = ConeTypeParameterType(symbol.toLookupTag(), isMarkedNullable = true)
        val parameter = assertIs<K2FirTypeParameterType>(nativeParameter.asKcmlFirType())
        assertSame(nativeParameter, parameter.asK2FirType())

        val nonnullParameter = assertIs<K2FirTypeParameterType>(parameter.nonnull())
        assertFalse(nonnullParameter.isMarkedNullable)
        assertSame(symbol, nonnullParameter.symbol.asK2FirSymbol())
        assertEquals(parameter, nonnullParameter.nullable())
    }
}