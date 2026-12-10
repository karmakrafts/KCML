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

import org.jetbrains.kotlin.fir.diagnostics.ConeSimpleDiagnostic
import org.jetbrains.kotlin.fir.types.ConeAttributes
import org.jetbrains.kotlin.fir.types.ConeErrorType
import org.jetbrains.kotlin.fir.types.ConeUnionType
import org.jetbrains.kotlin.fir.types.DelicateUnionConstructor
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirUnionTypeTest {
    @OptIn(DelicateUnionConstructor::class)
    @Test
    fun preservesThePrimaryTypeAndOrderedUnionErrors() {
        val primary = StandardClassIds.String.constructClassLikeType()
        val reasons = listOf("First test error", "Second test error")
        val errors = reasons.map { ConeErrorType(ConeSimpleDiagnostic(it)) }
        val union = ConeUnionType(primary, errors, ConeAttributes.Empty)
        val wrapped = assertIs<K2FirUnionType>(union.asKcmlFirType())

        assertSame(union, wrapped.asK2FirType())
        assertSame(primary, assertIs<K2FirClassLikeType>(wrapped.primaryType).asK2FirType())
        assertEquals(reasons, wrapped.richErrorTypes.map { assertIs<K2FirErrorType>(it).reason })
        for ((native, error) in errors.zip(wrapped.richErrorTypes)) {
            assertSame(native, error.asK2FirType())
        }
    }
}