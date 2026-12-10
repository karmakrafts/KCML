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

import dev.karmakrafts.kcml.api.ir.element.IrElement
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrReturn
import org.jetbrains.kotlin.ir.expressions.IrTry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class K2IrElementTest {
    @Test
    fun catchUsesFallbackWrapperWithOrderedChildrenAndSourceOffsets() = withIr(
        "fun recover(): Int = try { error(\"failure\") } catch (failure: Exception) { 42 }"
    ) {
        val body = assertIs<IrBlockBody>(function("recover").body)
        val raw = assertIs<IrTry>(assertIs<IrReturn>(body.statements.single()).value).catches.single()
        val element = raw.wrap<K2IrElement<*>>()

        assertEquals(raw.startOffset, element.startOffset)
        assertEquals(raw.endOffset, element.endOffset)
        assertEquals(listOf(raw.catchParameter, raw.result), element.children.map { it.asK2IrElement() })
        val sameNode = raw.asKcmlIrElement(builtIns)
        assertEquals<IrElement>(sameNode, element)
        assertEquals(sameNode.hashCode(), element.hashCode())

        val synthetic = factory.createConstant(42)
        assertNull(synthetic.startOffset)
        assertNull(synthetic.endOffset)
        assertNotEquals<IrElement>(synthetic, factory.createConstant(42))
    }

    @Test
    fun rejectsElementsFromAnotherProvider() {
        val foreign = object : IrElement {
            override val startOffset: Int? = null
            override val endOffset: Int? = null
            override val children: List<IrElement> = emptyList()
        }
        assertFailsWith<IllegalArgumentException> { foreign.asK2IrElement() }
    }
}