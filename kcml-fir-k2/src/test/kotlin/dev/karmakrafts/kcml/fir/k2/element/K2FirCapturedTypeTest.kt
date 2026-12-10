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

import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import org.jetbrains.kotlin.fir.types.ConeCapturedType
import org.jetbrains.kotlin.fir.types.ConeCapturedTypeConstructor
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.model.CaptureStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2FirCapturedTypeTest {
    @Test
    fun preservesCapturedProjectionsWithAndWithoutALowerBound() {
        val text = StandardClassIds.String.constructClassLikeType()
        val withLowerBound = ConeCapturedType(
            constructor = ConeCapturedTypeConstructor(
                ConeKotlinTypeProjectionIn(text),
                text,
                CaptureStatus.FROM_EXPRESSION
            )
        )
        val bounded = assertIs<K2FirCapturedType>(withLowerBound.asKcmlFirType())
        assertSame(withLowerBound, bounded.asK2FirType())
        assertSame(text, assertIs<FirTypeProjection.In>(bounded.projection).type.asK2FirType())
        assertSame(text, bounded.lowerType?.asK2FirType())

        val withoutLowerBound = ConeCapturedType(
            constructor = ConeCapturedTypeConstructor(ConeStarProjection, null, CaptureStatus.FROM_EXPRESSION)
        )
        val starred = assertIs<K2FirCapturedType>(withoutLowerBound.asKcmlFirType())
        assertSame(withoutLowerBound, starred.asK2FirType())
        assertEquals(FirTypeProjection.Star, starred.projection)
        assertNull(starred.lowerType)
    }
}