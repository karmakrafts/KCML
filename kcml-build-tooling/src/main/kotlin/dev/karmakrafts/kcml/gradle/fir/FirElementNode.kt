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
import com.squareup.kotlinpoet.INT
import dev.karmakrafts.kcml.gradle.fir.FirNames.element
import dev.karmakrafts.kcml.gradle.fir.FirNames.member

internal val firRoot: FirNode = FirNode(
    "FirElement",
    ClassName(FirNames.compilerFirPackage, "FirElement"),
    "A read-only view of a FIR node at its current resolve phase.",
    parameter = "delegate",
    wrapperName = "K2Element",
    dispatch = member("wrapK2FirElement"),
    properties = listOf(
        FirProperty(
            "sourceStartOffset",
            INT.copy(nullable = true),
            "Inclusive source offset, or `null` if the node has no source.",
            code("delegate.source?.startOffset")
        ), FirProperty(
            "sourceEndOffset",
            INT.copy(nullable = true),
            "Exclusive source offset, or `null` if the node has no source.",
            code("delegate.source?.endOffset")
        ), FirProperty(
            "children",
            list(element("FirElement")),
            "Direct children in host visitor order. Reading them does not advance resolution.",
            code("delegate.%M()", member("kcmlFirChildren"))
        ), FirProperty(
            "annotations",
            list(element("FirAnnotation")),
            "Annotations directly attached to this node in host order at the current resolve phase.",
            code("delegate.%M()", member("kcmlFirAnnotations")),
            defaultGetter = code("emptyList()")
        )
    )
)
