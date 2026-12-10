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

package dev.karmakrafts.kcml.fir.k2.element

import dev.karmakrafts.kcml.api.fir.element.FirClass
import dev.karmakrafts.kcml.api.fir.element.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.name.SpecialNames
import org.jetbrains.kotlin.fir.declarations.FirClass as KotlinFirClass
import org.jetbrains.kotlin.fir.declarations.FirRegularClass as KotlinFirRegularClass

internal class K2FirClass(declaration: KotlinFirClass) : K2Declaration<KotlinFirClass>(declaration), FirClass {
    override val name: String
        get() = (delegate as? KotlinFirRegularClass)?.name?.asString() ?: SpecialNames.ANONYMOUS_STRING

    override val declarations: List<FirDeclaration>
        @OptIn(DirectDeclarationsAccess::class) get() = delegate.declarations.map { it.asKcmlFirDeclaration() }
}