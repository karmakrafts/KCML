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

import dev.karmakrafts.kcml.gradle.ir.IrNames.classDefaultType
import dev.karmakrafts.kcml.gradle.ir.IrNames.irType

internal val irClass: IrNode = IrNode(
    "IrClass",
    "declarations.IrClass",
    "A class-like declaration and its members.",
    "IrTypeParametersContainer",
    "IrDeclarationContainer",
    "IrClassifier",
    properties = listOf(
        symbol("IrClassSymbol"), IrProperty(
            "defaultType",
            irType,
            code("delegate.%M.asKcmlIrType(builtIns)", classDefaultType),
            doc = "The class type with its type parameters as arguments, including captured parameters where applicable."
        ), IrProperty(
            "superTypes",
            list(irType),
            code("delegate.superTypes.map { it.asKcmlIrType(builtIns) }"),
            code("delegate.superTypes = value.map { it.asK2IrType() }"),
            "Direct superclass and superinterface types, including their type arguments where applicable."
        )
    )
)