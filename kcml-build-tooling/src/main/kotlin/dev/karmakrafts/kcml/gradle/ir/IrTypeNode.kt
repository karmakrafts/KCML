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
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MAP
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import dev.karmakrafts.kcml.gradle.ir.IrNames.symbolType
import dev.karmakrafts.kcml.gradle.ir.IrNames.typeArgument
import dev.karmakrafts.kcml.gradle.ir.IrNames.typeParameter

internal val irType: IrNode = IrNode(
    "IrType", null, "A Kotlin IR type. [isNullable] means this type accepts null.", properties = listOf(
        IrProperty("isNullable", BOOLEAN, doc = "Whether this type accepts null."), IrProperty(
            "isArray", BOOLEAN, doc = "Whether this is a Kotlin array type, including nullable and specialized arrays."
        ), IrProperty(
            "isStarProjected",
            BOOLEAN,
            doc = "Whether any direct type argument is a star projection (`*`). Nested arguments are not inspected."
        ), IrProperty(
            "classifier",
            symbolType("IrClassifierSymbol").copy(nullable = true),
            doc = "The symbol of the class or type parameter referred to by this type, if available."
        ), IrProperty(
            "typeParameter",
            typeParameter.copy(nullable = true),
            doc = "The referenced generic parameter for a type such as `T` or `T?`, or null for a class type such as `List<T>` or `String`."
        ), IrProperty(
            "typeArguments",
            list(typeArgument),
            doc = "Direct type arguments in compiler order, including variance and star projections."
        ), IrProperty(
            "typeParameters",
            list(typeParameter),
            doc = "The class parameters for the type's argument slots, including captured outer parameters. Empty when there is no bound class classifier."
        )
    ), functions = listOf(
        FunSpec.builder("nullable")
            .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
            .returns(IrNames.irType)
            .addKdoc("Returns the nullable form of this type without modifying it. Calling this again does not add another layer of nullability.")
            .build(),
        FunSpec.builder("array").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(IrNames.irType).addKdoc(
            "Returns a non-null Kotlin [Array] with this type as its element type.\n" + "Element nullability is preserved, and primitive element types use the generic [Array] rather than a specialized primitive array."
        ).build(),
        FunSpec.builder("elementType")
            .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
            .returns(IrNames.irType.copy(nullable = true))
            .addKdoc(
                "Returns the immediate element type of this array, or null if this is not an array.\n" + "For a star-projected array, returns the nullable form of [Any]."
            )
            .build(),
        FunSpec.builder("arrayType").addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT).returns(IrNames.irType).addKdoc(
            "Returns this type unchanged if it is already an array, preserving its nullability.\n" + "Otherwise, returns the same type as [array]. Use [array] to add another dimension to an existing array."
        ).build(),
        FunSpec.builder("starProjected")
            .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
            .returns(IrNames.irType)
            .addKdoc(
                "Returns this type with every direct type argument replaced by a star projection (`*`), preserving nullability.\n" + "Returns this type unchanged if it has no type arguments or all of them are already stars."
            )
            .build(),
        FunSpec.builder("withTypeArguments")
            .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
            .returns(IrNames.irType)
            .addParameter("arguments", list(typeArgument))
            .addKdoc(
                "Returns a new instantiation with the given direct [arguments], preserving the classifier and nullability.\n" + "For example, use [IrClass.defaultType] for a generic class and pass concrete projections. " + "The number of slots must not change. Callers must respect variance and upper bounds."
            )
            .build(),
        FunSpec.builder("substitute")
            .addModifiers(KModifier.PUBLIC, KModifier.ABSTRACT)
            .returns(IrNames.irType)
            .addParameter("arguments", MAP.parameterizedBy(typeParameter, IrNames.irType))
            .addKdoc(
                "Replaces references to the specified parameters with their corresponding types, including in nested arguments.\n" + "Parameters not in [arguments] are left alone. Substitution uses declaration identity rather than names."
            )
            .build()
    )
)