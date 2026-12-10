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
import kotlin.test.assertSame

class K2IrExpressionBodyTest {
    @Test
    fun exposesReplacementExpressionAsItsOnlyChild() {
        withIr("val sample: Int = 17") {
            val body = assertNotNull(property("sample").backingField?.initializer)
            val wrapped = body.wrap<K2IrExpressionBody>()
            val original = body.expression.wrap<K2IrConstant>()
            assertEquals(original, wrapped.expression)
            assertEquals(listOf(original), wrapped.children)

            val replacement = factory.createConstant(29)
            try {
                wrapped.expression = replacement
                assertSame(replacement.asK2IrElement(), body.expression)
                assertEquals(replacement, wrapped.expression)
                assertEquals(listOf(replacement), wrapped.children)
            }
            finally {
                wrapped.expression = original
            }
        }
    }
}