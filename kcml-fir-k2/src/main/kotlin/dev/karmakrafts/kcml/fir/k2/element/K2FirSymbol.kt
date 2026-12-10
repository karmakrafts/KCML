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
import org.jetbrains.kotlin.fir.symbols.FirBasedSymbol as KotlinFirBasedSymbol

/** Wraps a compiler FIR symbol without accessing its declaration. */
fun KotlinFirBasedSymbol<*>.asKcmlFirSymbol(): FirSymbol = K2Symbol(this)

/** Returns the underlying compiler FIR symbol; rejects symbols from other providers. */
fun FirSymbol.asK2FirSymbol(): KotlinFirBasedSymbol<*> {
    require(this is K2Symbol) { "Expected a symbol backed by K2 FIR" }
    return delegate
}

private class K2Symbol(val delegate: KotlinFirBasedSymbol<*>) : FirSymbol {
    override fun equals(other: Any?): Boolean = other is K2Symbol && delegate === other.delegate
    override fun hashCode(): Int = System.identityHashCode(delegate)
}