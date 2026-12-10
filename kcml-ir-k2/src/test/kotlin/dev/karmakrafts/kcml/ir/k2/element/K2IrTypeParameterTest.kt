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

import dev.karmakrafts.kcml.api.ir.element.IrVariance
import org.jetbrains.kotlin.ir.types.classOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class K2IrTypeParameterTest {
    @Test
    fun exposesVarianceIndexReificationAndMutableUpperBounds() = withIr(
        """
        class Sink<in T : CharSequence>
        inline fun <T, reified U> sample(value: U) = value
        """.trimIndent()
    ) {
        val raw = klass("Sink").typeParameters.single()
        val parameter = raw.wrap<K2IrTypeParameter>()
        val reified = function("sample").typeParameters[1].wrap<K2IrTypeParameter>()
        val original = parameter.upperBounds

        assertEquals(0, parameter.index)
        assertEquals(1, reified.index)
        assertEquals(IrVariance.IN, parameter.variance)
        assertEquals(IrVariance.INVARIANT, reified.variance)
        assertFalse(parameter.isReified)
        assertTrue(reified.isReified)
        assertEquals(parameter.symbol, parameter.defaultType.classifier)
        assertEquals(builtIns.charSequenceClass, original.single().asK2IrType().classOrNull)
        try {
            parameter.upperBounds = listOf(builtIns.anyNType.asKcmlIrType(builtIns))
            assertEquals(listOf(builtIns.anyNType), raw.superTypes)
        }
        finally {
            parameter.upperBounds = original
        }
    }
}