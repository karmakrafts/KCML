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

import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class K2IrFileTest {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun exposesSourcePathPackageAndTopLevelDeclarations() = withIr(
        """
        package example.files

        class Item
        fun create() = Item()
        """.trimIndent()
    ) {
        val wrapped = file.wrap<K2IrFile>()
        assertEquals(file.fileEntry.name, wrapped.path)
        assertEquals("example.files", wrapped.packageName)
        assertEquals(file.declarations, wrapped.declarations.map { it.asK2IrElement() })
        assertSame(klass("Item"), wrapped.declarations.single { it.name == "Item" }.asK2IrElement())
        assertSame(function("create"), wrapped.declarations.single { it.name == "create" }.asK2IrElement())
    }
}