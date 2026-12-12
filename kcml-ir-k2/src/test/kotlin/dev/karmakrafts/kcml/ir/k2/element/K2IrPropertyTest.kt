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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrPropertyTest {
    @Test
    fun exposesAccessorsAndOnlyExistingBackingFields() = withIr(
        """
        var stored: Int = 7
        val computed: Int get() = stored + 1
        """.trimIndent()
    ) {
        val stored = property("stored")
        val wrappedStored = stored.wrap<K2IrProperty>()
        assertEquals("stored", wrappedStored.name)
        assertSame(assertNotNull(stored.getter), assertIs<K2IrFunction<*>>(wrappedStored.getter).asK2IrElement())
        assertSame(assertNotNull(stored.setter), assertIs<K2IrFunction<*>>(wrappedStored.setter).asK2IrElement())
        assertSame(assertNotNull(stored.backingField), assertIs<K2IrField>(wrappedStored.backingField).asK2IrElement())

        val computed = property("computed")
        val wrappedComputed = computed.wrap<K2IrProperty>()
        assertSame(assertNotNull(computed.getter), assertIs<K2IrFunction<*>>(wrappedComputed.getter).asK2IrElement())
        assertNull(wrappedComputed.setter)
        assertNull(wrappedComputed.backingField)
    }
}