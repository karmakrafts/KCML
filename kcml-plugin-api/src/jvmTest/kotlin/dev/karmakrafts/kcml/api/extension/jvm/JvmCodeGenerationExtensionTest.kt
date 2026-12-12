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

package dev.karmakrafts.kcml.api.extension.jvm

import dev.karmakrafts.kcml.api.backend.jvm.JvmCodeGenerator
import dev.karmakrafts.kcml.api.backend.jvm.LateJvmBackend
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.element.IrType
import org.jetbrains.kotlin.backend.jvm.codegen.PromisedValue
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class JvmCodeGenerationExtensionTest {
    private val expression = object : IrExpression {
        override val startOffset: Int = 0
        override val endOffset: Int = 0
        override val children: List<IrElement> = emptyList()
        override lateinit var type: IrType
    }
    private val call =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(IrFunctionAccess::class.java)) { _, method, _ ->
            error("Unexpected call access: ${method.name}")
        } as IrFunctionAccess
    private val backend = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(LateJvmBackend::class.java)
    ) { _, method, _ -> error("Unexpected backend access: ${method.name}") } as LateJvmBackend
    private val generator = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(JvmCodeGenerator::class.java)
    ) { _, method, _ -> error("Unexpected generator access: ${method.name}") } as JvmCodeGenerator

    @Test
    fun `can transform an element and continue normal generation`() {
        val newType = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(IrType::class.java)) { _, method, _ ->
            error("Unexpected type access: ${method.name}")
        } as IrType
        val extension = object : JvmCodeGenerationExtension {
            override val id: String = "test"
            override fun JvmCodeGenerator.process(element: IrElement): PromisedValue? {
                assertSame(expression, element)
                (element as IrExpression).type = newType
                return null
            }
        }

        assertTrue(extension.shouldProcess(expression, backend))
        assertNull(with(extension) { generator.process(expression) })
        assertSame(newType, expression.type)
    }

    @Test
    fun `intrinsics reject non calls without consulting the call predicate`() {
        var predicateCalls = 0
        val extension: JvmCodeGenerationExtension = object : JvmIntrinsicsExtension {
            override val id: String = "test"
            override fun shouldProcess(call: IrFunctionAccess, backend: LateJvmBackend): Boolean {
                predicateCalls++
                assertSame(this@JvmCodeGenerationExtensionTest.call, call)
                assertSame(this@JvmCodeGenerationExtensionTest.backend, backend)
                return false
            }

            override fun JvmCodeGenerator.process(call: IrFunctionAccess): PromisedValue {
                error("Unrecognized calls must not be processed")
            }
        }

        assertFalse(extension.shouldProcess(expression, backend))
        assertEquals(0, predicateCalls)
        assertNull(with(extension) { generator.process(expression) })
        assertFalse(extension.shouldProcess(call, backend))
        assertEquals(1, predicateCalls)
    }

    @Test
    fun `late extensions have a no op initialization default`() {
        val extension = object : LateJvmExtension {
            override val id: String = "test"
        }
        extension.init(backend)
    }
}