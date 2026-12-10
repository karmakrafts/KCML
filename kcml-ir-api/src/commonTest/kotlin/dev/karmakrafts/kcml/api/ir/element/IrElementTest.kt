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

package dev.karmakrafts.kcml.api.ir.element

import dev.karmakrafts.kcml.api.ir.IrReducer
import kotlin.test.Test
import kotlin.test.assertEquals

class IrElementTest {
    private open class Node(override val children: List<IrElement> = emptyList()) : IrElement {
        override val startOffset: Int? = null
        override val endOffset: Int? = null
    }

    private class Statement(vararg children: IrElement) : Node(children.toList()), IrStatement

    @Test
    fun visitsOnlyDescendantsInPreOrder() {
        val leaf = Node()
        val branch = Node(listOf(leaf))
        val sibling = Node()
        val root = Node(listOf(branch, sibling))
        assertEquals(listOf(branch, leaf, sibling), root.descendants().toList())
        assertEquals(emptyList(), leaf.descendants().toList())
    }

    @Test
    fun traversesDeepTreesWithoutRecursion() {
        val depth = 10_000
        val root = (1..depth).fold(Node()) { child, _ -> Node(listOf(child)) }
        assertEquals(depth, root.descendants().count())
    }

    @Test
    fun reducesInPreOrderUsingTypedHooks() {
        val reducer = object : IrReducer<String> {
            override fun visitElement(element: IrElement): String = "element"

            override fun visitStatement(element: IrStatement): String = "statement"

            override fun aggregate(left: String, right: String): String = "($left, $right)"
        }
        val root = Statement(Statement(Node()), Statement())
        assertEquals("statement", reducer.visit(root))
        assertEquals("(((statement, statement), element), statement)", reducer.reduce(root))
        assertEquals("element", reducer.reduce(Node()))
    }
}