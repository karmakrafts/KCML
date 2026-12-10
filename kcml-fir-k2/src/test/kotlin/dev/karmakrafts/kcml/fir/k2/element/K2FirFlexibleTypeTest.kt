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

import org.jetbrains.kotlin.fir.types.ConeFlexibleType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirFlexibleTypeTest {
    @Test
    fun preservesPlatformBoundsAndDelegateIdentity() {
        val text = StandardClassIds.String.constructClassLikeType()
        val nullableText = StandardClassIds.String.constructClassLikeType(isMarkedNullable = true)
        val platform = ConeFlexibleType(text, nullableText, isTrivial = false)
        val flexible = assertIs<K2FirFlexibleType>(platform.asKcmlFirType())
        assertSame(text, flexible.lowerBound.asK2FirType())
        assertSame(nullableText, flexible.upperBound.asK2FirType())
        assertSame(platform, flexible.asK2FirType())
        assertEquals(text.asKcmlFirType(), flexible.nonnull())
        assertEquals(nullableText.asKcmlFirType(), flexible.nullable())
    }
}