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

import dev.karmakrafts.kcml.api.psi.element.PsiDeclaration
import dev.karmakrafts.kcml.api.psi.element.PsiNamedElement
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class K2PsiDeclarationTest : K2PsiTestFixture() {
    @Test
    fun preservesNamedAndUnnamedDeclarations() {
        val file = api.factory.createFile("Example.kt", "class Example { init {} }")
        val types = api.builtinElementTypes
        val named = assertIs<PsiDeclaration>(file.descendants().single { it.type == types.classDeclaration })
        assertEquals("Example", assertIs<PsiNamedElement>(named).name)

        val unnamed = assertIs<PsiDeclaration>(named.descendants().single { it.type == types.classInitializer })
        assertEquals("init {}", unnamed.text)
        assertTrue(unnamed !is PsiNamedElement)
    }
}