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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.TypeName

internal object IrNames {
    const val irApiPackage: String = "dev.karmakrafts.kcml.api.ir"
    const val irElementPackage: String = "$irApiPackage.element"
    const val irSymbolPackage: String = "$irApiPackage.symbol"
    const val k2IrPackage: String = "dev.karmakrafts.kcml.ir.k2"
    const val k2IrElementPackage: String = "$k2IrPackage.element"
    const val k2IrSymbolPackage: String = "$k2IrPackage.symbol"

    const val compilerIrPackage: String = "org.jetbrains.kotlin.ir"
    const val compilerDeclarationPackage: String = "$compilerIrPackage.declarations"
    const val compilerExpressionPackage: String = "$compilerIrPackage.expressions"
    const val compilerTypePackage: String = "$compilerIrPackage.types"
    const val compilerUtilPackage: String = "$compilerIrPackage.util"

    val builtinIrTypes: ClassName = ClassName(irApiPackage, "BuiltinIrTypes")
    val k2BuiltinIrTypes: ClassName = ClassName(k2IrPackage, "K2BuiltinIrTypes")
    val compilerBuiltIns: ClassName = ClassName(compilerIrPackage, "IrBuiltIns")
    val irReducer: ClassName = ClassName(irApiPackage, "IrReducer")
    val irVisitor: ClassName = ClassName(irApiPackage, "IrVisitor")
    val irParameterKind: ClassName = ClassName(irApiPackage, "IrParameterKind")
    val irType: ClassName = api("IrType")
    val typeParameter: ClassName = api("IrTypeParameter")
    val typeArgument: ClassName = api("IrTypeArgument")
    val expression: ClassName = api("IrExpression")
    val expressionOrNull: TypeName = expression.copy(nullable = true)

    val patchParents: MemberName = MemberName(compilerUtilPackage, "patchDeclarationParents")
    val typeParameterDefaultType: MemberName = MemberName(compilerTypePackage, "defaultType")
    val classDefaultType: MemberName = MemberName(compilerUtilPackage, "defaultType")
    val descendants: MemberName = MemberName(irElementPackage, "descendants")
    val wrapType: MemberName = member("asKcmlIrType")
    const val wrapSymbol: String = "asKcmlIrSymbol"

    fun api(name: String) = ClassName(irElementPackage, name)
    fun symbolType(name: String) = ClassName(irSymbolPackage, name)
    fun declarations(name: String) = ClassName(compilerDeclarationPackage, name)
    fun expressions(name: String) = ClassName(compilerExpressionPackage, name)
    fun member(name: String) = MemberName(k2IrElementPackage, name)
}