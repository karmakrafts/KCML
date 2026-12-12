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

package dev.karmakrafts.kcml.api.extension.wasm

import dev.karmakrafts.kcml.api.backend.wasm.LateWasmBackend
import dev.karmakrafts.kcml.api.backend.wasm.WasmCodeGenerator
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.element.IrType
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class WasmCodeGenerationExtensionTest {
    private val originalType = unusedInterface<IrType>()
    private val expression = object : IrExpression {
        override var type: IrType = originalType
        override val startOffset: Int = 0
        override val endOffset: Int = 0
        override val children: List<IrElement> = emptyList()
    }
    private val call = unusedInterface<IrCall>()
    private val backend = unusedInterface<LateWasmBackend>()
    private val generator = unusedInterface<WasmCodeGenerator>()

    private inline fun <reified T : Any> unusedInterface(): T = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(T::class.java)
    ) { _, method, _ -> error("Unexpected access: ${method.name}") } as T

    @Test
    fun `can transform an element and continue normal generation`() {
        val replacementType = unusedInterface<IrType>()
        val extension = object : WasmCodeGenerationExtension {
            override val id: String = "test"
            override fun WasmCodeGenerator.process(element: IrElement): Boolean {
                assertSame(expression, element)
                (element as IrExpression).type = replacementType
                return false
            }
        }

        assertTrue(extension.shouldProcess(expression, backend))
        assertFalse(with(extension) { generator.process(expression) })
        assertSame(replacementType, expression.type)
    }

    @Test
    fun `can suppress normal generation for a non call expression`() {
        val extension = object : WasmCodeGenerationExtension {
            override val id: String = "test"
            override fun WasmCodeGenerator.process(element: IrElement): Boolean {
                assertSame(expression, element)
                return true
            }
        }

        assertTrue(with(extension) { generator.process(expression) })
    }

    @Test
    fun `intrinsics select only recognized calls through the general contract`() {
        var predicateCalls = 0
        val extension: WasmCodeGenerationExtension = object : WasmIntrinsicsExtension {
            override val id: String = "test"
            override fun shouldProcess(call: IrFunctionAccess, backend: LateWasmBackend): Boolean {
                predicateCalls++
                assertSame(this@WasmCodeGenerationExtensionTest.call, call)
                assertSame(this@WasmCodeGenerationExtensionTest.backend, backend)
                return false
            }

            override fun WasmCodeGenerator.process(call: IrFunctionAccess) {
                error("Unrecognized calls must not be processed")
            }
        }

        assertFalse(extension.shouldProcess(expression, backend))
        assertEquals(0, predicateCalls)
        assertFalse(extension.shouldProcess(call, backend))
        assertEquals(1, predicateCalls)
        assertFalse(with(extension) { generator.process(expression) })
    }

    @Test
    fun `intrinsics invoke the existing processor once and report handled`() {
        val functionAccess = unusedInterface<IrFunctionAccess>()
        var processedCalls = 0
        val extension: WasmCodeGenerationExtension = object : WasmIntrinsicsExtension {
            override val id: String = "test"
            override fun shouldProcess(call: IrFunctionAccess, backend: LateWasmBackend): Boolean = true

            override fun WasmCodeGenerator.process(call: IrFunctionAccess) {
                assertSame(functionAccess, call)
                processedCalls++
            }
        }

        assertTrue(extension.shouldProcess(functionAccess, backend))
        assertTrue(with(extension) { generator.process(functionAccess) })
        assertEquals(1, processedCalls)
    }
}