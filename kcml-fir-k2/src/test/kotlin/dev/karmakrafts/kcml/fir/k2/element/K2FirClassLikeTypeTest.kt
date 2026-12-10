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

import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeConflictingProjection
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2FirClassLikeTypeTest {
    @Test
    fun changesOuterNullabilityWithoutChangingTypeArguments() {
        val nativeParameter = ConeTypeParameterType(FirTypeParameterSymbol().toLookupTag(), isMarkedNullable = true)
        val parameter = nativeParameter.asKcmlFirType()
        val nativeMap = StandardClassIds.Map.constructClassLikeType(
            arrayOf(ConeStarProjection, ConeKotlinTypeProjectionOut(nativeParameter))
        )
        val map = assertIs<K2FirClassLikeType>(nativeMap.asKcmlFirType())
        assertSame(nativeMap, map.asK2FirType())

        val nullableMap = map.nullable()
        assertTrue(nullableMap.isMarkedNullable)
        assertEquals(listOf(FirTypeProjection.Star, FirTypeProjection.Out(parameter)), nullableMap.typeArguments)
        assertEquals(nullableMap, nullableMap.nullable())
        assertEquals(map, nullableMap.nonnull())
    }

    @Test
    fun createsGenericArraysAndPreservesElementNullability() {
        val nullableInt = StandardClassIds.Int.constructClassLikeType(isMarkedNullable = true).asKcmlFirType()
        val array = nullableInt.arrayType()
        assertTrue(array.isArray)
        assertEquals(FirClassId("kotlin", "Array"), assertIs<K2FirClassLikeType>(array).classId)
        assertFalse(array.isMarkedNullable)
        assertEquals(nullableInt, array.elementType())
        val nullableArray = array.nullable()
        assertSame(nullableArray, nullableArray.arrayType())
        assertEquals(nullableArray, nullableArray.array().elementType())
        assertFalse(nullableInt.isArray)
        assertNull(nullableInt.elementType())
    }

    @Test
    fun interpretsStarAndExplicitArrayProjections() {
        val text = StandardClassIds.String.constructClassLikeType().asKcmlFirType()
        val starred = text.array().nullable().starProjected()
        assertTrue(starred.isStarProjected)
        assertTrue(starred.isMarkedNullable)
        assertSame(starred, starred.starProjected())
        val nullableAny = StandardClassIds.Any.constructClassLikeType(isMarkedNullable = true).asKcmlFirType()
        assertEquals(nullableAny, starred.elementType())

        val projection = FirTypeProjection.Out(text)
        val projected = starred.withTypeArguments(listOf(projection))
        assertEquals(text, projected.elementType())
        assertEquals(listOf(projection), projected.typeArguments)
        assertTrue(projected.isMarkedNullable)
        assertFalse(projected.isStarProjected)
        assertFailsWith<IllegalArgumentException> { projected.withTypeArguments(emptyList()) }
        assertFailsWith<IllegalArgumentException> { projected.withTypeArguments(listOf(text, text)) }
        assertEquals(text, text.withTypeArguments(emptyList()))
    }

    @Test
    fun recognizesNullableSpecializedArrays() {
        val arrays = mapOf(
            StandardClassIds.primitiveArrayTypeByElementType.getValue(StandardClassIds.Int) to StandardClassIds.Int,
            StandardClassIds.unsignedArrayTypeByElementType.getValue(StandardClassIds.UInt) to StandardClassIds.UInt
        )
        for ((arrayId, elementId) in arrays) {
            val array = arrayId.constructClassLikeType(isMarkedNullable = true).asKcmlFirType()
            assertTrue(array.isArray)
            assertSame(array, array.arrayType())
            assertEquals(elementId.constructClassLikeType().asKcmlFirType(), array.elementType())
        }
    }

    @Test
    fun roundTripsConflictingTypeProjections() {
        val text = StandardClassIds.String.constructClassLikeType()
        val projection = ConeKotlinTypeConflictingProjection(text)
        val wrapped = FirTypeProjection.Conflicting(text.asKcmlFirType())
        val array = StandardClassIds.Array.constructClassLikeType(arrayOf(projection)).asKcmlFirType()
        assertEquals(wrapped, array.typeArguments.single())
        val restored = array.starProjected().withTypeArguments(listOf(wrapped)).asK2FirType()
        assertEquals(projection, restored.typeArguments.single())
    }
}