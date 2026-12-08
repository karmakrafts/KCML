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

package dev.karmakrafts.kcml.api.extension.syntax

import org.jetbrains.kotlin.lexer.KtTokens
import java.lang.reflect.Modifier
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class SyntaxTokensTest {
    @Test
    fun `ids are unique across factories and duplicate spellings`() {
        val tokens = listOf(
            SyntaxTokens.token("a"),
            SyntaxTokens.token("a"),
            SyntaxTokens.singleValue("b", "b"),
            SyntaxTokens.keyword("dup"),
            SyntaxTokens.keyword("dup"),
            SyntaxTokens.keyword("dbg", "dup"),
            SyntaxTokens.softKeyword("dup"),
            SyntaxTokens.softKeyword("dup")
        )
        assertEquals(tokens.size, tokens.map { it.tokenId }.toSet().size)
        assertNotSame(tokens[3], tokens[4])
    }

    @Test
    fun `ids are disjoint from builtin ids`() {
        val builtin = KtTokens::class.java.fields
            .filter { Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && it.name.endsWith("_Id") }
            .map { it.getInt(null) }
        assertTrue(builtin.isNotEmpty())
        assertTrue(SyntaxTokens.token("x").tokenId > builtin.max())
    }

    @Test
    fun `keyword spelling and soft flags`() {
        val hard = SyntaxTokens.keyword("hardkw")
        val soft = SyntaxTokens.softKeyword("softkw")
        assertEquals("hardkw", hard.value)
        assertEquals("softkw", soft.value)
        assertTrue(!hard.isSoft)
        assertTrue(soft.isSoft)
        assertEquals("dbg", SyntaxTokens.keyword("dbg", "val2").toString())
        assertEquals("v", SyntaxTokens.singleValue("d", "v").value)
    }

    @Test
    fun `concurrent allocation is unique`() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val ids = (0 until 8).map {
                pool.submit(Callable { (0 until 500).map { SyntaxTokens.token("t").tokenId } })
            }.flatMap { it.get() }
            assertEquals(ids.size, ids.toSet().size)
        } finally {
            pool.shutdown()
        }
    }

    @Test
    fun `invalid names are rejected`() {
        assertFailsWith<IllegalArgumentException> { SyntaxTokens.token(" ") }
        assertFailsWith<IllegalArgumentException> { SyntaxTokens.singleValue("d", "") }
        assertFailsWith<IllegalArgumentException> { SyntaxTokens.keyword("a b") }
        assertFailsWith<IllegalArgumentException> { SyntaxTokens.keyword("", "x") }
        assertFailsWith<IllegalArgumentException> { SyntaxTokens.softKeyword("") }
    }
}
