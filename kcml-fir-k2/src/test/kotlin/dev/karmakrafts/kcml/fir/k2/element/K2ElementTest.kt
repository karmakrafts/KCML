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

import dev.karmakrafts.kcml.api.fir.element.FirElement
import dev.karmakrafts.kcml.api.fir.element.FirExpression
import org.jetbrains.kotlin.fir.expressions.builder.buildBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2ElementTest {
    @Test
    fun wrapsDirectChildrenInVisitorOrderWithoutCopying() {
        val grandchild = buildBlock {}
        val first = buildBlock { statements += grandchild }
        val second = buildBlock {}
        val block = buildBlock { statements += listOf(first, second) }
        val element = assertIs<FirExpression>(block.asKcmlFirElement())

        assertSame(block, element.asK2FirElement())
        assertEquals(listOf(first, second), element.children.map { it.asK2FirElement() })
        assertSame(grandchild, element.children.first().children.single().asK2FirElement())
        assertEquals(element, block.asKcmlFirElement())
        assertEquals(element.hashCode(), block.asKcmlFirElement().hashCode())
        assertNotEquals(first.asKcmlFirElement(), second.asKcmlFirElement())
        assertNull(element.sourceStartOffset)
        assertNull(element.sourceEndOffset)
    }

    @Test
    fun rejectsElementsFromOtherProviders() {
        val element = object : FirElement {
            override val sourceStartOffset: Int? = null
            override val sourceEndOffset: Int? = null
            override val children: List<FirElement> = emptyList()
        }
        assertFailsWith<IllegalArgumentException> { element.asK2FirElement() }
    }
}