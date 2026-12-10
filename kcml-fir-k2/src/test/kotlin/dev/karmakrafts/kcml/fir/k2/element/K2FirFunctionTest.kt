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

import dev.karmakrafts.kcml.api.fir.FirParameter
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirFunctionTest {
    @Test
    fun wrapsTheReturnTypeAndPreservesValueParameterOrder() {
        val factory = createElementTestFactory()
        val owner = factory.createTopLevelClass("sample", "Owner")
        val text = factory.createClassType("kotlin", "String")
        val function = factory.createMemberFunction(
            owner.symbol, "read", text, listOf(FirParameter("first", text), FirParameter("second", text))
        )
        val native = assertIs<FirNamedFunction>(function.asK2FirElement())
        val wrapped = assertIs<K2FirFunction>(native.asKcmlFirElement())

        assertSame(native, wrapped.asK2FirElement())
        assertEquals("read", wrapped.name)
        assertSame(native.returnTypeRef, wrapped.returnTypeRef.asK2FirElement())
        assertEquals(text, wrapped.returnTypeRef.resolvedType)
        assertEquals(native.valueParameters, wrapped.valueParameters.map { it.asK2FirElement() })
    }
}