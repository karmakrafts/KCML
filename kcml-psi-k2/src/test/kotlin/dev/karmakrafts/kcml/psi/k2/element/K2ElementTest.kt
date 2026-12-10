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
import dev.karmakrafts.kcml.api.psi.element.PsiComment
import dev.karmakrafts.kcml.api.psi.element.PsiErrorElement
import dev.karmakrafts.kcml.api.psi.element.PsiNamedElement
import dev.karmakrafts.kcml.api.psi.element.PsiWhiteSpace
import dev.karmakrafts.kcml.api.psi.element.children
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class K2ElementTest : K2PsiTestFixture() {
    @Test
    fun standaloneCompilerDoesNotAdvertiseTreeEditsOrResolution() {
        assertFalse(api.supportsTreeEdits)
        assertFalse(api.supportsResolution)
    }

    @Test
    fun traversesSource() {
        val source = "// 😀\nval answer = 42"
        val file = api.factory.createFile("Example.kt", source)
        val comment = file.descendants().filterIsInstance<PsiComment>().single()
        assertEquals(PsiTextRange(0, 5), comment.textRange)
        assertIs<PsiWhiteSpace>(comment.nextSibling)
        val declaration = file.descendants().filterIsInstance<PsiNamedElement>().single { it.name == "answer" }
        val identifier = assertNotNull(declaration.nameIdentifier)
        assertTrue(declaration.children().any { it == identifier })
        assertEquals(declaration, identifier.parent)
        assertEquals(file, identifier.containingFile)
        assertEquals(identifier, file.findElementAt(source.indexOf("answer")))
        assertNull(file.findElementAt(source.length))
    }

    @Test
    fun exposesErrorDescription() {
        val malformed = api.factory.createFile("Malformed.kt", "val invalid =")
        assertTrue(malformed.descendants().any { it is PsiErrorElement && it.errorDescription.isNotBlank() })
    }

    @Test
    fun findsKotlinDeclarationsAndLiteralsByType() {
        val file = api.factory.createFile("Example.kt", "private fun answer() = 42\nval other = \"42\"")
        val types = api.factory.kotlinTypes
        val function = file.children().single { it.type == types.function }
        val modifierList = function.children().single { it.type == types.modifierList }
        val privateKeyword = types.modifierKeywords.single { it.spelling == "private" }
        assertEquals("private", modifierList.children().single { it.type == privateKeyword }.text)
        assertEquals("fun", function.children().single { it.type == types.funKeyword }.text)
        assertEquals("val other = \"42\"", file.children().single { it.type == types.property }.text)
        assertEquals("42", file.descendants().single { it.type == types.integerConstant }.text)
    }
}