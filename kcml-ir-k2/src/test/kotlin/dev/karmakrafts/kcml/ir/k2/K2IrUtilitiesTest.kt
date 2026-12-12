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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.addDefaultObjectConstructor
import dev.karmakrafts.kcml.api.ir.call
import dev.karmakrafts.kcml.api.ir.createExpression
import dev.karmakrafts.kcml.api.ir.element.IrClass
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrProperty
import dev.karmakrafts.kcml.api.ir.element.descendants
import dev.karmakrafts.kcml.api.ir.getObjectInstance
import dev.karmakrafts.kcml.api.ir.load
import dev.karmakrafts.kcml.api.ir.putArguments
import dev.karmakrafts.kcml.api.ir.store
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.jetbrains.kotlin.ir.declarations.IrClass as K2IrClass

@OptIn(ExperimentalCompilerApi::class)
class K2IrUtilitiesTest {
    @Test
    fun generatedObjectFieldsCallsAndLambdaCompileAndRun() {
        compileIrFixture(
            """
                package fixture

                open class Base<T> {
                    val base: String
                    constructor(value: T) { base = value.toString() }
                    protected constructor() { base = "base" }
                }

                object Target : Base<String>() {
                    private var suffix = "!"
                    fun String.join(middle: String = ":"): String = "original"
                    fun suffix(): String = suffix
                }

                class Box<T>(val value: T)
                private fun <T> pick(first: T, second: T): T = second
                fun result(): String = "original"
                fun lambda(): (Int) -> Int = { it + 1 }
            """.trimIndent(), K2IrUtilitiesTestRegistrar::class.java
        ) { loader ->
            val consumer = loader.loadClass("fixture.ConsumerKt")
            val target = loader.loadClass("fixture.Target")
            val instance = target.getField("INSTANCE").get(null)
            assertEquals("base", target.getMethod("getBase").invoke(instance))
            assertEquals("!", target.getMethod("suffix").invoke(instance))
            assertEquals("base:updated!", consumer.getMethod("result").invoke(null))
            @Suppress("UNCHECKED_CAST") val lambda = consumer.getMethod("lambda").invoke(null) as (Int) -> Int
            assertEquals(42, lambda(41))
        }
    }
}

@OptIn(ExperimentalCompilerApi::class)
class K2IrUtilitiesTestRegistrar : CompilerPluginRegistrar() {
    override val supportsK2: Boolean = true
    override val pluginId: String = "kcml.ir.utilities-test"

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(object : IrGenerationExtension {
            override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
                pluginContext.withKcmlIrApi { rewrite(moduleFragment, pluginContext) }
            }
        })
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun rewrite(module: IrModuleFragment, context: IrPluginContext) {
        val factory = IrApi.factory
        val file = module.asKcmlIrModule(context.irBuiltIns).files.single()
        val classes = file.declarations.filterIsInstance<IrClass>().associateBy { it.name }
        val functions = file.declarations.filterIsInstance<IrFunction>().associateBy { it.name }
        val target = classes.getValue("Target")
        val box = classes.getValue("Box")
        assertFailsWith<IllegalArgumentException> { box.getObjectInstance(factory) }
        assertFailsWith<IllegalArgumentException> { box.addDefaultObjectConstructor(factory) }
        assertFailsWith<IllegalArgumentException> { box.symbol.getObjectInstance(factory) }
        val rawTarget = assertIs<K2IrClass>(target.asK2IrElement())
        rawTarget.declarations.removeAll { it is IrConstructor }
        val targetConstructor = target.addDefaultObjectConstructor(factory)
        assertTrue(targetConstructor.isConstructor)
        assertEquals(target, targetConstructor.parent)
        assertFailsWith<IllegalArgumentException> { target.addDefaultObjectConstructor(factory) }

        val members = target.declarations.filterIsInstance<IrFunction>().associateBy { it.name }
        val suffix = assertNotNull(
            target.declarations.filterIsInstance<IrProperty>().single { it.name == "suffix" }.backingField
        )
        val join = members.getValue("join")
        val receiver = join.parameters.first()
        assertFailsWith<IllegalArgumentException> { suffix.load(factory = factory) }
        assertFailsWith<IllegalArgumentException> { suffix.symbol.load(factory = factory) }
        val originalSuffix = suffix.symbol.load(receiver.symbol.load(factory), factory)
        val write = suffix.symbol.store(factory.createConstant("updated!"), factory.createGetValue(receiver), factory)
        assertEquals(IrApi.builtinTypes.unitType, write.type)
        val readUpdated = suffix.load(factory.createGetValue(receiver), factory)
        val string = IrApi.builtinTypes.stringType
        val concat = assertIs<IrClass>(string.classifier?.owner).declarations.filterIsInstance<IrFunction>()
            .single { it.name == "plus" }
        val prefix = concat.call(
            valueArguments = mapOf("other" to factory.createGetValue(join.parameters.last())),
            dispatchReceiver = factory.createGetValue(join.parameters[1])
        )
        val joined = concat.call(valueArguments = mapOf("other" to readUpdated), dispatchReceiver = prefix)
        join.body = factory.createBlockBody(listOf(originalSuffix, write, factory.createReturn(join, joined)))

        val pick = functions.getValue("pick")
        assertFailsWith<IllegalStateException> { pick.call() }
        val chosen = pick.symbol.call(
            typeArguments = mapOf("T" to string), valueArguments = linkedMapOf(
                "second" to factory.createConstant("wrong"), "first" to factory.createConstant("unused")
            )
        )
        assertEquals(string, chosen.type)
        assertEquals("unused", assertIs<IrConstant>(chosen.arguments.first()).value)
        assertFailsWith<IllegalStateException> {
            chosen.putArguments(
                mapOf("T" to IrApi.builtinTypes.intType), mapOf("unknown" to factory.createConstant(0))
            )
        }
        assertEquals(listOf(string), chosen.typeArguments)
        chosen.putArguments(emptyMap(), mapOf("second" to factory.createConstant("base")))
        val boxConstructor = box.declarations.filterIsInstance<IrFunction>().single { it.isConstructor }
        val packed =
            boxConstructor.call(typeArguments = mapOf("T" to string), valueArguments = mapOf("value" to chosen))
        packed.putArguments(mapOf("T" to string), emptyMap())
        val getter = assertNotNull(box.declarations.filterIsInstance<IrProperty>().single { it.name == "value" }.getter)
        val unpacked = getter.call(dispatchReceiver = packed, resultType = string)
        val call = join.call(dispatchReceiver = target.symbol.getObjectInstance(factory), extensionReceiver = unpacked)
        assertNull(call.arguments.last())
        val result = functions.getValue("result")
        result.body = factory.createBlockBody(listOf(factory.createReturn(result, call)))

        val lambda = functions.getValue("lambda")
        assertFailsWith<IllegalArgumentException> { result.createExpression(factory) }
        val local = assertNotNull(lambda.body).descendants().filterIsInstance<IrFunction>().single()
        val expression = local.createExpression(factory)
        assertEquals(lambda.returnType, expression.type)
        lambda.body = factory.createBlockBody(listOf(factory.createReturn(lambda, expression)))
    }
}