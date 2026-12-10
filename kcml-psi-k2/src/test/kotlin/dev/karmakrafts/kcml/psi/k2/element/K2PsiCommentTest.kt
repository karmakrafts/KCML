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

class K2PsiCommentTest : K2PsiTestFixture() {
    @Test
    fun preservesCommentKindsAndUtf16Ranges() {
        val source = "// 😀\n/* block */\n/** Documentation. */\nval answer = 42"
        val file = api.factory.createFile("Example.kt", source)
        val types = api.factory.kotlinTypes
        for ((type, text) in listOf(
            types.eolComment to "// 😀", types.blockComment to "/* block */", types.docComment to "/** Documentation. */"
        )) {
            val comment = assertIs<K2PsiComment>(file.descendants().single { it.type == type })
            val offset = source.indexOf(text)
            assertEquals(text, comment.text)
            assertEquals(PsiTextRange(offset, offset + text.length), comment.textRange)
        }
    }
}