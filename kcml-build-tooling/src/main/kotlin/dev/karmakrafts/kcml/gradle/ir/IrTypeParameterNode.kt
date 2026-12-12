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
import com.squareup.kotlinpoet.INT
import dev.karmakrafts.kcml.gradle.ir.IrNames.api
import dev.karmakrafts.kcml.gradle.ir.IrNames.irType
import dev.karmakrafts.kcml.gradle.ir.IrNames.typeParameterDefaultType

internal val irTypeParameter: IrNode = IrNode(
    "IrTypeParameter",
    "declarations.IrTypeParameter",
    "A generic type parameter declaration.",
    "IrDeclaration",
    "IrClassifier",
    properties = listOf(
        symbol("IrTypeParameterSymbol"),
        IrProperty(
            "index", INT, code("delegate.index"), doc = "The parameter's index reported by the host compiler."
        ),
        IrProperty(
            "variance",
            api("IrVariance"),
            code("delegate.variance.asKcmlIrVariance()"),
            doc = "The declaration-site variance."
        ),
        IrProperty("isReified", BOOLEAN, code("delegate.isReified"), doc = "Whether the parameter is reified."),
        IrProperty(
            "upperBounds",
            list(irType),
            code("delegate.superTypes.map { it.asKcmlIrType(builtIns) }"),
            code("delegate.superTypes = value.map { it.asK2IrType() }"),
            "The upper bounds, which may reference other in-scope type parameters."
        ),
        IrProperty(
            "defaultType",
            irType,
            code("delegate.%M.asKcmlIrType(builtIns)", typeParameterDefaultType),
            doc = "A type referring to this parameter, rather than to any of its bounds."
        )
    )
)