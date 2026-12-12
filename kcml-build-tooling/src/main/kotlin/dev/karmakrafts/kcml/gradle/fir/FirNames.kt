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
import com.squareup.kotlinpoet.MemberName

internal object FirNames {
    const val firApiPackage: String = "dev.karmakrafts.kcml.api.fir"
    const val firElementPackage: String = "$firApiPackage.element"
    const val firSymbolPackage: String = "$firApiPackage.symbol"
    const val k2FirPackage: String = "dev.karmakrafts.kcml.fir.k2"
    const val k2FirElementPackage: String = "$k2FirPackage.element"
    const val k2FirSymbolPackage: String = "$k2FirPackage.symbol"

    const val compilerFirPackage: String = "org.jetbrains.kotlin.fir"
    const val compilerExpressionPackage: String = "$compilerFirPackage.expressions"
    const val compilerDeclarationPackage: String = "$compilerFirPackage.declarations"
    const val compilerResolvePackage: String = "$compilerFirPackage.resolve"
    const val compilerSymbolPackage: String = "$compilerFirPackage.symbols"
    const val compilerSymbolImplPackage: String = "$compilerSymbolPackage.impl"
    const val compilerTypePackage: String = "$compilerFirPackage.types"
    const val compilerNamePackage: String = "org.jetbrains.kotlin.name"

    val builtinFirTypes: ClassName = ClassName(firApiPackage, "BuiltinFirTypes")
    val k2BuiltinFirTypes: ClassName = ClassName(k2FirPackage, "K2BuiltinFirTypes")
    val firClassId: ClassName = ClassName(firApiPackage, "FirClassId")
    val firTypeName: ClassName = element("FirType")
    val firTypeProjection: ClassName = element("FirTypeProjection")
    val k2FirTypeRef: ClassName = ClassName(k2FirElementPackage, "K2FirTypeRef")
    val specialNames: ClassName = ClassName(compilerNamePackage, "SpecialNames")
    val standardClassIds: ClassName = ClassName(compilerNamePackage, "StandardClassIds")
    val coneProjection: ClassName = typeRef("ConeTypeProjection")
    val coneStar: ClassName = typeRef("ConeStarProjection")
    val symbolInternals: ClassName = ClassName(compilerSymbolPackage, "SymbolInternals")

    val wrapSymbol: MemberName = MemberName(k2FirSymbolPackage, "asKcmlFirSymbol")
    val wrapType: MemberName = member("asKcmlFirType")
    val wrapTypeProjection: MemberName = member("asKcmlFirTypeProjection")
    val wrapClassId: MemberName = MemberName(k2FirPackage, "asKcmlFirClassId")
    val constructClassLikeType: MemberName = MemberName(compilerTypePackage, "constructClassLikeType")
    val createArrayType: MemberName = MemberName(compilerTypePackage, "createArrayType")
    val isMarkedNullable: MemberName = MemberName(compilerTypePackage, "isMarkedNullable")
    val typeParameterSymbol: MemberName = MemberName(compilerResolvePackage, "typeParameterSymbol")

    fun element(name: String) = ClassName(firElementPackage, name)
    fun declaration(name: String) = ClassName(compilerDeclarationPackage, name)
    fun typeRef(name: String) = ClassName(compilerTypePackage, name)
    fun member(name: String) = MemberName(k2FirElementPackage, name)
}
