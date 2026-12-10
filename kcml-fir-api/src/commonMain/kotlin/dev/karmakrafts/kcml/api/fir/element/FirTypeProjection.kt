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

package dev.karmakrafts.kcml.api.fir.element

/** A generic type argument. A bare [FirType] denotes an invariant argument. */
public sealed interface FirTypeProjection {
    /** An argument written as `*`, with no explicit type. */
    public data object Star : FirTypeProjection

    /** A contravariant use-site projection. */
    public data class In(public val type: FirType) : FirTypeProjection

    /** A covariant use-site projection. */
    public data class Out(public val type: FirType) : FirTypeProjection

    /** A projection that conflicts with the classifier's declared variance. */
    public data class Conflicting(public val type: FirType) : FirTypeProjection
}