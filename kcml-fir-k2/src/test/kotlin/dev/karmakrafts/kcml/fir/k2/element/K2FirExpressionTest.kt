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

package dev.karmakrafts.kcml.fir.k2.element

import org.jetbrains.kotlin.fir.expressions.builder.buildBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirExpressionTest {
    @Test
    fun wrapsDirectChildrenInVisitorOrderWithoutCopying() {
        val grandchild = buildBlock {}
        val first = buildBlock { statements += grandchild }
        val second = buildBlock {}
        val block = buildBlock { statements += listOf(first, second) }
        val wrapped = assertIs<K2FirExpression<*>>(block.asKcmlFirElement())

        assertSame(block, wrapped.asK2FirElement())
        assertEquals(listOf(first, second), wrapped.children.map { it.asK2FirElement() })
        assertSame(grandchild, wrapped.children.first().children.single().asK2FirElement())
    }
}