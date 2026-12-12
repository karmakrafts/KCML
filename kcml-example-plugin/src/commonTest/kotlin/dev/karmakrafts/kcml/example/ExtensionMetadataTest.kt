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

package dev.karmakrafts.kcml.example

import dev.karmakrafts.kcml.api.extension.Extension
import dev.karmakrafts.kcml.api.extension.ExtensionDependency
import dev.karmakrafts.kcml.api.extension.ExtensionDependsOn
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.util.Order
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ExtensionMetadataTest {
    private companion object {
        const val ID = "generated"
    }

    @ExtensionId(ID)
    @ExtensionDependsOn("foundation")
    @ExtensionDependsOn("optional", isRequired = false, order = Order.BEFORE)
    private class Generated : Extension

    @ExtensionId("id-only")
    private object IdOnly : Extension

    @ExtensionId("ignored")
    @ExtensionDependsOn("ignored")
    private object Explicit : Extension {
        override val id: String = "explicit"
        override val dependencies: List<ExtensionDependency> = emptyList()
    }

    @ExtensionDependsOn("foundation")
    private object DependencyOnly : Extension {
        override val id: String = "explicit"
    }

    @Test
    fun metadataIsAvailableWithoutRegistration() {
        val extension = Generated()
        assertEquals(ID, extension.id)
        assertEquals(
            listOf(Triple("foundation", true, Order.AFTER), Triple("optional", false, Order.BEFORE)),
            extension.dependencies.map { Triple(it.id, it.required, it.order) })
        assertEquals("id-only", IdOnly.id)
        assertTrue(IdOnly.dependencies.isEmpty())
        assertEquals("explicit", DependencyOnly.id)
        assertEquals("foundation", DependencyOnly.dependencies.single().id)
    }

    @Test
    fun explicitMetadataTakesPrecedence() {
        assertEquals("explicit", Explicit.id)
        assertTrue(Explicit.dependencies.isEmpty())
    }

    @Test
    fun missingMetadataNamesTheAnnotations() {
        val extension = object : Extension {}
        val idFailure = assertFailsWith<IllegalStateException> { extension.id }
        assertTrue(idFailure.message.orEmpty().contains("@ExtensionId"))
        val dependenciesFailure = assertFailsWith<IllegalStateException> { extension.dependencies }
        assertTrue(dependenciesFailure.message.orEmpty().contains("@ExtensionDependsOn"))
    }
}