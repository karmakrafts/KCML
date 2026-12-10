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

import dev.karmakrafts.kcml.api.ir.element.IrTypeArgument
import org.jetbrains.kotlin.ir.declarations.IrTypeAlias
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

@OptIn(UnsafeDuringIrConstructionAPI::class)
class K2IrTypeAliasTest {
    @Test
    fun readsAndWritesExpandedType() = withIr("typealias Rows<T> = List<Array<T>>") {
        val raw = file.declarations.filterIsInstance<IrTypeAlias>().single()
        val alias = raw.wrap<K2IrTypeAlias>()
        val original = alias.expandedType
        val array = assertIs<IrTypeArgument.Projection>(original.typeArguments.single()).type

        assertEquals("Rows", alias.name)
        assertEquals(alias.typeParameters.single(), array.elementType()?.typeParameter)
        assertSame(raw.expandedType, original.asK2IrType())
        try {
            alias.expandedType = original.nullable()
            assertEquals(original.nullable().asK2IrType(), raw.expandedType)
        }
        finally {
            alias.expandedType = original
        }
    }
}