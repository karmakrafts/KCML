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

import dev.karmakrafts.kcml.api.ir.IrBuiltinType
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrTypeArgument
import dev.karmakrafts.kcml.api.ir.element.IrVariance
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.types.impl.IrStarProjectionImpl
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.types.typeWithArguments
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2IrTypeTest {
    @Test
    fun preservesArrayAndNullabilitySemanticsAcrossTypeSources() = withIr("fun sample(): Int = 0") {
        val returnType = function("sample").wrap<K2IrFunction>().returnType
        val constantType = factory.createConstant(0).type
        with(builtIns) {
            assertEquals(anyNType, factory.builtinType(IrBuiltinType.ANY).nullable().asK2IrType())
            assertEquals(nothingNType, factory.builtinType(IrBuiltinType.NOTHING).nullable().asK2IrType())
            for (type in listOf(factory.builtinType(IrBuiltinType.INT), returnType, constantType)) {
                val nullable = type.nullable()
                assertFalse(type.isNullable)
                assertFalse(type.isArray)
                assertFalse(type.isStarProjected)
                assertSame(type, type.starProjected())
                assertNull(type.elementType())
                assertTrue(nullable.isNullable)
                assertEquals(type.classifier, nullable.classifier)
                assertEquals(nullable, nullable.nullable())
                assertEquals(intType.makeNullable(), nullable.asK2IrType())

                val array = nullable.array()
                val expected = arrayClass.typeWith(intType.makeNullable())
                assertFalse(array.isNullable)
                assertTrue(array.isArray)
                assertEquals(nullable, array.elementType())
                assertEquals(type.array(), type.arrayType())
                assertSame(array, array.arrayType())
                assertEquals(expected, array.asK2IrType())
                val nullableArray = array.nullable()
                assertTrue(nullableArray.isArray)
                assertTrue(nullableArray.isNullable)
                assertSame(nullableArray, nullableArray.arrayType())
                assertEquals(nullable, nullableArray.elementType())
                assertEquals(expected.makeNullable(), nullableArray.asK2IrType())
                assertEquals(arrayClass.typeWith(expected), array.array().asK2IrType())
                assertEquals(array, array.array().elementType())
                assertEquals(arrayClass.typeWith(intType), type.array().asK2IrType())
            }
            val primitiveArray = intArray.defaultType.makeNullable().asKcmlIrType(this)
            assertTrue(primitiveArray.isArray)
            assertFalse(primitiveArray.isStarProjected)
            assertSame(primitiveArray, primitiveArray.starProjected())
            assertSame(primitiveArray, primitiveArray.arrayType())
            assertEquals(intType, primitiveArray.elementType()?.asK2IrType())
            val starArray = arrayClass.typeWithArguments(listOf(IrStarProjectionImpl)).asKcmlIrType(this)
            assertTrue(starArray.isArray)
            assertTrue(starArray.isStarProjected)
            assertSame(starArray, starArray.starProjected())
            assertEquals(anyNType, starArray.elementType()?.asK2IrType())
            val typedArray = factory.builtinType(IrBuiltinType.INT).array()
            assertFalse(typedArray.isStarProjected)
            assertEquals(starArray, typedArray.starProjected())
            assertFalse(starArray.array().isStarProjected)
            assertEquals(starArray, starArray.array().elementType())
        }
    }

    @Test
    fun preservesNativeEqualityAndRejectsForeignTypes() = withIr("fun sample() = 1") {
        val raw = function("sample").returnType
        val type = raw.asKcmlIrType(builtIns)
        val sameType = builtIns.intType.asKcmlIrType(builtIns)

        assertSame(raw, type.asK2IrType())
        assertEquals(sameType, type)
        assertEquals(sameType.hashCode(), type.hashCode())
        assertEquals(raw.makeNullable(), type.nullable().asK2IrType())
        assertNotEquals(type, type.nullable())
        val foreign = object : IrType by type {}
        assertFailsWith<IllegalArgumentException> { foreign.asK2IrType() }
    }

    @Test
    fun substitutesNestedNullableProjectionsWithoutChangingOriginal() =
        withIr("fun <T> sample(input: Array<out T?>) = input") {
            val function = function("sample").wrap<K2IrFunction>()
            val parameter = function.typeParameters.single()
            val original = function.parameters.single().type
            val string = builtIns.stringType.asKcmlIrType(builtIns)
            val substituted = original.substitute(mapOf(parameter to string))

            assertSame(original, original.substitute(emptyMap()))
            assertTrue(substituted.isArray)
            assertFalse(substituted.isNullable)
            assertEquals(
                listOf(IrTypeArgument.Projection(string.nullable(), IrVariance.OUT)),
                substituted.typeArguments
            )
            assertEquals(
                listOf(IrTypeArgument.Projection(parameter.defaultType.nullable(), IrVariance.OUT)),
                original.typeArguments
            )
            val starred = substituted.starProjected()
            assertTrue(starred.isStarProjected)
            assertEquals(listOf(IrTypeArgument.Star), starred.typeArguments)
            assertEquals(builtIns.anyNType, starred.elementType()?.asK2IrType())
            assertSame(starred, starred.starProjected())
            assertFailsWith<IllegalArgumentException> { original.withTypeArguments(emptyList()) }
        }
}