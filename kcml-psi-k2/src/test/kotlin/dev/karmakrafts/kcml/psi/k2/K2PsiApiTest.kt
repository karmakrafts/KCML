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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.PsiApi
import dev.karmakrafts.kcml.psi.k2.element.asK2PsiFile
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class K2PsiApiTest : K2PsiTestFixture() {
    @Test
    fun exposesStandaloneCompilerCapabilities() {
        assertIs<K2PsiFactory>(api.factory)
        assertFalse(api.supportsTreeEdits)
        assertFalse(api.supportsResolution)
    }

    @Test
    fun globalFactoryRestoresProjectScopeAfterFailure() {
        val project = api.factory.createFile("Input.kt", "val value = 1").asK2PsiFile().project
        K2PsiApi.initialize()
        val projectless = PsiApi.factory
        K2PsiApi.withProject(project) {
            val outer = PsiApi.factory
            assertNotSame(projectless, outer)
            val failure = IllegalArgumentException("callback failed")
            assertSame(failure, assertFailsWith<IllegalArgumentException> {
                K2PsiApi.withProject(project) {
                    assertNotSame(outer, PsiApi.factory)
                    assertSame(project, PsiApi.factory.createFile("Output.kt", "val value = 2").asK2PsiFile().project)
                    throw failure
                }
            })
            assertSame(outer, PsiApi.factory)
        }
        assertSame(projectless, PsiApi.factory)
    }
}