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

package dev.karmakrafts.kcml.psi.k2.element

import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.jetbrains.kotlin.com.intellij.psi.PsiElement as IjPsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiNamedElement as IjPsiNamedElement

class K2PsiNamedElementTest : K2PsiTestFixture() {
    @Test
    fun exposesTheNameAndIdentifierOfANamedDeclaration() {
        val declaration = assertIs<K2PsiNamedElement>(api.factory.createDeclaration("val answer = 42"))
        assertEquals("answer", declaration.name)
        val identifier = assertNotNull(declaration.nameIdentifier)
        assertEquals("answer", identifier.text)
        assertEquals(api.factory.kotlinTypes.identifier, identifier.type)
        assertEquals(declaration, identifier.parent)
    }

    @Test
    fun wrapsNamedNodesThatDoNotOwnAnIdentifier() {
        val file = api.factory.createFile("Example.kt", "val answer = 42")
        val leaf = assertNotNull(file.findElementAt(4)).asK2PsiElement()
        val native = object : IjPsiNamedElement, IjPsiElement by leaf {
            override fun getName(): String = "answer"
            override fun setName(name: String): IjPsiElement = error("Read-only test element")
        }
        val named = assertIs<K2PsiNamedElement>(native.asKcmlPsiElement())
        assertEquals(K2PsiNamedElement::class, named::class)
        assertEquals("answer", named.name)
        assertNull(named.nameIdentifier)
    }
}