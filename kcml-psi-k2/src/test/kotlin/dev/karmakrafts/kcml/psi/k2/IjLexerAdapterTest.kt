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
import dev.karmakrafts.kcml.psi.k2.element.requireK2Type
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.lexer.KtTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class IjLexerAdapterTest : K2PsiTestFixture() {
    @Test
    fun restoresACustomTokenAtTheSavedPosition() {
        val lexer = KotlinLexer().asKcmlPsiLexer()
        val identifier = K2BuiltinElementTypes.identifier
        val custom = api.factory.createElementType("CUSTOM")
        val remapping = object : PsiLexer by lexer {
            override val tokenType: PsiElementType? get() = if (lexer.tokenType == identifier) custom else lexer.tokenType
        }
        val adapter = assertIs<IjLexerAdapter>(remapping.asK2Lexer())
        val source = "val hello"
        adapter.start(source)
        assertSame(source, adapter.bufferSequence)
        assertEquals(source.length, adapter.bufferEnd)
        assertSame(KtTokens.VAL_KEYWORD, adapter.tokenType)
        adapter.advance()
        adapter.advance()
        val position = adapter.currentPosition
        assertSame(custom.requireK2Type(), adapter.tokenType)
        adapter.advance()
        assertNull(adapter.tokenType)
        adapter.restore(position)
        assertSame(custom.requireK2Type(), adapter.tokenType)
        assertEquals(4, adapter.tokenStart)
        assertEquals(9, adapter.tokenEnd)
    }

    @Test
    fun rejectsTokenTypesFromOtherProviders() {
        val lexer = KotlinLexer().asKcmlPsiLexer()
        val foreignType = object : PsiElementType {
            override val debugName: String = "FOREIGN"
        }
        val adapter = object : PsiLexer by lexer {
            override val tokenType: PsiElementType get() = foreignType
        }.asK2Lexer()
        adapter.start("val")
        assertFailsWith<IllegalArgumentException> { adapter.tokenType }
    }
}