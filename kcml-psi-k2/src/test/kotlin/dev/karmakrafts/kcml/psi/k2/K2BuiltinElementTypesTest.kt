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

import dev.karmakrafts.kcml.api.psi.BuiltinElementTypes
import dev.karmakrafts.kcml.api.psi.element.PsiElementType
import dev.karmakrafts.kcml.api.psi.element.PsiKeywordType
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.api.psi.tokenText
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import org.jetbrains.kotlin.KtNodeTypes
import org.jetbrains.kotlin.com.intellij.psi.TokenType
import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.kdoc.lexer.KDocTokens
import org.jetbrains.kotlin.kdoc.parser.KDocElementTypes
import org.jetbrains.kotlin.lexer.KtKeywordToken
import org.jetbrains.kotlin.lexer.KtTokens
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class K2BuiltinElementTypesTest : K2PsiTestFixture() {
    @Test
    fun exposesEveryCompilerPsiElementType() {
        val types = api.factory.kotlinTypes
        val getters = BuiltinElementTypes::class.java.methods.filter {
            PsiElementType::class.java.isAssignableFrom(it.returnType) && it.parameterCount == 0
        }
        val exposed = getters.associateWith { it.invoke(types) as PsiElementType }
        val exposedTypes = exposed.values.toSet()
        val catalogs = listOf(
            KtNodeTypes::class.java,
            KtTokens::class.java,
            KDocTokens::class.java,
            KDocElementTypes::class.java,
            TokenType::class.java
        )
        val nativeTypes = catalogs.flatMap { catalog ->
            catalog.declaredFields.filter {
                Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) &&
                    IElementType::class.java.isAssignableFrom(it.type)
            }
        }.associateWith { it.get(null) as IElementType }
        // Every field, including compiler aliases, gets a property except the shared whitespace duplicate.
        assertEquals(nativeTypes.size - 1, exposed.size)
        val missing = nativeTypes.filterValues { it.asKcmlPsiElementType() !in exposedTypes }
        assertEquals(emptyList(), missing.keys.map { "${it.declaringClass.simpleName}.${it.name}" })
        assertEquals(nativeTypes.values.map { it.asKcmlPsiElementType() }.toSet(), exposedTypes)

        for (keyword in nativeTypes.values.filterIsInstance<KtKeywordToken>()) {
            val getter = assertNotNull(exposed.entries.firstOrNull { (getter, value) ->
                getter.returnType == PsiKeywordType::class.java && value == keyword.asKcmlPsiElementType()
            })
            val type = getter.value as PsiKeywordType
            assertEquals(keyword.value, type.spelling)
            assertEquals(keyword.isSoft, type.isSoft)
        }
    }

    @Test
    fun matchesLiveKotlinAndKDocSyntax() {
        val factory = api.factory
        val types = factory.kotlinTypes
        val source = "/** Example. */\nval answer = 42"
        val file = factory.createFile("Example.kt", source)
        assertEquals(types.file, file.type)
        assertEquals(types.file, types.ktFile)
        assertEquals(types.docComment, types.kdoc)
        val descendants = file.descendants().mapNotNull { it.type }.toSet()
        assertTrue(types.kdocSection in descendants)
        assertTrue(types.integerConstant in descendants)

        val lexer = factory.createLexer()
        lexer.start(source)
        assertEquals(types.docComment, lexer.tokenType)
        while (lexer.tokenType != null && lexer.tokenText != "42") lexer.advance()
        assertEquals(types.integerLiteral, lexer.tokenType)
        assertNotEquals(types.integerLiteral, types.integerConstant)
    }
}