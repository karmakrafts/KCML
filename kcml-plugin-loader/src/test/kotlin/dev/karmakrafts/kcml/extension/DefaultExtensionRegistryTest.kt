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

package dev.karmakrafts.kcml.extension

import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.extension.Extension
import dev.karmakrafts.kcml.api.extension.ExtensionDependency
import dev.karmakrafts.kcml.api.extension.find
import dev.karmakrafts.kcml.api.extension.get
import dev.karmakrafts.kcml.api.util.Order
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.plugin.PluginLoaderImpl
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(InternalKcmlApi::class)
class DefaultExtensionRegistryTest {
    private class FoundationExtension : Extension {
        override val id: String = "foundation"
        override val dependencies: List<ExtensionDependency> = emptyList()
    }

    private class AfterExtension : Extension {
        override val id: String = "dependent"
        override val dependencies: List<ExtensionDependency> = listOf(
            ExtensionDependency("foundation"), ExtensionDependency("optional", required = false, order = Order.BEFORE)
        )
    }

    private class BeforeExtension : Extension {
        override val id: String = "dependent"
        override val dependencies: List<ExtensionDependency> = listOf(ExtensionDependency("foundation", order = Order.BEFORE))
    }

    private class PortableExtension(override val id: String) : Extension

    private fun createRegistry(): DefaultExtensionRegistry {
        val loader = PluginLoaderImpl
        val logger = MessageCollectorLoggerFactory(loader, MessageCollector.NONE)("registry-test")
        return DefaultExtensionRegistry(loader, "registry-test", logger)
    }

    private fun sorted(dependent: Extension): List<String> {
        val registry = createRegistry()
        registry.register(dependent)
        registry.register(FoundationExtension())
        registry.freeze()
        return registry.allSorted().map(Extension::id)
    }

    @Test
    fun `different extension implementations can depend on running after one another`() {
        assertEquals(listOf("foundation", "dependent"), sorted(AfterExtension()))
    }

    @Test
    fun `different extension implementations can depend on running before one another`() {
        assertEquals(listOf("dependent", "foundation"), sorted(BeforeExtension()))
    }

    @Test
    fun `registry uses the metadata already exposed by the extension`() {
        val registry = createRegistry()
        val extension = AfterExtension()
        assertEquals("dependent", extension.id)
        val dependencies = extension.dependencies
        registry.register(extension)
        assertSame(extension, registry["dependent"])
        assertSame(extension, registry.get<AfterExtension>())
        assertSame(dependencies, extension.dependencies)
        assertEquals(
            mapOf("foundation" to (true to Order.AFTER), "optional" to (false to Order.BEFORE)),
            extension.dependencies.associate { it.id to (it.required to it.order) }
        )
        registry.unregister(extension)
        assertNull(registry.find("dependent"))
    }

    @Test
    fun `type lookup works without markers and rejects ambiguous types`() {
        val registry = createRegistry()
        val extension = PortableExtension("first")
        registry.register(extension)
        assertSame(extension, registry.find<PortableExtension>())
        registry.register(PortableExtension("second"))
        assertNull(registry.find<PortableExtension>())
        assertSame(extension, registry["first"])
    }
}