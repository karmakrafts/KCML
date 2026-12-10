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

import dev.karmakrafts.kcml.api.fir.element.FirType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.isMarkedNullable

/** Wraps a compiler FIR type without copying it. */
fun ConeKotlinType.asKcmlFirType(): FirType = K2Type(this)

/** Returns the underlying compiler FIR type; rejects types from other providers. */
fun FirType.asK2FirType(): ConeKotlinType {
    require(this is K2Type) { "Expected a type backed by K2 FIR" }
    return delegate
}

private class K2Type(val delegate: ConeKotlinType) : FirType {
    override val isMarkedNullable: Boolean get() = delegate.isMarkedNullable

    override fun equals(other: Any?): Boolean = other is K2Type && delegate == other.delegate
    override fun hashCode(): Int = delegate.hashCode()
}