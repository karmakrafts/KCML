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

import com.squareup.kotlinpoet.STRING
import dev.karmakrafts.kcml.gradle.fir.FirNames.declaration

internal val firClass: FirNode = FirNode(
    "FirClass",
    declaration("FirClass"),
    "A class, interface, or object declaration.",
    firDeclaration,
    properties = listOf(
        symbol("FirClassSymbol"), FirProperty(
            "name", STRING, "Simple name of the declaration.", code(
                "(delegate as? %T)?.name?.asString() ?: %T.ANONYMOUS_STRING",
                declaration("FirRegularClass"),
                FirNames.specialNames
            )
        ), FirProperty(
            "declarations",
            list(firDeclaration.api.type),
            "Declarations currently attached to this node, excluding inherited members.",
            code("delegate.declarations.map { it.%M() }", checkNotNull(firDeclaration.dispatch)),
            getterOptIn = declaration("DirectDeclarationsAccess")
        ), typeParameters()
    )
)
