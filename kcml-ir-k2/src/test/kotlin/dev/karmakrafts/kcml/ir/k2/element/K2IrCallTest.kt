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
import dev.karmakrafts.kcml.api.ir.getAnnotationValue
import dev.karmakrafts.kcml.api.ir.getAnnotationValues
import dev.karmakrafts.kcml.api.ir.getAnnotations
import dev.karmakrafts.kcml.api.ir.getEnumAnnotationValue
import dev.karmakrafts.kcml.api.ir.getRawAnnotationValue
import dev.karmakrafts.kcml.api.ir.getTargetAnnotation
import dev.karmakrafts.kcml.api.ir.hasAnnotation
import dev.karmakrafts.kcml.api.ir.hasTargetAnnotation
import dev.karmakrafts.kcml.ir.k2.K2IrApi
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrDelegatingConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrReturn
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import dev.karmakrafts.kcml.api.ir.element.IrFunction as KcmlIrFunction

class K2IrCallTest {
    private enum class TestChoice { FIRST, SECOND }

    @Test
    fun readsAnnotationArgumentsThroughStandaloneApi() = withIr(
        """
        enum class Choice { FIRST, SECOND }
        annotation class Options(val name: String, val kind: Choice, val numbers: IntArray, val defaulted: Int = 8)
        @Options(kind = Choice.SECOND, numbers = [2, 4], name = "sample")
        fun sample() = Unit
        fun caller() { sample() }
        """.trimIndent()
    ) {
        val declaration = assertIs<KcmlIrFunction>(function("sample").asKcmlIrElement(builtIns))
        val caller = assertIs<IrBlockBody>(function("caller").body)
        val call = assertIs<IrCall>(caller.statements.single()).wrap<K2IrCall>()
        assertTrue(declaration.hasAnnotation("Options"))
        assertFalse(declaration.hasAnnotation("Unrelated.Options"))
        assertTrue(call.hasTargetAnnotation("Options"))
        assertFalse(call.hasTargetAnnotation("Unrelated.Options"))
        assertEquals(declaration.getAnnotations("Options").single(), call.getTargetAnnotation("Options"))
        assertEquals("sample", declaration.getAnnotationValue<String>("Options", "name"))
        assertEquals(TestChoice.SECOND, declaration.getEnumAnnotationValue<TestChoice>("Options", "kind"))
        assertEquals(listOf(2, 4), declaration.getAnnotationValues<Int>("Options", "numbers"))
        assertEquals(listOf(null, null), declaration.getAnnotationValues<String>("Options", "numbers"))
        assertNull(declaration.getRawAnnotationValue("Options", "defaulted"))
        assertNull(declaration.getRawAnnotationValue("Options", "missing"))
        assertNull(declaration.getRawAnnotationValue("Options", "name", 1))
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    @Test
    fun wrapsDelegatingConstructorAccess() = withIr(
        """
        open class Base(val value: Int)
        class Derived : Base(7)
        """.trimIndent()
    ) {
        val constructor = klass("Derived").declarations.filterIsInstance<IrConstructor>().single()
        val body = assertIs<IrBlockBody>(constructor.body)
        val call = body.statements.filterIsInstance<IrDelegatingConstructorCall>().single()
        val wrapped = call.wrap<K2IrFunctionAccess<*>>()
        assertTrue(wrapped.isConstructorCall)
        assertSame(call.symbol, wrapped.target.asK2IrSymbol())
        val replacement = factory.createConstant(9)
        wrapped.arguments = listOf(replacement)
        assertSame(replacement.requireK2IrElement<IrExpression>(), call.arguments.single())
    }

    @Test
    fun editsReturnAndInitializerWithBuiltInsOnly() = withIr("fun sample(): Int { val local = 7; return local }") {
        val lateFactory = K2IrApi(builtIns).factory
        val function = function("sample")
        val body = assertIs<IrBlockBody>(function.body)
        val variable = assertIs<IrVariable>(body.statements.first())
        val returnExpression = assertIs<IrReturn>(body.statements.last())
        val wrappedVariable = variable.wrap<K2IrVariable>()
        val wrappedReturn = returnExpression.wrap<K2IrReturn>()
        val initializer = lateFactory.createConstant(9)
        val returnValue = lateFactory.createConstant(11)

        wrappedVariable.initializer = null
        assertNull(variable.initializer)
        wrappedVariable.initializer = initializer
        wrappedReturn.value = returnValue
        assertSame(initializer.requireK2IrElement<IrExpression>(), variable.initializer)
        assertSame(returnValue.requireK2IrElement<IrExpression>(), returnExpression.value)
        assertEquals(IrApi.builtinTypes.intType, initializer.type)
        val wrappedFunction = assertIs<KcmlIrFunction>(function.asKcmlIrElement(builtIns))
        val synthesizedReturn =
            assertIs<K2IrReturn>(lateFactory.createReturn(wrappedFunction, lateFactory.createConstant(12)))
        val synthesizedBody = assertIs<K2IrBlockBody>(lateFactory.createBlockBody(listOf(synthesizedReturn)))
        assertEquals(synthesizedReturn, synthesizedBody.statements.single())
        assertFailsWith<IllegalStateException> { lateFactory.builtInsFinder }
    }

    @Test
    fun preservesArgumentSlotsIncludingOmittedDefaults() {
        withIr(
            """
            fun add(first: Int, second: Int = 2): Int = first + second
            fun sample(): Int { return add(7) }
        """.trimIndent()
        ) {
            val body = assertIs<IrBlockBody>(function("sample").body)
            val call = assertIs<IrCall>(assertIs<IrReturn>(body.statements.single()).value)
            val wrapped = call.wrap<K2IrCall>()
            val explicit = assertNotNull(call.arguments[0]).wrap<K2IrConstant>()
            assertEquals(7, explicit.value)
            assertSame(function("add").symbol, wrapped.target.asK2IrSymbol())
            assertEquals(listOf(explicit, null), wrapped.arguments)
            assertEquals(listOf(explicit), wrapped.children)

            val arguments = wrapped.arguments
            val replacement = factory.createConstant(9)
            try {
                assertFailsWith<IllegalArgumentException> { wrapped.arguments = listOf(replacement) }
                assertEquals(arguments, wrapped.arguments)
                wrapped.arguments = listOf(replacement, null)
                assertSame(replacement.requireK2IrElement<IrExpression>(), call.arguments[0])
                assertNull(call.arguments[1])
                assertEquals(listOf(replacement), wrapped.children)
            }
            finally {
                wrapped.arguments = arguments
            }
        }
    }
}