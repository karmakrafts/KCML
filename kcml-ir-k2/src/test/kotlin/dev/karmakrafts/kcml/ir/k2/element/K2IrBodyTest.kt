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

import org.jetbrains.kotlin.ir.UNDEFINED_OFFSET
import org.jetbrains.kotlin.ir.expressions.IrSyntheticBodyKind
import org.jetbrains.kotlin.ir.expressions.impl.IrSyntheticBodyImpl
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

class K2IrBodyTest {
    @Test
    fun wrapsSyntheticBodyWithoutChildrenOrSourceOffsets() {
        withIr("enum class Direction { NORTH }") {
            val body = IrSyntheticBodyImpl(UNDEFINED_OFFSET, UNDEFINED_OFFSET, IrSyntheticBodyKind.ENUM_VALUES)
            val wrapped = body.wrap<K2IrBody<*>>()

            assertTrue(wrapped.children.isEmpty())
            assertNull(wrapped.startOffset)
            assertNull(wrapped.endOffset)
        }
    }
}