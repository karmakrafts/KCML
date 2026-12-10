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

package dev.karmakrafts.kcml.ir.k2.element

import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.ir.k2.compileIrFixture
import dev.karmakrafts.kcml.ir.k2.withFixtureIrApi
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

private val fixtureCheck = ThreadLocal<K2IrElementTestFixture.() -> Unit>()

@OptIn(ExperimentalCompilerApi::class)
internal fun withIr(source: String, verify: K2IrElementTestFixture.() -> Unit) {
    var visits = 0
    check(fixtureCheck.get() == null) { "Nested IR fixtures are not supported" }
    fixtureCheck.set {
        visits++
        verify()
    }
    try {
        compileIrFixture(source, K2IrElementTestRegistrar::class.java)
        assertEquals(1, visits, "Expected to inspect one IR module")
    }
    finally {
        fixtureCheck.remove()
    }
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal class K2IrElementTestFixture(val module: IrModuleFragment, val context: IrPluginContext) {
    val file get() = module.files.single()
    val builtIns get() = context.irBuiltIns
    val factory = IrApi.factory

    fun function(name: String): IrSimpleFunction =
        file.declarations.filterIsInstance<IrSimpleFunction>().single { it.name.asString() == name }

    fun property(name: String): IrProperty =
        file.declarations.filterIsInstance<IrProperty>().single { it.name.asString() == name }

    fun klass(name: String): IrClass =
        file.declarations.filterIsInstance<IrClass>().single { it.name.asString() == name }

    inline fun <reified T : K2IrElement<*>> IrElement.wrap(): T {
        val wrapped = assertIs<T>(asKcmlIrElement(builtIns))
        assertEquals(T::class, wrapped::class)
        assertSame(this, wrapped.asK2IrElement())
        return wrapped
    }
}

@OptIn(ExperimentalCompilerApi::class)
class K2IrElementTestRegistrar : CompilerPluginRegistrar() {
    override val supportsK2: Boolean = true
    override val pluginId: String = "kcml.ir.element-test"

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(object : IrGenerationExtension {
            override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
                withFixtureIrApi(pluginContext) {
                    checkNotNull(fixtureCheck.get()).invoke(K2IrElementTestFixture(moduleFragment, pluginContext))
                }
            }
        })
    }
}