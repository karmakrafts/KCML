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

import dev.karmakrafts.kcml.gradle.ir.IrNames.irType

internal val irMemberAccess: IrNode = IrNode(
    "IrMemberAccess",
    "expressions.IrMemberAccessExpression",
    "An access to a callable, including calls and callable references represented as member accesses.",
    "IrExpression",
    properties = listOf(
        symbolReference(
            "target",
            "IrCallableSymbol",
            "The symbol of the callable this access refers to.",
            wrap = "asKcmlIrCallableSymbol"
        ), IrProperty(
            "typeArguments",
            list(irType.copy(nullable = true)),
            code("delegate.typeArguments.map { it?.asKcmlIrType(builtIns) }"),
            code(
                """
            require(value.size == delegate.typeArguments.size) { %S }
            val arguments = value.map { it?.asK2IrType() }
            arguments.forEachIndexed { index, argument -> delegate.typeArguments[index] = argument }
        """.trimIndent(), "The replacement must have the same number of type argument slots"
            ),
            "Type argument slots in compiler order, including inferred types. Null denotes an unset slot, not a star projection.\n" + "For constructors, class arguments precede constructor arguments. Replacements preserve slot count and do not update the expression's type."
        )
    ),
    compilerHasTypeParameter = true
)