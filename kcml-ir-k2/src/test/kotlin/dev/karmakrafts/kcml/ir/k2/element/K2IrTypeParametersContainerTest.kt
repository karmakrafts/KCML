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

import org.jetbrains.kotlin.ir.declarations.IrTypeParameter
import org.jetbrains.kotlin.ir.declarations.IrTypeParametersContainer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class K2IrTypeParametersContainerTest {
    @Test
    fun fallbackContainerWrapsTypeParametersInDeclarationOrder() = withIr("fun <T, U : T> sample() = Unit") {
        val declaration = function("sample")
        // The function itself dispatches to K2IrFunction. Expose only the compiler's container interface.
        val raw = object : IrTypeParametersContainer by declaration {}
        val wrapper = raw.wrap<K2IrTypeParametersContainer<*>>()

        assertEquals(listOf("T", "U"), wrapper.typeParameters.map { it.name })
        assertEquals(raw.typeParameters, wrapper.typeParameters.map { it.asK2IrElement() })
        assertEquals(wrapper.typeParameters.first(), wrapper.typeParameters.last().upperBounds.single().typeParameter)
        val empty = object : IrTypeParametersContainer by declaration {
            override var typeParameters = emptyList<IrTypeParameter>()
        }
        assertTrue(empty.wrap<K2IrTypeParametersContainer<*>>().typeParameters.isEmpty())
    }
}