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

import dev.karmakrafts.kcml.api.ir.element.IrConstructor
import dev.karmakrafts.kcml.api.ir.element.IrEnumEntry
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrGetField
import dev.karmakrafts.kcml.api.ir.element.IrProperty
import dev.karmakrafts.kcml.api.ir.findChild
import dev.karmakrafts.kcml.api.ir.findContainingParent
import dev.karmakrafts.kcml.api.ir.getEnumConstant
import dev.karmakrafts.kcml.api.ir.getFunctionType
import dev.karmakrafts.kcml.api.ir.getKFunctionType
import dev.karmakrafts.kcml.api.ir.load
import dev.karmakrafts.kcml.api.ir.new
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.types.typeWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.jetbrains.kotlin.ir.expressions.IrGetField as CompilerIrGetField

class IrUtilsTest {
    @Test
    fun searchesInPreOrderAndFindsTheNearestContainer() = withIr(
        """
        class Container {
            fun outer(): Int {
                fun nested() = 1
                fun sibling() = 2
                return nested() + sibling()
            }
        }
        """.trimIndent()
    ) {
        val container = klass("Container").wrap<K2IrClass>()
        val outer = assertNotNull(container.findChild<IrFunction> { it.name == "outer" })
        assertSame(outer, outer.findChild<IrFunction>())
        val visited = mutableListOf<String?>()
        val nested = assertNotNull(outer.findChild<IrFunction> {
            visited.add(it.name)
            it !== outer
        })
        assertEquals(listOf<String?>("outer", "nested"), visited)
        assertEquals(container, nested.findContainingParent())
        assertEquals(file.wrap<K2IrFile>(), container.findContainingParent())
        assertNull(outer.findChild<IrEnumEntry>())
    }

    @Test
    fun resolvesEnumEntriesAndReadsValuesThroughStableSymbols() = withIr(
        "enum class Choice { FIRST, SECOND }; fun read(value: Choice) = value"
    ) {
        val choice = klass("Choice").wrap<K2IrClass>()
        val first = assertNotNull(choice.findChild<IrEnumEntry> { it.name == "FIRST" })
        assertEquals(first.symbol, choice.getEnumConstant("FIRST"))
        assertEquals(first.symbol, choice.symbol.getEnumConstant("FIRST"))
        assertFailsWith<IllegalArgumentException> { choice.symbol.getEnumConstant("MISSING") }
        val read = function("read").wrap<K2IrFunction<*>>()
        val value = read.parameters.single()
        for (load in listOf(value.load(factory), value.symbol.load(factory))) {
            assertEquals(value.type, load.type)
            assertEquals(value.symbol.asK2IrSymbol(), assertIs<IrGetValue>(load.asK2IrElement()).symbol)
        }
    }

    @Test
    fun readsInstanceFieldsThroughTypedFieldSymbols() = withIr(
        "class Container(val value: Int) { fun read() = value }"
    ) {
        val container = klass("Container").wrap<K2IrClass>()
        val property = assertNotNull(container.findChild<IrProperty> { it.name == "value" })
        val field = assertNotNull(property.backingField)
        val read = assertNotNull(container.findChild<IrFunction> { it.name == "read" })
        val receiver = read.parameters.single().symbol.load(factory)
        val load = assertIs<IrGetField>(field.symbol.load(receiver, factory))
        assertEquals(field.type, load.type)
        assertEquals(field.symbol, load.target)
        assertEquals(field, load.target.owner)
        assertSame(
            assertIs<IrGetValue>(receiver.asK2IrElement()), assertIs<CompilerIrGetField>(load.asK2IrElement()).receiver
        )
        assertFailsWith<IllegalArgumentException> { field.symbol.load(factory = factory) }
    }

    @Test
    fun constructsGenericClassWithNamedArgumentsAndAnOmittedDefault() = withIr(
        "class PairBox<A, B>(val left: A, val right: B, val count: Int = 1)"
    ) {
        val box = klass("PairBox").wrap<K2IrClass>()
        val constructor = box.declarations.filterIsInstance<IrConstructor>().single()
        val left = factory.createConstant("item")
        val right = factory.createConstant(2)
        val types = linkedMapOf("B" to right.type, "A" to left.type)
        val values = linkedMapOf("right" to right, "left" to left)
        val call = constructor.symbol.new(types, values, factory)
        assertTrue(call.isConstructorCall)
        assertEquals(constructor.symbol, call.target)
        assertEquals(listOf(left.type, right.type), call.typeArguments)
        assertEquals(listOf(left, right, null), call.arguments)
        assertEquals(klass("PairBox").typeWith(builtIns.stringType, builtIns.intType), call.type.asK2IrType())
        assertFailsWith<IllegalStateException> { constructor.new(mapOf("A" to left.type), values, factory) }
        assertFailsWith<IllegalStateException> { constructor.new(types, values + ("typo" to left), factory) }
        assertFailsWith<IllegalArgumentException> { constructor.new(types, mapOf("right" to right), factory) }
    }

    @Test
    fun synthesizesFunctionTypesFromRegularParametersOnly() = withIr(
        """
        class Member {
            fun String.convert(count: Int): Long = count.toLong()
        }
        fun zero(): String = ""
        """.trimIndent()
    ) {
        val member = klass("Member").wrap<K2IrClass>()
        val convert = assertNotNull(member.findChild<IrFunction> { it.name == "convert" })
        val zero = function("zero").wrap<K2IrFunction<*>>()
        assertEquals(
            builtIns.functionN(1).typeWith(builtIns.intType, builtIns.longType),
            convert.getFunctionType(factory).asK2IrType()
        )
        assertEquals(
            builtIns.kFunctionN(1).typeWith(builtIns.intType, builtIns.longType),
            convert.getKFunctionType(factory).asK2IrType()
        )
        assertEquals(builtIns.functionN(0).typeWith(builtIns.stringType), zero.getFunctionType(factory).asK2IrType())
        assertEquals(builtIns.kFunctionN(0).typeWith(builtIns.stringType), zero.getKFunctionType(factory).asK2IrType())
    }
}