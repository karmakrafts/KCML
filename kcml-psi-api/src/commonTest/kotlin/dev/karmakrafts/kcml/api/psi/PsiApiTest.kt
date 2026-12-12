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

package dev.karmakrafts.kcml.api.psi

import dev.karmakrafts.kcml.api.psi.element.PsiFile
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PsiApiTest {
    @OptIn(InternalPsiApi::class)
    @Test
    fun installsOneProviderWithoutReplacingItOnFailure() {
        assertFailsWith<IllegalStateException> { PsiApi.factory }
        assertFailsWith<IllegalStateException> { PsiApi.builtinElementTypes }
        assertFailsWith<IllegalArgumentException> { PsiApi.init(PsiApi) }

        val initial = TestProvider()
        PsiApi.init(initial)
        assertSame(initial.factory, PsiApi.factory)
        assertTrue(PsiApi.supportsTreeEdits)
        assertFalse(PsiApi.supportsResolution)
        assertFailsWith<IllegalStateException> { PsiApi.init(TestProvider()) }
        assertSame(initial.factory, PsiApi.factory)
    }

    private class TestProvider : PsiApi {
        override val builtinElementTypes: BuiltinElementTypes get() = error("Not needed in this test")
        override val supportsTreeEdits: Boolean = true
        override val supportsResolution: Boolean = false
        override val factory: PsiFactory = object : PsiFactory {
            override fun createFile(name: String, text: String): Nothing = error("Not needed in this test")
            override fun createExpression(text: String): Nothing = error("Not needed in this test")
            override fun createDeclaration(text: String): Nothing = error("Not needed in this test")
            override fun reparse(file: PsiFile, text: String): Nothing = error("Not needed in this test")
            override fun createLexer(): Nothing = error("Not needed in this test")
            override fun createToken(debugName: String): Nothing = error("Not needed in this test")
            override fun createSingleValueToken(debugName: String, spelling: String): Nothing =
                error("Not needed in this test")

            override fun createKeyword(debugName: String, spelling: String, isSoft: Boolean): Nothing =
                error("Not needed in this test")

            override fun createElementType(debugName: String): Nothing = error("Not needed in this test")
        }
    }
}