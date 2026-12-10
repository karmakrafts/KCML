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

import org.jetbrains.kotlin.fir.types.ConeTypeVariable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2TypeDelegateTest {
    @Test
    fun fallsBackToTheBaseTypeForAnInferenceVariable() {
        val variable = ConeTypeVariable("T").defaultType
        val wrapped = variable.asKcmlFirType()

        assertEquals(K2TypeDelegate::class, wrapped::class)
        assertSame(variable, wrapped.asK2FirType())
        assertFalse(wrapped.isMarkedNullable)
        assertTrue(wrapped.typeArguments.isEmpty())
    }
}