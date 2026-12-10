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

import org.jetbrains.kotlin.fir.types.ConeIntersectionType
import org.jetbrains.kotlin.fir.types.DelicateIntersectionConstructor
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirIntersectionTypeTest {
    @OptIn(DelicateIntersectionConstructor::class)
    @Test
    fun preservesIntersectionComponentsInDelegateOrder() {
        val components = listOf(
            StandardClassIds.CharSequence.constructClassLikeType(), StandardClassIds.Comparable.constructClassLikeType()
        )
        val intersection = ConeIntersectionType(components, upperBoundForApproximation = null)
        val wrapped = assertIs<K2FirIntersectionType>(intersection.asKcmlFirType())

        assertSame(intersection, wrapped.asK2FirType())
        assertEquals(components.size, wrapped.intersectedTypes.size)
        for ((native, component) in components.zip(wrapped.intersectedTypes)) {
            assertSame(native, assertIs<K2FirClassLikeType>(component).asK2FirType())
        }
    }
}