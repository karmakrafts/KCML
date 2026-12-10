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
import org.jetbrains.kotlin.fir.declarations.FirConstructor
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class K2FirConstructorTest {
    @Test
    fun wrapsAPrimaryConstructorAndItsParameter() {
        val factory = createElementTestFactory()
        val owner = factory.createTopLevelClass("sample", "Owner")
        val text = factory.createClassType("kotlin", "String")
        val constructor = factory.createConstructor(owner.symbol, listOf(FirParameter("seed", text)), isPrimary = true)
        val native = assertIs<FirConstructor>(constructor.asK2FirElement())
        val wrapped = assertIs<K2FirConstructor>(native.asKcmlFirElement())

        assertSame(native, wrapped.asK2FirElement())
        assertTrue(wrapped.isPrimary)
        assertSame(native.valueParameters.single(), wrapped.valueParameters.single().asK2FirElement())
    }
}