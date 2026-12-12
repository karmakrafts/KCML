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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import dev.karmakrafts.kcml.gradle.fir.FirNames.declaration
import dev.karmakrafts.kcml.gradle.fir.FirNames.element
import dev.karmakrafts.kcml.gradle.fir.FirNames.typeRef

internal fun list(type: TypeName) = LIST.parameterizedBy(type)
internal fun code(format: String, vararg args: Any) = CodeBlock.of(format, *args)

internal fun symbol(name: String) = FirProperty(
    "symbol",
    ClassName(FirNames.firSymbolPackage, name),
    "Compiler symbol identifying this declaration.",
    code("delegate.symbol.%M()", FirNames.wrapSymbol)
)

internal fun valueParameters(doc: String) = FirProperty(
    "valueParameters",
    list(element("FirValueParameter")),
    doc,
    code("delegate.valueParameters.map { %T(it) }", ClassName(FirNames.k2FirElementPackage, "K2FirValueParameter"))
)

internal fun returnTypeRef(doc: String) = FirProperty(
    "returnTypeRef", element("FirTypeRef"), doc, code("%T(delegate.returnTypeRef)", FirNames.k2FirTypeRef)
)

internal fun typeParameters() = FirProperty(
    "typeParameters",
    list(element("FirTypeParameter")),
    "Type parameters declared directly on this declaration, in order.",
    code(
        "delegate.typeParameters.filterIsInstance<%T>().map { %T(it) }",
        declaration("FirTypeParameter"),
        ClassName(FirNames.k2FirElementPackage, "K2FirTypeParameter")
    ),
    defaultGetter = code("emptyList()")
)

internal fun firSymbolNode(
    name: String,
    doc: String,
    parent: FirNode? = null,
    compilerName: String = name,
    compilerGeneric: Boolean = false,
    owner: String? = null
) = FirNode(
    name,
    ClassName(if (parent == null) FirNames.compilerSymbolPackage else FirNames.compilerSymbolImplPackage, compilerName),
    doc,
    parent,
    parameter = "symbol",
    dispatch = FirNames.wrapSymbol,
    isSymbol = true,
    compilerGeneric = compilerGeneric,
    properties = if (parent != null && owner == null) emptyList()
    else listOf(
        FirProperty(
            "owner",
            element(owner ?: "FirDeclaration").copy(nullable = true),
            "The bound declaration, or null if this symbol is unbound.",
            if (owner == null) code(
                "if (delegate.isBound) delegate.fir.%M() else null",
                checkNotNull(firDeclaration.dispatch)
            )
            else code(
                "if (delegate.isBound) %T(delegate.fir) else null",
                ClassName(FirNames.k2FirElementPackage, "K2$owner")
            ),
            getterOptIn = FirNames.symbolInternals
        )
    )
)

internal fun semanticType(name: String, compilerName: String, doc: String, vararg properties: FirProperty) =
    FirNode(name, typeRef(compilerName), doc, firType, parameter = "type", properties = properties.toList())

internal fun wrappedType(name: String, doc: String, expression: String = "delegate.$name", nullable: Boolean = false) =
    FirProperty(
        name,
        firType.api.type.copy(nullable = nullable),
        doc,
        code("%L%L%M()", expression, if (nullable) "?." else ".", FirNames.wrapType)
    )
