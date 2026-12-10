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
import dev.karmakrafts.kcml.api.psi.element.children
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.api.psi.tokenText
import dev.karmakrafts.kcml.psi.k2.element.asKcmlPsiElementType
import dev.karmakrafts.kcml.psi.k2.element.requireK2Type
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
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2BuiltinElementTypesTest : K2PsiTestFixture() {
    @Test
    fun mapsEveryCatalogPropertyToItsCompilerField() {
        val getters = BuiltinElementTypes::class.java.methods.filter {
            PsiElementType::class.java.isAssignableFrom(it.returnType) && it.parameterCount == 0
        }.associateBy { it.name }
        val catalogs = listOf(
            KtNodeTypes::class.java,
            KtTokens::class.java,
            KDocTokens::class.java,
            KDocElementTypes::class.java,
            TokenType::class.java
        )
        val fields = catalogs.flatMap { catalog ->
            catalog.declaredFields.filter {
                Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) && IElementType::class.java.isAssignableFrom(
                    it.type
                ) && !(catalog == TokenType::class.java && it.name == "WHITE_SPACE")
            }
        }
        val expectedGetters = fields.map { field ->
            val name = when (field.declaringClass) {
                KtNodeTypes::class.java -> nodePropertyNames[field.name] ?: field.name
                KDocTokens::class.java -> if (field.name.startsWith("KDOC")) field.name else "KDOC_${field.name}"
                else -> field.name
            }
            val suffix = name.lowercase().split('_').joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
            if (name.startsWith("IS_")) suffix.replaceFirstChar(Char::lowercaseChar) else "get$suffix"
        }
        assertEquals(fields.size, getters.size)
        assertEquals(emptySet(), expectedGetters.toSet() - getters.keys, "Missing catalog getters")
        assertEquals(emptySet(), getters.keys - expectedGetters.toSet(), "Unexpected catalog getters")

        for ((field, getterName) in fields.zip(expectedGetters)) {
            val getter = getters.getValue(getterName)
            val nativeType = field.get(null) as IElementType
            val type = assertIs<PsiElementType>(getter.invoke(K2BuiltinElementTypes), getterName)
            assertSame(
                nativeType,
                type.requireK2Type(),
                "${field.declaringClass.simpleName}.${field.name}: $getterName"
            )
            if (nativeType is KtKeywordToken) {
                assertEquals(PsiKeywordType::class.java, getter.returnType, getterName)
                val keyword = assertIs<PsiKeywordType>(type, getterName)
                assertEquals(nativeType.value, keyword.spelling, getterName)
                assertEquals(nativeType.isSoft, keyword.isSoft, getterName)
            }
            else {
                assertEquals(PsiElementType::class.java, getter.returnType, getterName)
            }
        }
    }

    @Test
    fun exposesCompilerModifierKeywordsInOrder() {
        assertEquals(
            KtTokens.MODIFIER_KEYWORDS_ARRAY.map { it.asKcmlPsiElementType() }, K2BuiltinElementTypes.modifierKeywords
        )
    }

    @Test
    fun matchesLiveKotlinAndKDocSyntax() {
        val factory = api.factory
        val types = K2BuiltinElementTypes
        val source = "/** Example. */\nprivate fun answer() = 42\nval other = \"42\""
        val file = factory.createFile("Example.kt", source)
        assertEquals(types.file, file.type)
        assertEquals(types.file, types.ktFile)
        assertEquals(types.docComment, types.kdoc)
        val descendants = file.descendants().mapNotNull { it.type }.toSet()
        assertTrue(types.kdocSection in descendants)
        assertTrue(types.integerConstant in descendants)
        val function = file.children().single { it.type == types.function }
        val modifierList = function.children().single { it.type == types.modifierList }
        assertEquals("private", modifierList.children().single { it.type == types.privateKeyword }.text)
        assertEquals("fun", function.children().single { it.type == types.funKeyword }.text)
        assertEquals("val other = \"42\"", file.children().single { it.type == types.property }.text)

        val lexer = factory.createLexer()
        lexer.start(source)
        assertEquals(types.docComment, lexer.tokenType)
        while (lexer.tokenType != null && lexer.tokenText != "42") lexer.advance()
        assertEquals(types.integerLiteral, lexer.tokenType)
        assertNotEquals(types.integerLiteral, types.integerConstant)
    }

    private companion object {
        val nodePropertyNames = mapOf(
            "CLASS" to "CLASS_DECLARATION",
            "FUN" to "FUNCTION",
            "TYPEALIAS" to "TYPE_ALIAS",
            "NULL" to "NULL_CONSTANT",
            "PARENTHESIZED" to "PARENTHESIZED_EXPRESSION",
            "RETURN" to "RETURN_EXPRESSION",
            "THROW" to "THROW_EXPRESSION",
            "CONTINUE" to "CONTINUE_EXPRESSION",
            "BREAK" to "BREAK_EXPRESSION",
            "IF" to "IF_EXPRESSION",
            "ELSE" to "ELSE_BRANCH",
            "TRY" to "TRY_EXPRESSION",
            "FOR" to "FOR_EXPRESSION",
            "WHILE" to "WHILE_EXPRESSION",
            "DO_WHILE" to "DO_WHILE_EXPRESSION",
            "WHEN" to "WHEN_EXPRESSION"
        )
    }
}