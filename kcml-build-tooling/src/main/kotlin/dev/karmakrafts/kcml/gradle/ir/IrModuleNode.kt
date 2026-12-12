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

internal val irModule: IrNode = IrNode(
    "IrModule",
    "declarations.IrModuleFragment",
    "The current compilation's IR module.",
    "IrElement",
    properties = listOf(
        read("name", STRING, "delegate.name.asString()", "The module name reported by the compiler."), read(
            "files",
            list(api("IrFile")),
            "delegate.files.map { K2IrFile(it, builtIns) }",
            "The IR files contained in this module."
        )
    )
)