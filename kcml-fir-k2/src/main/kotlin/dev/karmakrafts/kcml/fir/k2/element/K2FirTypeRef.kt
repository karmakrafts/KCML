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
import dev.karmakrafts.kcml.api.fir.element.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef as KotlinFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeRef as KotlinFirTypeRef

internal class K2FirTypeRef(typeRef: KotlinFirTypeRef) : K2Element<KotlinFirTypeRef>(typeRef), FirTypeRef {
    override val resolvedType: FirType? get() = (delegate as? KotlinFirResolvedTypeRef)?.coneType?.asKcmlFirType()
}