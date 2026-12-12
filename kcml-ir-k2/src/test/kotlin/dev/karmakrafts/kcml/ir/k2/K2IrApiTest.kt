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
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import dev.karmakrafts.kcml.ir.k2.element.withIr
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@OptIn(ExperimentalCompilerApi::class)
class K2IrApiTest {
    @Test
    fun builtinTypesWrapCompilerTypes() {
        withIr("class Example") {
            val types = IrApi.builtinTypes
            val pairs = listOf(
                builtIns.anyType to types.anyType,
                builtIns.nothingType to types.nothingType,
                builtIns.unitType to types.unitType,
                builtIns.booleanType to types.booleanType,
                builtIns.charType to types.charType,
                builtIns.byteType to types.byteType,
                builtIns.shortType to types.shortType,
                builtIns.intType to types.intType,
                builtIns.longType to types.longType,
                builtIns.floatType to types.floatType,
                builtIns.doubleType to types.doubleType,
                builtIns.stringType to types.stringType
            )
            pairs.forEach { (expected, wrapped) -> assertSame(expected, wrapped.asK2IrType()) }
        }
    }

    @Test
    fun compilesAndRunsGeneratedAndRewrittenBodies() {
        compileIrFixture(
            """
                package fixture

                class Box(private val seed: Int) {
                    fun result(): Int = seed + 1
                }

                fun generated(): Int = -1
                fun rewritten(): Int = 2 + 1
                private fun decimal(tens: Int, ones: Int): Int = tens * 10 + ones
                fun transformed(): Int = -1
                val initialized: Int = 3
                fun projectedTypes(mixed: Map<String, *>?, all: Map<*, *>?) = Unit

                typealias Rows<T> = List<Array<T>>
                class Holder<out T : CharSequence>(val value: T) {
                    inner class Entry<U>(val item: U)
                }
                inline fun <reified T : CharSequence, U : T> generic(value: U): Array<T?> = arrayOf(value)
                val <T> T.identity: T get() = this
                fun projections(input: Array<in String>, output: Array<out CharSequence>) = Unit
                fun genericCalls(): String = Holder(generic<String, String>("generic").single()!!).value
                fun innerType(value: Holder<String>.Entry<Int>) = Unit
            """.trimIndent(), K2IrTestRegistrar::class.java
        ) { loader ->
            assertFailsWith<IllegalStateException> { IrApi.factory }
            val consumer = loader.loadClass("fixture.ConsumerKt")
            assertEquals(42, consumer.getMethod("generated").invoke(null))
            assertEquals(41, consumer.getMethod("rewritten").invoke(null))
            assertEquals(17, consumer.getMethod("transformed").invoke(null))
            assertEquals(53, consumer.getMethod("getInitialized").invoke(null))
            assertEquals("generic", consumer.getMethod("genericCalls").invoke(null))
        }
    }
}