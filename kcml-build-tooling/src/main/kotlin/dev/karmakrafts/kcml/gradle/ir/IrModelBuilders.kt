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

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import dev.karmakrafts.kcml.gradle.ir.IrNames.api
import dev.karmakrafts.kcml.gradle.ir.IrNames.symbolType

internal fun code(format: String, vararg args: Any) = CodeBlock.of(format, *args)
internal fun list(type: TypeName) = LIST.parameterizedBy(type)
internal fun read(name: String, type: TypeName, getter: String, doc: String) =
    IrProperty(name, type, code(getter), doc = doc)

internal fun type(name: String, doc: String) = IrProperty(
    name,
    IrNames.irType,
    code("delegate.%N.asKcmlIrType(builtIns)", name),
    code("delegate.%N = value.asK2IrType()", name),
    doc
)

internal fun symbolReference(
    name: String, type: String, doc: String, source: String = "symbol", wrap: String = IrNames.wrapSymbol
) = IrProperty(
    name,
    symbolType(type),
    code("delegate.%N.%M(builtIns)", source, MemberName(IrNames.k2IrSymbolPackage, wrap)),
    doc = doc
)

internal fun symbol(type: String, wrap: String = IrNames.wrapSymbol) =
    symbolReference("symbol", type, "The symbol that identifies this node.", wrap = wrap)

internal fun symbolNode(name: String, owner: String, doc: String, vararg parents: String) = IrNode(
    name, null, doc, *parents, properties = listOf(
        IrProperty(
            "owner", api(owner).copy(nullable = true), doc = "The bound owner, or null if this symbol is unbound."
        )
    ), apiPackage = IrNames.irSymbolPackage
)