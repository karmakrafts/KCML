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
import com.squareup.kotlinpoet.MAP
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import dev.karmakrafts.kcml.gradle.fir.FirNames.element
import dev.karmakrafts.kcml.gradle.fir.FirNames.member

internal val firAnnotation: FirNode = FirNode(
    "FirAnnotation",
    ClassName(FirNames.compilerExpressionPackage, "FirAnnotation"),
    "An annotation attached to a FIR node.",
    firExpression,
    parameter = "annotation",
    properties = listOf(
        FirProperty(
            "classId",
            FirNames.firClassId.copy(nullable = true),
            "The annotation classifier already known to FIR, or `null` if the type is unresolved or erroneous.",
            code("delegate.%M()", member("kcmlFirAnnotationClassId"))
        ), FirProperty(
            "arguments",
            MAP.parameterizedBy(STRING, element("FirExpression")),
            "Explicit arguments by parameter name once mapped by FIR. Defaults are not filled in.",
            code("delegate.%M()", member("kcmlFirAnnotationArguments"))
        )
    )
)
