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

import com.squareup.kotlinpoet.STRING
import dev.karmakrafts.kcml.gradle.ir.IrNames.api
import dev.karmakrafts.kcml.gradle.ir.IrNames.declarations

internal val irDeclaration: IrNode = IrNode(
    "IrDeclaration",
    "declarations.IrDeclaration",
    "A declaration with stable symbol identity. [origin] is a host-defined label.",
    "IrStatement",
    "IrAnnotationContainer",
    properties = listOf(
        IrProperty(
            "name",
            STRING.copy(nullable = true),
            code("(delegate as? %T)?.name?.asString()", declarations("IrDeclarationWithName")),
            doc = "The compiler-reported name, or null for declarations that do not have a name."
        ), symbol("IrDeclarationSymbol", "asKcmlIrDeclarationSymbol"), read(
            "qualifiedName",
            STRING.copy(nullable = true),
            "delegate.qualifiedNameOrNull()",
            "The fully qualified name, or null for declarations without one."
        ), read(
            "parent",
            api("IrElement").copy(nullable = true),
            "delegate.readParentOrNull()?.asKcmlIrElement(builtIns)",
            "The enclosing IR node that owns this declaration, or null if its parent has not been set."
        ), read(
            "origin", STRING, "delegate.origin.toString()", "A host-defined label describing the declaration's origin."
        )
    )
)