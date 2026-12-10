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

import dev.karmakrafts.kcml.api.fir.FirSymbol
import dev.karmakrafts.kcml.api.fir.element.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirClass as KotlinFirClass
import org.jetbrains.kotlin.fir.declarations.FirConstructor as KotlinFirConstructor
import org.jetbrains.kotlin.fir.declarations.FirDeclaration as KotlinFirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction as KotlinFirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty as KotlinFirProperty

internal fun KotlinFirDeclaration.asKcmlFirDeclaration(): FirDeclaration = when (this) {
    is KotlinFirClass -> K2FirClass(this)
    is KotlinFirNamedFunction -> K2FirFunction(this)
    is KotlinFirConstructor -> K2FirConstructor(this)
    is KotlinFirProperty -> K2FirProperty(this)
    else -> K2Declaration(this)
}

internal open class K2Declaration<T : KotlinFirDeclaration>(declaration: T) : K2Element<T>(declaration), FirDeclaration {
    override val symbol: FirSymbol get() = delegate.symbol.asKcmlFirSymbol()
}