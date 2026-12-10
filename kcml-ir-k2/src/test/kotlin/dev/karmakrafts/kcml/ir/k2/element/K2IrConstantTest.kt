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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class K2IrConstantTest {
    @Test
    fun exposesLiteralValuesAndTypes() {
        withIr(
            """
            val answer = 42
            val absent: String? = null
        """.trimIndent()
        ) {
            val answer = assertNotNull(property("answer").backingField?.initializer).expression.wrap<K2IrConstant>()
            val absent = assertNotNull(property("absent").backingField?.initializer).expression.wrap<K2IrConstant>()

            assertEquals(42, answer.value)
            assertEquals(builtIns.intType, answer.type.asK2IrType())
            assertNull(absent.value)
            assertTrue(absent.type.isNullable)
            assertTrue(answer.children.isEmpty())
            assertTrue(absent.children.isEmpty())
        }
    }
}