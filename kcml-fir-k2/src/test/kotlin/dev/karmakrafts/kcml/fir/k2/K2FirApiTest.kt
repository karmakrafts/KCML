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

package dev.karmakrafts.kcml.fir.k2

import dev.karmakrafts.kcml.fir.k2.element.asK2FirElement
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.origin
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2FirApiTest {
    private object FirstKey : GeneratedDeclarationKey()
    private object SecondKey : GeneratedDeclarationKey()

    @Test
    fun scopesEachFactoryToItsExtensionsSessionAndKey() {
        val firstSession = createTestFirSession()
        val secondSession = createTestFirSession()
        val first = K2FirApi(object : FirDeclarationGenerationExtension(firstSession) {}, FirstKey)
        val second = K2FirApi(object : FirDeclarationGenerationExtension(secondSession) {}, SecondKey)

        val firstFunction = assertIs<FirNamedFunction>(
            first.factory.createTopLevelFunction("sample", "first", first.builtinTypes.stringType).asK2FirElement()
        )
        val secondFunction = assertIs<FirNamedFunction>(
            second.factory.createTopLevelFunction("sample", "second", second.builtinTypes.intType).asK2FirElement()
        )
        assertSame(firstSession, firstFunction.moduleData.session)
        assertEquals(FirstKey.origin, firstFunction.origin)
        assertEquals(StandardClassIds.String.constructClassLikeType(), firstFunction.returnTypeRef.coneType)
        assertSame(secondSession, secondFunction.moduleData.session)
        assertEquals(SecondKey.origin, secondFunction.origin)
        assertEquals(StandardClassIds.Int.constructClassLikeType(), secondFunction.returnTypeRef.coneType)
    }
}