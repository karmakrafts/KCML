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

internal val irDeclarationContainer: IrNode = IrNode(
    "IrDeclarationContainer",
    "declarations.IrDeclarationContainer",
    "A node that directly contains declarations.",
    "IrElement",
    properties = listOf(
        read(
            "declarations",
            list(api("IrDeclaration")),
            "delegate.asKcmlIrDeclarations(builtIns)",
            "Declarations directly contained by this node, excluding declarations nested within its members."
        )
    )
)