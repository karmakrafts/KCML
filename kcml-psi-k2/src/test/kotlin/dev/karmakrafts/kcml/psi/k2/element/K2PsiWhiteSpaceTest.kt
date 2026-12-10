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
import dev.karmakrafts.kcml.psi.k2.K2PsiTestFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class K2PsiWhiteSpaceTest : K2PsiTestFixture() {
    @Test
    fun preservesWhitespaceBetweenSiblings() {
        val file = api.factory.createFile("Example.kt", "val answer \t= 42")
        val types = api.factory.kotlinTypes
        val identifier = assertNotNull(file.findElementAt(4))
        val whiteSpace = assertIs<K2PsiWhiteSpace>(identifier.nextSibling)
        assertEquals(types.whiteSpace, whiteSpace.type)
        assertEquals(" \t", whiteSpace.text)
        assertEquals(PsiTextRange(10, 12), whiteSpace.textRange)
        assertEquals(identifier, whiteSpace.previousSibling)
        assertEquals(types.eq, whiteSpace.nextSibling?.type)
    }
}