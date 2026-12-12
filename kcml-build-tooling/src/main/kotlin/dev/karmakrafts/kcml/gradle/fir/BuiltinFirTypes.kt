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

import com.squareup.kotlinpoet.CodeBlock

private fun builtinType(
    name: String,
    classId: CodeBlock = code("%T.%N", FirNames.standardClassIds, name),
    arity: Int = 0,
    nullable: Boolean = false
): FirProperty {
    val arguments = CodeBlock.builder().apply {
        if (arity > 0) add("Array<%T>(%L) { %T }", FirNames.coneProjection, arity, FirNames.coneStar)
        if (nullable) add(if (arity > 0) ", isMarkedNullable = true" else "isMarkedNullable = true")
    }.build()
    val propertyName = if (nullable) "nullable$name" else name.replaceFirstChar { it.lowercaseChar() }
    val classifier = name.replace("MapEntry", "Map.Entry")
    val projections = if (arity > 0) List(arity) { "*" }.joinToString(", ", "<", ">") else ""
    val suffix = if (nullable) "?" else ""
    return FirProperty(
        "${propertyName}Type",
        FirNames.firTypeName,
        "The FIR type for `$classifier$projections$suffix`.",
        code("%L.%M(%L)::%M", classId, FirNames.constructClassLikeType, arguments, FirNames.wrapType)
    )
}

internal val builtinFirTypes: FirInterface = FirInterface(
    FirNames.builtinFirTypes,
    "Common Kotlin types. Generic entries are star-projected; use [FirType.withTypeArguments] to specialize them. " + "Types are non-null unless named otherwise. Availability still depends on the compilation target and dependencies.",
    properties = buildList {
        addAll(
            listOf(
                "Any", "Nothing", "Unit", "String", "CharSequence", "Number", "Throwable", "Annotation", "Cloneable"
            ).map { builtinType(it) })
        add(builtinType("Any", nullable = true))
        add(builtinType("Nothing", nullable = true))
        for ((element, arrayMap) in listOf(
            listOf(
                "Boolean", "Char", "Byte", "Short", "Int", "Long", "Float", "Double"
            ) to "primitiveArrayTypeByElementType",
            listOf("UByte", "UShort", "UInt", "ULong") to "unsignedArrayTypeByElementType"
        )) {
            for (name in element) {
                add(builtinType(name))
                add(
                    builtinType(
                        "${name}Array",
                        code(
                            "%T.%N.getValue(%T.%N)",
                            FirNames.standardClassIds,
                            arrayMap,
                            FirNames.standardClassIds,
                            name
                        )
                    )
                )
            }
        }
        addAll(
            listOf(
                "Array",
                "Comparable",
                "Enum",
                "EnumEntries",
                "Function",
                "Result",
                "Sequence",
                "Iterable",
                "Iterator",
                "Collection",
                "List",
                "ListIterator",
                "Set",
                "MutableIterable",
                "MutableIterator",
                "MutableCollection",
                "MutableList",
                "MutableListIterator",
                "MutableSet",
                "KClass",
                "KCallable",
                "KFunction",
                "KProperty",
                "Continuation"
            ).map { builtinType(it, arity = 1) })
        addAll(listOf("Map", "MapEntry", "MutableMap", "MutableMapEntry").map { builtinType(it, arity = 2) })
        addAll(listOf("IntRange", "LongRange", "CharRange", "KType", "CoroutineContext").map { builtinType(it) })
    })
