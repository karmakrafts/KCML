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

import dev.karmakrafts.kcml.api.psi.consumeKeyword
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import org.jetbrains.kotlin.com.intellij.lang.PsiBuilderFactory
import org.jetbrains.kotlin.com.intellij.psi.TokenType
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.parsing.KotlinParserDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class K2PsiBuilderTest : K2PsiTestFixture() {
    @Test
    fun rollsBackSpeculationAndSupportsRemapping() {
        val native = PsiBuilderFactory.getInstance().createBuilder(KotlinParserDefinition(), KotlinLexer(), "hello val")
        val builder = native.asKcmlPsiBuilder()
        assertEquals("hello", builder.tokenText)
        assertEquals(KtTokens.VAL_KEYWORD.asKcmlPsiElementType(), builder.lookAhead(1))
        assertEquals(TokenType.WHITE_SPACE.asKcmlPsiElementType(), builder.rawLookup(1))
        val root = builder.mark()
        val speculation = builder.mark()
        builder.advanceLexer()
        speculation.error("discarded")
        root.rollbackTo()
        assertEquals("hello", builder.tokenText)
        assertNull(builder.latestDoneMarker)

        val custom = api.factory.createElementType("CUSTOM")
        val composite = builder.mark()
        val temporary = builder.mark()
        builder.remapCurrentToken(custom)
        assertEquals(custom, builder.tokenType)
        builder.advanceLexer()
        temporary.done(custom)
        val complete = assertNotNull(builder.latestDoneMarker)
        assertEquals(custom, complete.type)
        assertEquals(0, complete.startOffset)
        complete.drop()
        composite.drop()
        assertEquals("val", builder.tokenText)
    }

    @Test
    fun consumesHardAndSoftKotlinKeywordsWithoutMatchingEscapedIdentifiers() {
        val native = PsiBuilderFactory.getInstance().createBuilder(
            KotlinParserDefinition(), KotlinLexer(), "`private` private val `val`"
        )
        val builder = native.asKcmlPsiBuilder()
        val types = api.factory.kotlinTypes
        val privateKeyword = types.modifierKeywords.single { it.spelling == "private" }
        assertTrue(privateKeyword.isSoft)
        assertFalse(types.valKeyword.isSoft)

        assertFalse(types.consumeKeyword(builder, privateKeyword))
        assertEquals(0, builder.currentOffset)
        assertEquals(types.identifier, builder.tokenType)
        builder.advanceLexer()
        assertEquals(types.identifier, builder.tokenType)
        assertTrue(types.consumeKeyword(builder, privateKeyword))
        assertEquals(types.valKeyword, builder.tokenType)
        assertEquals(privateKeyword, builder.rawLookup(-2))
        assertTrue(types.consumeKeyword(builder, types.valKeyword))
        assertFalse(types.consumeKeyword(builder, types.valKeyword))
        assertEquals("`val`", builder.tokenText)
        builder.advanceLexer()
        assertFalse(types.consumeKeyword(builder, privateKeyword))
        assertTrue(builder.eof())
    }
}