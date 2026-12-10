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

import org.jetbrains.kotlin.com.intellij.psi.tree.IElementType
import org.jetbrains.kotlin.lexer.KtTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2PsiKeywordTypeTest {
    @Test
    fun preservesHardAndSoftKeywordMetadata() {
        val hard: IElementType = KtTokens.VAL_KEYWORD
        val hardType = assertIs<K2PsiKeywordType>(hard.asKcmlPsiElementType())
        assertSame(hard, hardType.requireK2Type())
        assertEquals("val", hardType.spelling)
        assertFalse(hardType.isSoft)

        val softType = assertIs<K2PsiKeywordType>(KtTokens.PRIVATE_KEYWORD.asKcmlPsiElementType())
        assertSame(KtTokens.PRIVATE_KEYWORD, softType.requireK2Type())
        assertEquals("private", softType.spelling)
        assertTrue(softType.isSoft)
    }
}