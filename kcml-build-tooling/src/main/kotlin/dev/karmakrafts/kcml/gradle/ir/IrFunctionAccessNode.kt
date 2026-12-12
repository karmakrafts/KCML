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

package dev.karmakrafts.kcml.gradle.ir

import com.squareup.kotlinpoet.BOOLEAN
import dev.karmakrafts.kcml.gradle.ir.IrNames.expressionOrNull
import dev.karmakrafts.kcml.gradle.ir.IrNames.expressions

internal val irFunctionAccess: IrNode = IrNode(
    "IrFunctionAccess",
    "expressions.IrFunctionAccessExpression",
    "An invocation of a function or constructor, including constructor delegation.",
    "IrMemberAccess",
    properties = listOf(
        symbolReference("target", "IrFunctionSymbol", "The symbol of the function or constructor being invoked."),
        IrProperty(
            "isConstructorCall",
            BOOLEAN,
            code("delegate !is %T", expressions("IrCall")),
            doc = "Whether this call constructs an instance or delegates to another constructor."
        ),
        IrProperty(
            "arguments",
            list(expressionOrNull),
            code("delegate.arguments.map { it?.asKcmlIrExpression(builtIns) }"),
            code(
                """
            require(value.size == delegate.arguments.size) { %S }
            val arguments = value.map { it?.requireK2IrElement<%T>() }
            arguments.forEachIndexed { index, argument -> delegate.arguments[index] = argument }
        """.trimIndent(), "The replacement must have the same number of argument slots", expressions("IrExpression")
            ),
            "Argument slots in parameter order, including receivers and context arguments. Null denotes an unset slot. " + "A replacement list must preserve the number of slots."
        )
    )
)