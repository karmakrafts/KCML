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
import org.jetbrains.kotlin.com.intellij.openapi.util.TextRange
import org.jetbrains.kotlin.com.intellij.psi.PsiReferenceBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.jetbrains.kotlin.com.intellij.psi.PsiElement as IjPsiElement

class K2PsiReferenceTest : K2PsiTestFixture() {
    @Test
    fun delegatesReferenceMetadataAndOptionalResolution() {
        val source = "val answer = 42\nval copy = `answer`"
        val file = api.factory.createFile("Example.kt", source)
        val owner = checkNotNull(file.findElementAt(source.lastIndexOf('`') - 1))
        val target = file.children().first { it.type == api.factory.kotlinTypes.property }
        var resolved: IjPsiElement? = target.asK2PsiElement()
        val native = object : PsiReferenceBase<IjPsiElement>(owner.asK2PsiElement(), TextRange(1, 7)) {
            override fun resolve(): IjPsiElement? = resolved
        }
        val reference = K2PsiReference(native)
        assertEquals(owner, reference.element)
        assertEquals(PsiTextRange(1, 7), reference.rangeInElement)
        assertEquals("answer", reference.canonicalText)
        assertEquals(target, reference.resolve())
        resolved = null
        assertNull(reference.resolve())
    }
}