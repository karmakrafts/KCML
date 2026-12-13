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

package dev.karmakrafts.kcml.api.extension.llvm

import dev.karmakrafts.kcml.api.backend.llvm.LateNativeBackend
import dev.karmakrafts.kcml.api.backend.llvm.NativeCodeGenerator
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.element.IrType
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretCPointer
import llvm.LLVMValueRef
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class NativeCodeGenerationExtensionTest {
    private fun type(): IrType = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(IrType::class.java)
    ) { _, method, _ -> error("Unexpected type access: ${method.name}") } as IrType

    private val expression = object : IrExpression {
        override val startOffset: Int? = null
        override val endOffset: Int? = null
        override val children: List<IrElement> = emptyList()
        override var type: IrType = type()
    }

    private fun call(isConstructor: Boolean): IrCall = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(IrCall::class.java)
    ) { _, method, _ ->
        when (method.name) {
            "isConstructorCall" -> isConstructor
            else -> error("Unexpected call access: ${method.name}")
        }
    } as IrCall

    private val call = call(isConstructor = false)
    private val backend = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(LateNativeBackend::class.java)
    ) { _, method, _ -> error("Unexpected backend access: ${method.name}") } as LateNativeBackend

    private fun generator(onEvaluateArgs: (IrFunctionAccess) -> Unit = {}): NativeCodeGenerator {
        return Proxy.newProxyInstance(
            javaClass.classLoader, arrayOf(NativeCodeGenerator::class.java)
        ) { _, method, args ->
            when (method.name) {
                "getBackend" -> backend
                "evaluateExplicitArgs" -> {
                    onEvaluateArgs(args[0] as IrFunctionAccess)
                    emptyList<LLVMValueRef>()
                }

                else -> error("Unexpected generator access: ${method.name}")
            }
        } as NativeCodeGenerator
    }

    @Test
    fun `can transform an element and continue normal generation`() {
        val replacementType = type()
        val extension = object : NativeCodeGenerationExtension {
            override val id: String = "test"
            override fun NativeCodeGenerator.process(element: IrElement): LLVMValueRef? {
                assertSame(expression, element)
                (element as IrExpression).type = replacementType
                return null
            }
        }

        assertTrue(extension.shouldProcess(expression, backend))
        assertNull(with(extension) { generator().process(expression) })
        assertSame(replacementType, expression.type)
    }

    @Test
    fun `intrinsics select only recognized calls through the general contract`() {
        var predicateCalls = 0
        val extension: NativeCodeGenerationExtension = object : NativeIntrinsicsExtension {
            override val id: String = "test"
            override fun shouldProcess(call: IrCall, backend: LateNativeBackend): Boolean {
                predicateCalls++
                assertSame(this@NativeCodeGenerationExtensionTest.call, call)
                assertSame(this@NativeCodeGenerationExtensionTest.backend, backend)
                return false
            }

            override fun NativeCodeGenerator.process(call: IrCall, args: List<LLVMValueRef>): LLVMValueRef {
                error("Unrecognized calls must not be processed")
            }
        }

        assertFalse(extension.shouldProcess(expression, backend))
        val constructorCall = call(isConstructor = true)
        assertFalse(extension.shouldProcess(constructorCall, backend))
        assertEquals(0, predicateCalls)
        assertFalse(extension.shouldProcess(call, backend))
        assertEquals(1, predicateCalls)
        assertNull(with(extension) { generator().process(expression) })
        assertNull(with(extension) { generator().process(constructorCall) })
    }

    @Test
    fun `intrinsics evaluate arguments once before invoking the existing processor`() {
        val events = ArrayList<String>()
        val result = checkNotNull(interpretCPointer<llvm.LLVMOpaqueValue>(1L))
        val extension: NativeCodeGenerationExtension = object : NativeIntrinsicsExtension {
            override val id: String = "test"
            override fun shouldProcess(call: IrCall, backend: LateNativeBackend): Boolean = true

            override fun NativeCodeGenerator.process(call: IrCall, args: List<LLVMValueRef>): LLVMValueRef {
                assertSame(this@NativeCodeGenerationExtensionTest.call, call)
                assertTrue(args.isEmpty())
                events += "process"
                return result
            }
        }
        val generator = generator { element ->
            assertSame(call, element)
            events += "arguments"
        }

        assertTrue(extension.shouldProcess(call, backend))
        assertSame(result, with(extension) { generator.process(call) })
        assertEquals(listOf("arguments", "process"), events)
    }
}