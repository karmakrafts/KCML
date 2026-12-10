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

import dev.karmakrafts.kcml.api.psi.PsiTextRange
import dev.karmakrafts.kcml.api.psi.element.children
import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class K2ElementTest : K2PsiTestFixture() {
    @Test
    fun navigatesBetweenWrappedNodes() {
        val source = "val answer = 42"
        val file = api.factory.createFile("Example.kt", source)
        val types = api.builtinElementTypes
        val declaration = file.children().single { it.type == types.property }
        val offset = source.indexOf("answer")
        val identifier = assertNotNull(file.findElementAt(offset))
        assertEquals(K2Element::class, identifier::class)
        assertEquals(types.identifier, identifier.type)
        assertEquals("answer", identifier.text)
        assertEquals(PsiTextRange(offset, offset + "answer".length), identifier.textRange)
        assertEquals(declaration, identifier.parent)
        assertEquals(file, identifier.containingFile)
        assertEquals(types.valKeyword, declaration.firstChild?.type)
        assertEquals(types.integerConstant, declaration.lastChild?.type)
        assertEquals(types.whiteSpace, identifier.previousSibling?.type)
        assertEquals(types.whiteSpace, identifier.nextSibling?.type)
        assertEquals(identifier, identifier.previousSibling?.nextSibling)
        assertEquals(identifier, identifier.nextSibling?.previousSibling)
        assertNull(identifier.firstChild)
        assertNull(identifier.lastChild)
        assertNull(file.findElementAt(-1))
        assertNull(file.findElementAt(source.length))
    }

    @Test
    fun comparesByNativeIdentityRatherThanText() {
        val file = api.factory.createFile("Example.kt", "val answer = 42\nval copy = answer")
        val element = assertNotNull(file.findElementAt(4))
        val wrappedAgain = element.asK2PsiElement().asKcmlPsiElement()
        val other = assertNotNull(file.findElementAt(file.text.lastIndexOf("answer")))
        assertTrue(element.isValid)
        assertEquals(element.asK2PsiElement().isWritable, element.isWritable)
        assertEquals(element, wrappedAgain)
        assertEquals(element.hashCode(), wrappedAgain.hashCode())
        assertEquals(element.text, other.text)
        assertEquals(element.type, other.type)
        assertNotEquals(element, other)
    }
}