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
import com.squareup.kotlinpoet.STRING
import dev.karmakrafts.kcml.gradle.fir.FirNames.declaration

internal val firProperty: FirNode = FirNode(
    "FirProperty",
    declaration("FirProperty"),
    "A property declaration, either read-only or mutable.",
    firDeclaration,
    properties = listOf(
        symbol("FirPropertySymbol"),
        FirProperty("name", STRING, "Simple name of the property.", code("delegate.name.asString()")),
        returnTypeRef("Reference to the property type at the current resolve phase."),
        FirProperty(
            "isVal", BOOLEAN, "`true` for a read-only `val`; `false` for a mutable `var`.", code("delegate.isVal")
        ),
        typeParameters()
    )
)
