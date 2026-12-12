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

import com.squareup.kotlinpoet.ClassName
import dev.karmakrafts.kcml.gradle.ir.IrNames.api
import dev.karmakrafts.kcml.gradle.ir.IrNames.compilerIrPackage

internal val irBlockBody: IrNode = IrNode(
    "IrBlockBody",
    "expressions.IrBlockBody",
    "An executable body containing a list of statements.",
    "IrBody",
    properties = listOf(
        IrProperty(
            "statements",
            list(api("IrStatement")),
            code("delegate.statements.map { it.asKcmlIrElement(builtIns) as %T }", api("IrStatement")),
            code(
                """
                val statements = value.map { it.requireK2IrElement<%T>() }
                delegate.statements.clear()
                delegate.statements.addAll(statements)
            """.trimIndent(), ClassName(compilerIrPackage, "IrStatement")
            ),
            "Statements in execution order. The caller must ensure declarations have the correct parents."
        )
    )
)