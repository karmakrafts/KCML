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

import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol

import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirClassTest {
    @Test
    fun wrapsClassMembersInDeclarationOrder() {
        val factory = createElementTestFactory()
        val text = factory.createClassType("kotlin", "String")
        val owner = factory.createTopLevelClass("sample", "Owner")
        val nativeClass = assertIs<FirRegularClass>(owner.asK2FirElement())
        val members = listOf(
            factory.createConstructor(owner.symbol, emptyList(), isPrimary = true),
            factory.createMemberFunction(owner.symbol, "read", text, emptyList()),
            factory.createMemberProperty(owner.symbol, "value", text, isVal = false)
        ).map { assertIs<FirDeclaration>(it.asK2FirElement()) }
        nativeClass.replaceDeclarations(members)

        val wrapped = assertIs<K2FirClass>(nativeClass.asKcmlFirElement())
        assertSame(nativeClass, wrapped.asK2FirElement())
        assertSame(nativeClass.symbol, wrapped.symbol.asK2FirSymbol())
        assertEquals("Owner", wrapped.name)
        assertEquals(members, wrapped.declarations.map { it.asK2FirElement() })
        val (constructor, function, property) = wrapped.declarations
        assertIs<K2FirConstructor>(constructor)
        assertIs<K2FirFunction>(function)
        assertIs<K2FirProperty>(property)
    }
}