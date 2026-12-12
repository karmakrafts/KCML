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

import dev.karmakrafts.kcml.gradle.ir.IrNames.expressionOrNull

internal val irField: IrNode = IrNode(
    "IrField",
    "declarations.IrField",
    "A field and its optional initializer expression.",
    "IrDeclaration",
    properties = listOf(
        symbol("IrFieldSymbol"), type("type", "The declared type of the value stored in this field."), IrProperty(
            "initializer",
            expressionOrNull,
            code("delegate.initializer?.expression?.asKcmlIrExpression(builtIns)"),
            code("delegate.initializer = value?.asK2IrExpressionBody(delegate)"),
            "The field's initializer expression, or null if none is present. Assigning null removes the initializer."
        )
    )
)