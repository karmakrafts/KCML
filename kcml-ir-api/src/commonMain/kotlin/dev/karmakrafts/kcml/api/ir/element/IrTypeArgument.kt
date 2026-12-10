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

package dev.karmakrafts.kcml.api.ir.element

/**
 * Variance declared on a type parameter or specified at the use site of a type argument.
 */
public enum class IrVariance {
    /** No variance modifier at the declaration or use site. */
    INVARIANT,

    /** Contravariance, denoted by `in`. */
    IN,

    /** Covariance, denoted by `out`. */
    OUT
}

/**
 * An argument in a single slot of a parameterized [IrType].
 *
 * An argument is either a [Star] projection or a [Projection] carrying an explicit type.
 */
public sealed interface IrTypeArgument {
    /** A star projection (`*`), which carries neither an explicit type nor a use-site variance value. */
    public data object Star : IrTypeArgument

    /**
     * A type argument with an explicit type, optionally projected with `in` or `out`.
     *
     * @property type The type supplied for this argument slot.
     * @property variance The use-site variance of this argument, not the declaration-site variance
     * of the corresponding type parameter. Defaults to [IrVariance.INVARIANT].
     */
    public data class Projection(val type: IrType, val variance: IrVariance = IrVariance.INVARIANT) : IrTypeArgument
}