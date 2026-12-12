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

import dev.karmakrafts.kcml.gradle.fir.FirNames.typeRef

internal val firTypeRef: FirNode = FirNode(
    "FirTypeRef",
    typeRef("FirTypeRef"),
    "A reference to a type in the FIR tree, distinct from the semantic type itself.",
    firRoot,
    parameter = "typeRef",
    properties = listOf(
        FirProperty(
            "resolvedType",
            FirNames.firTypeName.copy(nullable = true),
            "The type already recorded by the host, or `null` if the reference is not resolved.",
            code("(delegate as? %T)?.coneType?.%M()", typeRef("FirResolvedTypeRef"), FirNames.wrapType)
        )
    )
)
