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

import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeDefinitelyNotNullType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirDefinitelyNotNullTypeTest {
    @Test
    fun preservesDefinitelyNonNullTypes() {
        val parameter = ConeTypeParameterType(FirTypeParameterSymbol().toLookupTag(), isMarkedNullable = false)
        val nonNull = ConeDefinitelyNotNullType(parameter)
        val wrapped = assertIs<K2FirDefinitelyNotNullType>(nonNull.asKcmlFirType())
        assertSame(parameter, wrapped.original.asK2FirType())
        assertFalse(wrapped.isMarkedNullable)
        assertSame(nonNull, wrapped.asK2FirType())
        assertEquals(wrapped.original.nullable(), wrapped.nullable())
        assertEquals(wrapped, wrapped.nonnull())
    }
}