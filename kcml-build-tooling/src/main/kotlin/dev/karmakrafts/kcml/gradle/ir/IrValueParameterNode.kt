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
import dev.karmakrafts.kcml.gradle.ir.IrNames.irParameterKind
import dev.karmakrafts.kcml.gradle.ir.IrNames.member

internal val irValueParameter: IrNode = IrNode(
    "IrValueParameter",
    "declarations.IrValueParameter",
    "A function parameter and its optional default expression.",
    "IrValueDeclaration",
    properties = listOf(
        symbol("IrValueParameterSymbol"), IrProperty(
            "kind",
            irParameterKind,
            code("delegate.%M()", member("asKcmlIrParameterKind")),
            doc = "The parameter's role: dispatch receiver, extension receiver, context parameter, or regular value parameter."
        ), IrProperty(
            "defaultValue",
            expressionOrNull,
            code("delegate.defaultValue?.expression?.asKcmlIrExpression(builtIns)"),
            code("delegate.defaultValue = value?.asK2IrExpressionBody(delegate)"),
            "The default argument expression stored on this parameter, or null if none is present. Assigning null removes it."
        )
    )
)