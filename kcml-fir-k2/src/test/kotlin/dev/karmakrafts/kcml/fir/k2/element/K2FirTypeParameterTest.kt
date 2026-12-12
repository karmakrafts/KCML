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

import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.builder.buildTypeParameter
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.builder.buildResolvedTypeRef
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.impl.FirImplicitTypeRefImplWithoutSource
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirTypeParameterTest {
    @Test
    fun wrapsTypeParametersAndPreservesBoundOrder() {
        val owner = createElementTestFactory().createTopLevelClass("sample", "Owner")
        val nativeClass = assertIs<FirRegularClass>(owner.asK2FirElement())
        val resolved = buildResolvedTypeRef { coneType = StandardClassIds.CharSequence.constructClassLikeType() }
        val unresolved = FirImplicitTypeRefImplWithoutSource
        val parameter = buildTypeParameter {
            name = Name.identifier("T")
            symbol = FirTypeParameterSymbol()
            containingDeclarationSymbol = nativeClass.symbol
            moduleData = nativeClass.moduleData
            origin = nativeClass.origin
            variance = Variance.INVARIANT
            isReified = false
            bounds += listOf(resolved, unresolved)
        }

        val wrapped = assertIs<K2FirTypeParameter>(parameter.asKcmlFirElement())
        assertSame(parameter, wrapped.asK2FirElement())
        assertSame(parameter.symbol, wrapped.symbol.asK2FirSymbol())
        assertEquals("T", wrapped.name)
        assertEquals(listOf(resolved, unresolved), wrapped.bounds.map { it.asK2FirElement() })
        assertEquals(listOf(resolved.asKcmlFirElement(), unresolved.asKcmlFirElement()), wrapped.bounds)
    }
}