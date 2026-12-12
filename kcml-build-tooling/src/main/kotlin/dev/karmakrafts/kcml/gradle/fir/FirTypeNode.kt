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

package dev.karmakrafts.kcml.gradle.fir

import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import dev.karmakrafts.kcml.gradle.fir.FirNames.member
import dev.karmakrafts.kcml.gradle.fir.FirNames.typeRef

private val firProjections: ParameterizedTypeName = list(FirNames.firTypeProjection)

internal val firType: FirNode = FirNode(
    "FirType",
    typeRef("ConeKotlinType"),
    "A semantic FIR type, distinct from a syntax-level type reference.",
    parameter = "delegate",
    wrapperName = "K2TypeDelegate",
    dispatch = member("wrapK2FirType"),
    compareByIdentity = false,
    extraParents = listOf(FirNames.firTypeProjection),
    properties = listOf(
        FirProperty(
            "isMarkedNullable",
            BOOLEAN,
            "Whether the type is explicitly marked nullable. This is not a subtyping check.",
            code("delegate.%M", FirNames.isMarkedNullable)
        ), FirProperty(
            "typeArguments",
            firProjections,
            "Type arguments in declaration order, including stars.",
            code("delegate.typeArguments.map { it.%M() }", FirNames.wrapTypeProjection),
            defaultGetter = code("emptyList()")
        ), FirProperty(
            "isArray",
            BOOLEAN,
            "Whether this is a Kotlin array, including nullable, primitive, and unsigned arrays.",
            code("delegate.%M()", member("isKcmlArrayType"))
        ), FirProperty(
            "isStarProjected",
            BOOLEAN,
            "Whether any direct type argument is a star projection.",
            code("typeArguments.any { it == %T.Star }", FirNames.firTypeProjection),
            defaultGetter = code("typeArguments.any { it == %T.Star }", FirNames.firTypeProjection)
        )
    ),
    functions = listOf(
        FirFunction(
            "nullable",
            FirNames.firTypeName,
            "Returns this type with nullable outer nullability, leaving type arguments unchanged.",
            code("delegate.%M(true).%M()", member("withKcmlNullability"), FirNames.wrapType)
        ), FirFunction(
            "nonnull",
            FirNames.firTypeName,
            "Removes outer nullability without changing type arguments. For a type parameter, this does not create a definitely non-null type such as `T & Any`.",
            code("delegate.%M(false).%M()", member("withKcmlNullability"), FirNames.wrapType)
        ), FirFunction(
            "array",
            FirNames.firTypeName,
            "Wraps this type in a non-null generic [Array], preserving element nullability. Always adds a dimension, even to an existing array.",
            code(
                "delegate.%M(createPrimitiveArrayTypeIfPossible = false).%M()",
                FirNames.createArrayType,
                FirNames.wrapType
            )
        ), FirFunction(
            "arrayType",
            FirNames.firTypeName,
            "Returns this type unchanged if it is already an array, otherwise wraps it with [array].",
            code("if (isArray) this else array()"),
            hasDefault = true
        ), FirFunction(
            "elementType",
            FirNames.firTypeName.copy(nullable = true),
            "Returns the immediate array element type, `Any?` for `Array<*>`, or `null` if no array element type is available. Use [typeArguments] to inspect an explicit projection.",
            code("delegate.%M()?.%M()", member("kcmlArrayElementType"), FirNames.wrapType)
        ), FirFunction(
            "starProjected",
            FirNames.firTypeName,
            "Replaces all direct type arguments with stars without changing outer nullability.",
            code(
                "if (typeArguments.all { it == %T.Star }) this else withTypeArguments(typeArguments.map { %T.Star })",
                FirNames.firTypeProjection,
                FirNames.firTypeProjection
            ),
            hasDefault = true
        ), FirFunction(
            "withTypeArguments",
            FirNames.firTypeName,
            "Replaces the direct type arguments without changing the classifier or outer nullability. The number of argument slots must stay the same; callers must respect variance and bounds.",
            code("delegate.%M(arguments).%M()", member("withKcmlTypeArguments"), FirNames.wrapType),
            parameters = listOf(ParameterSpec.builder("arguments", firProjections).build())
        )
    )
)
