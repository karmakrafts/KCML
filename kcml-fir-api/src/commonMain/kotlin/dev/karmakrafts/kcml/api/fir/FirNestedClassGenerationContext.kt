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

package dev.karmakrafts.kcml.api.fir

import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol

/**
 * Input for nested class generation and classifier discovery.
 *
 * @property owner Symbol of the class receiving generated nested classes, usable with the active [FirFactory].
 * @property ownerId Identifier of [owner].
 * @property declaredClassifierNames Snapshot of declared classifier names, excluding inherited classifiers.
 *   May include type aliases. `null` means no scope was supplied.
 */
public data class FirNestedClassGenerationContext(
    public val owner: FirClassSymbol, public val ownerId: FirClassId, public val declaredClassifierNames: Set<String>?
)