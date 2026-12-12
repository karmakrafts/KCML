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

internal val irFile: IrNode = IrNode(
    "IrFile",
    "declarations.IrFile",
    "An IR file with its compiler-reported path and Kotlin package.",
    "IrDeclarationContainer",
    "IrAnnotationContainer",
    properties = listOf(
        symbol("IrFileSymbol"), read(
            "path",
            STRING,
            "delegate.fileEntry.name",
            "The source path reported by the compiler; it need not be absolute."
        ), read(
            "packageName",
            STRING,
            "delegate.packageFqName.asString()",
            "The fully qualified Kotlin package name, or an empty string for the root package."
        )
    )
)