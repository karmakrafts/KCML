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

package dev.karmakrafts.kcml.fir.k2

import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.element.FirClassLikeType
import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class K2BuiltinFirTypesTest {
    private val types = K2BuiltinFirTypes()

    @Test
    fun exposesAllPrimitiveTypesAndSpecializedArrays() {
        val primitives = mapOf(
            "Boolean" to (types.booleanType to types.booleanArrayType),
            "Char" to (types.charType to types.charArrayType),
            "Byte" to (types.byteType to types.byteArrayType),
            "Short" to (types.shortType to types.shortArrayType),
            "Int" to (types.intType to types.intArrayType),
            "Long" to (types.longType to types.longArrayType),
            "Float" to (types.floatType to types.floatArrayType),
            "Double" to (types.doubleType to types.doubleArrayType),
            "UByte" to (types.uByteType to types.uByteArrayType),
            "UShort" to (types.uShortType to types.uShortArrayType),
            "UInt" to (types.uIntType to types.uIntArrayType),
            "ULong" to (types.uLongType to types.uLongArrayType)
        )
        for ((name, pair) in primitives) {
            val (type, array) = pair
            assertType(type, "kotlin", name)
            assertType(array, "kotlin", "${name}Array")
            assertEquals(type, array.elementType())
        }
    }

    @Test
    fun distinguishesNullableAndNonNullBuiltins() {
        assertType(types.anyType, "kotlin", "Any")
        assertType(types.nullableAnyType, "kotlin", "Any", nullable = true)
        assertType(types.nothingType, "kotlin", "Nothing")
        assertType(types.nullableNothingType, "kotlin", "Nothing", nullable = true)
    }

    @Test
    fun exposesStarProjectedBuiltinsWithTheirDeclaredArity() {
        assertType(types.arrayType, "kotlin", "Array", arity = 1)
        assertType(types.listType, "kotlin.collections", "List", arity = 1)
        assertType(types.mapType, "kotlin.collections", "Map", arity = 2)
        assertType(types.mapEntryType, "kotlin.collections", "Map.Entry", arity = 2)
        assertType(types.mutableMapEntryType, "kotlin.collections", "MutableMap.MutableEntry", arity = 2)
        assertType(types.kClassType, "kotlin.reflect", "KClass", arity = 1)
        assertType(types.continuationType, "kotlin.coroutines", "Continuation", arity = 1)
        assertEquals(types.nullableAnyType, types.arrayType.elementType())
        assertEquals(types.stringType.array(), types.arrayType.withTypeArguments(listOf(types.stringType)))
    }

    private fun assertType(
        type: FirType, packageName: String, relativeName: String, arity: Int = 0, nullable: Boolean = false
    ) {
        val id = FirClassId(packageName, relativeName)
        assertEquals(id, assertIs<FirClassLikeType>(type).classId)
        assertEquals(nullable, type.isMarkedNullable, "$id nullability")
        assertEquals(List(arity) { FirTypeProjection.Star }, type.typeArguments, "$id type arguments")
    }
}