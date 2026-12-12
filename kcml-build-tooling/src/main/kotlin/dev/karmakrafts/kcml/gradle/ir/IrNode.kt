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
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeName

internal class IrNode(
    val name: String,
    compilerName: String?,
    val doc: String,
    vararg val parents: String,
    val properties: List<IrProperty> = emptyList(),
    val functions: List<FunSpec> = emptyList(),
    compilerHasTypeParameter: Boolean = false,
    val compilerDispatchTypes: List<ClassName> = emptyList(),
    apiPackage: String = IrNames.irElementPackage
) {
    val apiType: ClassName = ClassName(apiPackage, name)
    val compilerType: ClassName? = compilerName?.let { ClassName.bestGuess("${IrNames.compilerIrPackage}.$it") }
    val compilerUsage: TypeName? =
        if (compilerHasTypeParameter) checkNotNull(compilerType).parameterizedBy(STAR) else compilerType
    val wrapper: ClassName = ClassName(IrNames.k2IrElementPackage, "K2$name")
    val visitName: String = "visit${name.removePrefix("Ir")}"
}