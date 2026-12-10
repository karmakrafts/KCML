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
import kotlin.test.assertNull

class K2PsiFileTest : K2PsiTestFixture() {
    @Test
    fun exposesTheFileNameAndOriginalFile() {
        val original = api.factory.createFile("Example.kt", "val answer = 42")
        val file = assertIs<K2PsiFile>(original.asK2PsiElement().asKcmlPsiElement())
        assertEquals("Example.kt", file.name)
        assertEquals(original, file.originalFile)
        assertEquals(file, file.containingFile)
        assertNull(file.parent)

        val reparsed = assertIs<K2PsiFile>(api.factory.reparse(file, "val answer = 7"))
        assertEquals(file.name, reparsed.name)
        assertEquals(original, reparsed.originalFile)
    }
}