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

import com.squareup.kotlinpoet.BOOLEAN
import dev.karmakrafts.kcml.gradle.fir.FirNames.declaration

internal val firConstructor: FirNode = FirNode(
    "FirConstructor",
    declaration("FirConstructor"),
    "A primary or secondary constructor declaration.",
    firDeclaration,
    properties = listOf(
        symbol("FirConstructorSymbol"), FirProperty(
            "isPrimary", BOOLEAN, "Whether this is the owning class's primary constructor.", code("delegate.isPrimary")
        ), valueParameters("Value parameter declarations in parameter order.")
    )
)
