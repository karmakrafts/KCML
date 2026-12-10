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

import dev.karmakrafts.kcml.api.ir.IrParameterKind
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(UnsafeDuringIrConstructionAPI::class)
class K2IrValueParameterTest {
    @Test
    fun mapsReceiverKindsAndUpdatesOptionalDefaultValue() = withIr(
        "class Sample { fun String.combine(n: Int = 7) = length + n }"
    ) {
        val (dispatch, extension, regular) = klass("Sample").declarations.filterIsInstance<IrSimpleFunction>()
            .single { it.name.asString() == "combine" }.parameters
        val parameter = regular.wrap<K2IrValueParameter>()
        val original = regular.defaultValue

        assertEquals(IrParameterKind.DISPATCH_RECEIVER, dispatch.wrap<K2IrValueParameter>().kind)
        assertEquals(IrParameterKind.EXTENSION_RECEIVER, extension.wrap<K2IrValueParameter>().kind)
        assertEquals(IrParameterKind.REGULAR, parameter.kind)
        assertNull(extension.wrap<K2IrValueParameter>().defaultValue)
        assertEquals(7, assertIs<IrConstant>(parameter.defaultValue).value)
        try {
            parameter.defaultValue = null
            assertNull(regular.defaultValue)
            val replacement = factory.createConstant(42)
            parameter.defaultValue = replacement
            assertSame<IrElement?>(replacement.asK2IrElement(), regular.defaultValue?.expression)
        }
        finally {
            regular.defaultValue = original
        }
    }
}