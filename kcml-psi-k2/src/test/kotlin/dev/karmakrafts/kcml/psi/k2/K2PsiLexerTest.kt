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

import dev.karmakrafts.kcml.api.psi.tokenText
import org.jetbrains.kotlin.lexer.KotlinLexer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2PsiLexerTest {
    @Test
    fun delegatesOffsetsWithinTheRequestedBufferSlice() {
        val native = KotlinLexer()
        val lexer = native.asKcmlPsiLexer()
        val source = "skip hello ignored"
        lexer.start(source, startOffset = 5, endOffset = 10)
        assertSame(source, lexer.buffer)
        assertEquals(10, lexer.bufferEnd)
        assertEquals(native.state, lexer.state)
        assertEquals(K2BuiltinElementTypes.identifier, lexer.tokenType)
        assertEquals("hello", lexer.tokenText)
        assertEquals(5, lexer.tokenStart)
        assertEquals(10, lexer.tokenEnd)
        lexer.advance()
        assertNull(lexer.tokenType)
        assertNull(lexer.tokenText)
        assertSame(native, lexer.asK2Lexer())
    }

    @Test
    fun exposesKeywordAndWhitespaceTokens() {
        val lexer = KotlinLexer().asKcmlPsiLexer()
        val types = K2BuiltinElementTypes
        lexer.start("fun val var")
        for ((type, text) in listOf(
            types.funKeyword to "fun",
            types.whiteSpace to " ",
            types.valKeyword to "val",
            types.whiteSpace to " ",
            types.varKeyword to "var"
        )) {
            assertEquals(type, lexer.tokenType)
            assertEquals(text, lexer.tokenText)
            lexer.advance()
        }
        assertNull(lexer.tokenText)
    }
}