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

import dev.karmakrafts.kcml.gradle.ir.IrNames.typeParameter

internal val irTypeParametersContainer: IrNode = IrNode(
    "IrTypeParametersContainer",
    "declarations.IrTypeParametersContainer",
    "A declaration that owns generic type parameters.",
    "IrDeclaration",
    properties = listOf(
        IrProperty(
            "typeParameters",
            list(typeParameter),
            code("delegate.typeParameters.map { K2IrTypeParameter(it, builtIns) }"),
            doc = "Type parameters declared directly on this declaration, in declaration order. Does not include parameters from enclosing declarations."
        )
    )
)