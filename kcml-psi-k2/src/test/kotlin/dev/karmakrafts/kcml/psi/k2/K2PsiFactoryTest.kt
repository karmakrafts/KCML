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

import dev.karmakrafts.kcml.api.psi.PsiTextRange
import dev.karmakrafts.kcml.api.psi.replaceSyntax
import dev.karmakrafts.kcml.psi.k2.element.K2PsiExpression
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiElement
import org.jetbrains.kotlin.com.intellij.openapi.util.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import org.jetbrains.kotlin.com.intellij.psi.PsiFile as IjPsiFile

class K2PsiFactoryTest : K2PsiTestFixture() {
    @Test
    fun createsFragments() {
        val expression = assertIs<K2PsiExpression>(api.factory.createExpression("1 + 2"))
        assertEquals("1 + 2", expression.text)
        assertEquals("val x = 1", api.factory.createDeclaration("val x = 1").text)
        assertIs<K2PsiLexer>(api.factory.createLexer())
        assertSame(K2BuiltinElementTypes, api.factory.kotlinTypes)
    }

    @Test
    fun lowersWithoutEditingSourceOrLosingProvenance() {
        val source = api.factory.createFile("Example.kt", "val answer = 42")
        val nativeSource = assertIs<IjPsiFile>(source.asK2PsiElement())
        val key = Key.create<String>("kcml-psi-test")
        nativeSource.putUserData(key, "original metadata")
        assertSame(source, api.factory.replaceSyntax(source, emptyList()))
        val lowered = api.factory.replaceSyntax(source, listOf(PsiTextRange(13, 15) to "7", PsiTextRange(4, 10) to "x"))
        assertEquals("val answer = 42", source.text)
        assertNotEquals(source, lowered)
        assertEquals("val x = 7", lowered.text)
        assertEquals(source, lowered.originalFile)
        val nativeLowered = assertIs<IjPsiFile>(lowered.asK2PsiElement())
        assertSame(nativeSource.viewProvider.virtualFile, nativeLowered.viewProvider.virtualFile)
        assertEquals("original metadata", nativeLowered.getUserData(key))
        assertEquals(source, api.factory.reparse(lowered, "val y = 8").originalFile)
        assertFailsWith<IllegalArgumentException> {
            api.factory.replaceSyntax(source, listOf(PsiTextRange(4, 10) to "x", PsiTextRange(8, 10) to ""))
        }
        assertFailsWith<IllegalArgumentException> {
            api.factory.replaceSyntax(source, listOf(PsiTextRange(15, 16) to ""))
        }
    }

    @Test
    fun createsDistinctElementTypesWithTheSameName() {
        val custom = api.factory.createElementType("CUSTOM")
        assertNotEquals(custom, api.factory.createElementType("CUSTOM"))
    }

    @Test
    fun rejectsBlankElementTypeNames() {
        assertFailsWith<IllegalArgumentException> { api.factory.createElementType(" \t") }
    }
}