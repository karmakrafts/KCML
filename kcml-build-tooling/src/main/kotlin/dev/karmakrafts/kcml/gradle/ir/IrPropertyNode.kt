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

import dev.karmakrafts.kcml.gradle.ir.IrNames.api

internal val irProperty: IrNode = IrNode(
    "IrProperty",
    "declarations.IrProperty",
    "A property with optional accessor and backing field declarations. Generic property parameters are available on its accessors.",
    "IrDeclaration",
    properties = listOf(
        symbol("IrPropertySymbol"), read(
            "getter",
            api("IrFunction").copy(nullable = true),
            "delegate.getter?.let { K2IrFunction(it, builtIns) }",
            "The getter declaration, or null if no getter is present in the IR."
        ), read(
            "setter",
            api("IrFunction").copy(nullable = true),
            "delegate.setter?.let { K2IrFunction(it, builtIns) }",
            "The setter declaration, or null if no setter is present in the IR, as for a read-only property."
        ), read(
            "backingField",
            api("IrField").copy(nullable = true),
            "delegate.backingField?.let { K2IrField(it, builtIns) }",
            "The backing field declaration, or null if this property has no backing field."
        )
    )
)