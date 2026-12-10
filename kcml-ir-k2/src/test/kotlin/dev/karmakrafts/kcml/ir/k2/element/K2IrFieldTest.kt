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

import org.jetbrains.kotlin.ir.expressions.IrExpression
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2IrFieldTest {
    @Test
    fun readsAndReplacesBackingFieldTypeAndInitializer() = withIr("val answer: Int = 42") {
        val field = assertNotNull(property("answer").backingField)
        val wrapped = field.wrap<K2IrField>()
        val originalType = field.type
        val originalInitializer = assertNotNull(field.initializer)
        assertSame(originalType, wrapped.type.asK2IrType())
        assertSame(originalInitializer.expression, wrapped.initializer?.asK2IrElement())

        val replacement = factory.createConstant("replacement")
        val replacementType = builtIns.stringType
        try {
            wrapped.type = replacementType.asKcmlIrType(builtIns)
            wrapped.initializer = replacement
            assertSame(replacementType, field.type)
            assertSame(replacement.requireK2IrElement<IrExpression>(), field.initializer?.expression)

            wrapped.initializer = null
            assertNull(field.initializer)
            assertNull(wrapped.initializer)
        }
        finally {
            field.initializer = originalInitializer
            field.type = originalType
        }
    }
}