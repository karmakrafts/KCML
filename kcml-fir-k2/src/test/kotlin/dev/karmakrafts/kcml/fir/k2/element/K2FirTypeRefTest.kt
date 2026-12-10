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

import org.jetbrains.kotlin.fir.types.builder.buildResolvedTypeRef
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.impl.FirImplicitTypeRefImplWithoutSource
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class K2FirTypeRefTest {
    @Test
    fun exposesTheDelegateTypeForAResolvedReference() {
        val text = StandardClassIds.CharSequence.constructClassLikeType()
        val resolved = buildResolvedTypeRef { coneType = text }
        val wrapped = assertIs<K2FirTypeRef>(resolved.asKcmlFirElement())

        assertSame(resolved, wrapped.asK2FirElement())
        assertSame(text, wrapped.resolvedType?.asK2FirType())
    }

    @Test
    fun exposesNoTypeForAnUnresolvedReference() {
        val unresolved = FirImplicitTypeRefImplWithoutSource
        val wrapped = assertIs<K2FirTypeRef>(unresolved.asKcmlFirElement())

        assertSame(unresolved, wrapped.asK2FirElement())
        assertNull(wrapped.resolvedType)
    }
}