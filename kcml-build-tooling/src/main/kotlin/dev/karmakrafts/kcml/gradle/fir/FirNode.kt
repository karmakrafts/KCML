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

internal class FirNode(
    name: String,
    val compilerType: ClassName,
    doc: String,
    val parent: FirNode? = null,
    val parameter: String = "declaration",
    wrapperName: String = "K2$name",
    val fileName: String = wrapperName,
    val dispatch: MemberName? = null,
    val compareByIdentity: Boolean = true,
    val isSymbol: Boolean = false,
    val compilerGeneric: Boolean = false,
    extraParents: List<ClassName> = emptyList(),
    properties: List<FirProperty> = emptyList(),
    functions: List<FirFunction> = emptyList()
) {
    val api: FirInterface = FirInterface(
        ClassName(if (isSymbol) FirNames.firSymbolPackage else FirNames.firElementPackage, name),
        doc,
        listOfNotNull(parent?.api?.type) + extraParents,
        properties,
        functions
    )
    val wrapper: ClassName =
        ClassName(if (isSymbol) FirNames.k2FirSymbolPackage else FirNames.k2FirElementPackage, wrapperName)
}
