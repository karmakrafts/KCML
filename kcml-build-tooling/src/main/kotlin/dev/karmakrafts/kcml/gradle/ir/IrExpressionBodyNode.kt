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

import dev.karmakrafts.kcml.gradle.ir.IrNames.expression
import dev.karmakrafts.kcml.gradle.ir.IrNames.expressions

internal val irExpressionBody: IrNode = IrNode(
    "IrExpressionBody",
    "expressions.IrExpressionBody",
    "An executable body containing a single expression.",
    "IrBody",
    properties = listOf(
        IrProperty(
            "expression",
            expression,
            code("delegate.expression.asKcmlIrExpression(builtIns)"),
            code("delegate.expression = value.requireK2IrElement<%T>()", expressions("IrExpression")),
            "The single expression that makes up this body."
        )
    )
)