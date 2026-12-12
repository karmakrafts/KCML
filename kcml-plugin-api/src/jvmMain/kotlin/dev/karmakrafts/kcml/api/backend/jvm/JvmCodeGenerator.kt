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

package dev.karmakrafts.kcml.api.backend.jvm

import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import org.jetbrains.kotlin.backend.jvm.codegen.PromisedValue
import org.jetbrains.org.objectweb.asm.Type
import org.jetbrains.org.objectweb.asm.commons.InstructionAdapter

/** Generates JVM bytecode within the currently intercepted function body. */
@OnlyOn(JvmCompileTarget::class)
public interface JvmCodeGenerator {
    /** Late JVM backend available during bytecode generation. */
    public val backend: LateJvmBackend

    /** The compiler's shaded ASM adapter, not KCML's unshaded ASM API. */
    public val instructionAdapter: InstructionAdapter

    /**
     * Generates an expression, passing nested expressions through extensions as usual.
     * Generating the element currently being intercepted recurses.
     *
     * @param expression the IR expression to generate.
     * @return the generated value, which may defer emitting bytecode until consumed.
     */
    public fun generateExpression(expression: IrExpression): PromisedValue

    /** Emits [value] using the given JVM and Kotlin IR types. */
    public fun materialize(value: PromisedValue, jvmType: Type, irType: IrType, boxed: Boolean = false)

    /** Describes a value already emitted onto the JVM operand stack. */
    public fun materialValue(jvmType: Type, irType: IrType): PromisedValue
}