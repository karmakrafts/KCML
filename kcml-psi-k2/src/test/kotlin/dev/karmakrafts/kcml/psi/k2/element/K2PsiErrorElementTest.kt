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
import dev.karmakrafts.kcml.api.psi.element.descendants
import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.jetbrains.kotlin.com.intellij.psi.PsiErrorElement as IjPsiErrorElement

class K2PsiErrorElementTest : K2PsiTestFixture() {
    @Test
    fun preservesTheCompilerDiagnosticAtAnIncompleteExpression() {
        val source = "val invalid ="
        val file = api.factory.createFile("Malformed.kt", source)
        val type = api.factory.kotlinTypes.errorElement
        val error = assertIs<K2PsiErrorElement>(file.descendants().single { it.type == type })
        val native = assertIs<IjPsiErrorElement>(error.asK2PsiElement())
        assertTrue(error.errorDescription.isNotBlank())
        assertEquals(native.errorDescription, error.errorDescription)
        assertEquals(PsiTextRange(source.length, source.length), error.textRange)
    }
}