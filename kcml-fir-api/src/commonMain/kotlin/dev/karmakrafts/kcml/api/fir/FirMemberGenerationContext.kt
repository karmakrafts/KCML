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
 * Input for member generation and callable discovery.
 *
 * @property owner Symbol of the class receiving generated members, usable with the active [FirFactory].
 * @property ownerId Identifier of [owner].
 * @property declaredCallableNames Snapshot of declared callable names, excluding inherited members.
 *   Includes [FirCallableId.CONSTRUCTOR_NAME] if the scope contains constructors. `null` means no scope was supplied.
 */
public data class FirMemberGenerationContext( // @formatter:off
    public val owner: FirClassSymbol,
    public val ownerId: FirClassId,
    public val declaredCallableNames: Set<String>?
) // @formatter:on