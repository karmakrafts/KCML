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

import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.tokenText
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import org.jetbrains.kotlin.lexer.KtTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2PsiLexerTest : K2PsiTestFixture() {
    @Test
    fun delegatesOffsetsAndRestoresRemappedTokens() {
        val lexer = api.factory.createLexer()
        val types = api.factory.kotlinTypes
        val identifier = types.identifier
        lexer.start("skip hello", startOffset = 5)
        assertEquals(identifier, lexer.tokenType)
        assertEquals("hello", lexer.tokenText)
        assertEquals(5, lexer.tokenStart)
        assertEquals(10, lexer.tokenEnd)
        lexer.advance()
        assertNull(lexer.tokenType)
        assertNull(lexer.tokenText)

        lexer.start("fun val var")
        for (expected in listOf(types.funKeyword, types.valKeyword, types.varKeyword)) {
            val actual = assertIs<PsiKeywordType>(lexer.tokenType)
            assertEquals(expected, actual)
            assertEquals(expected.hashCode(), actual.hashCode())
            assertEquals(actual.spelling, lexer.tokenText)
            lexer.advance()
            if (lexer.tokenText == " ") lexer.advance()
        }
        assertNull(lexer.tokenText)

        val custom = api.factory.createElementType("CUSTOM")
        val remapping = object : PsiLexer by lexer {
            override val tokenType: PsiElementType? get() = if (lexer.tokenType == identifier) custom else lexer.tokenType
        }.asK2Lexer()
        remapping.start("val hello")
        assertSame(KtTokens.VAL_KEYWORD, remapping.tokenType)
        remapping.advance()
        remapping.advance()
        val position = remapping.currentPosition
        assertEquals(custom, remapping.tokenType?.asKcmlPsiElementType())
        remapping.advance()
        assertNull(remapping.tokenType)
        remapping.restore(position)
        assertEquals(custom, remapping.tokenType?.asKcmlPsiElementType())
    }
}