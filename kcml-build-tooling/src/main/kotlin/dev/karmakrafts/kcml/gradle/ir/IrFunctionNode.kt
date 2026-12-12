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
import dev.karmakrafts.kcml.gradle.ir.IrNames.api
import dev.karmakrafts.kcml.gradle.ir.IrNames.declarations
import dev.karmakrafts.kcml.gradle.ir.IrNames.expressions
import dev.karmakrafts.kcml.gradle.ir.IrNames.patchParents

internal val irFunction: IrNode = IrNode(
    "IrFunction",
    "declarations.IrFunction",
    "A function or constructor. [parameters] includes receivers and context parameters.",
    "IrTypeParametersContainer",
    "IrReturnTarget",
    properties = listOf(
        symbol("IrFunctionSymbol"), IrProperty(
            "isConstructor",
            BOOLEAN,
            code("delegate is %T", declarations("IrConstructor")),
            doc = "Whether this function is a constructor."
        ), type("returnType", "The callable's declared return type."), read(
            "parameters",
            list(api("IrValueParameter")),
            "delegate.parameters.map { K2IrValueParameter(it, builtIns) }",
            "Value parameters in compiler order, including dispatch and extension receivers and context parameters when present."
        ), IrProperty(
            "body",
            api("IrBody").copy(nullable = true),
            code("delegate.body?.asKcmlIrBody(builtIns)"),
            code(
                "delegate.body = value?.requireK2IrElement<%T>()?.%M(delegate)", expressions("IrBody"), patchParents
            ),
            "The callable's executable body, or null if absent, as in an abstract function. Assigning null removes the body."
        )
    )
)