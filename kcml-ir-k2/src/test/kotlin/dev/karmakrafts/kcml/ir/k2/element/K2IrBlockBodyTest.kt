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

import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2IrBlockBodyTest {
    @Test
    fun exposesStatementsAndChildrenInExecutionOrder() {
        withIr(
            """
            fun sample(): Int {
                val local = 17
                return local
            }
        """.trimIndent()
        ) {
            val body = assertIs<IrBlockBody>(function("sample").body)
            val wrapped = body.wrap<K2IrBlockBody>()
            val statements = listOf(
                body.statements[0].wrap<K2IrValueDeclaration<*>>(), body.statements[1].wrap<K2IrExpression<*>>()
            )
            assertEquals(statements, wrapped.statements)
            assertEquals(statements, wrapped.children)

            val detached = factory.createBlockBody(wrapped.statements).asK2IrElement().wrap<K2IrBlockBody>()
            detached.statements = statements.reversed()
            assertEquals(statements.reversed(), detached.children)
            assertSame(body.statements[1], detached.delegate.statements[0])
            assertSame(body.statements[0], detached.delegate.statements[1])
            assertEquals(statements, wrapped.statements)
        }
    }
}