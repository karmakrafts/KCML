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

import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrElementBase
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.visitors.IrVisitor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2IrStatementTest {
    @Test
    fun wrapsUnspecializedStatementInBlockChildren() {
        withIr("fun sample() {}") {
            // Ordinary compiler statements are expressions or declarations and dispatch to more specific wrappers.
            val statement = object : IrElementBase(), IrStatement {
                override var startOffset: Int = 0
                override var endOffset: Int = 3
                override var attributeOwnerId: IrElement = this

                override fun <R, D> accept(visitor: IrVisitor<R, D>, data: D): R = visitor.visitElement(this, data)
            }
            val wrapped = statement.wrap<K2IrStatement<*>>()
            val block = factory.createBlockBody(listOf(wrapped))

            assertEquals(0, wrapped.startOffset)
            assertEquals(3, wrapped.endOffset)
            assertTrue(wrapped.children.isEmpty())
            assertEquals(listOf(wrapped), block.children)
            assertSame(statement, block.children.single().asK2IrElement())
        }
    }
}