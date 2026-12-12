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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.psi.k2.element.requireK2Type
import org.jetbrains.kotlin.lexer.KtToken

import org.jetbrains.kotlin.lexer.KtTokens
import java.lang.reflect.Modifier
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class K2SyntaxTokensTest {
    private val factory = K2PsiApi().factory
    private val PsiElementType.tokenId: Int get() = (requireK2Type() as KtToken).tokenId

    @Test
    fun `ids are unique across factories and duplicate spellings`() {
        val tokens = listOf(
            factory.createToken("a"),
            factory.createToken("a"),
            factory.createSingleValueToken("b", "b"),
            factory.createKeyword("dup", "dup"),
            factory.createKeyword("dup", "dup"),
            factory.createKeyword("dbg", "dup"),
            factory.createKeyword("dup", "dup", isSoft = true),
            factory.createKeyword("dup", "dup", isSoft = true)
        )
        assertEquals(tokens.size, tokens.map { it.tokenId }.toSet().size)
        assertNotSame(tokens[3], tokens[4])
    }

    @Test
    fun `ids are disjoint from builtin ids`() {
        val builtin = KtTokens::class.java.fields.filter {
                Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && it.name.endsWith("_Id")
            }.map { it.getInt(null) }
        assertTrue(builtin.isNotEmpty())
        assertTrue(factory.createToken("x").tokenId > builtin.max())
    }

    @Test
    fun `keyword spelling and soft flags`() {
        val hard = factory.createKeyword("hardkw", "hardkw")
        val soft = factory.createKeyword("softkw", "softkw", isSoft = true)
        assertEquals("hardkw", hard.spelling)
        assertEquals("softkw", soft.spelling)
        assertTrue(!hard.isSoft)
        assertTrue(soft.isSoft)
        assertEquals("dbg", factory.createKeyword("dbg", "val2").debugName)
        assertEquals("v", factory.createSingleValueToken("d", "v").spelling)
    }

    @Test
    fun `concurrent allocation is unique`() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val ids = (0 until 8).map {
                pool.submit(Callable { (0 until 500).map { factory.createToken("t").tokenId } })
            }.flatMap { it.get() }
            assertEquals(ids.size, ids.toSet().size)
        }
        finally {
            pool.shutdown()
        }
    }

    @Test
    fun `invalid names are rejected`() {
        assertFailsWith<IllegalArgumentException> { factory.createToken(" ") }
        assertFailsWith<IllegalArgumentException> { factory.createSingleValueToken("d", "") }
        assertFailsWith<IllegalArgumentException> { factory.createKeyword("a b", "a b") }
        assertFailsWith<IllegalArgumentException> { factory.createKeyword("", "x") }
        assertFailsWith<IllegalArgumentException> { factory.createKeyword("", "", isSoft = true) }
    }
}
