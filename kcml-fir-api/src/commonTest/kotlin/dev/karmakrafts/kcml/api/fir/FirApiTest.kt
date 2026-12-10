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

package dev.karmakrafts.kcml.api.fir

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class FirApiTest {
    @OptIn(InternalFirApi::class)
    @Test
    fun companionKeepsTheFirstProvider() {
        val first = IllegalArgumentException("first provider")
        val firstBuiltinTypes = IllegalArgumentException("first provider's built-in types")
        val provider = object : FirApi {
            override val factory: FirFactory get() = throw first
            override val builtinTypes: BuiltinFirTypes get() = throw firstBuiltinTypes
        }

        assertFailsWith<IllegalStateException> { FirApi.factory }
        assertFailsWith<IllegalStateException> { FirApi.builtinTypes }
        assertFailsWith<IllegalArgumentException> { FirApi.init(FirApi) }
        FirApi.init(provider)
        assertFailsWith<IllegalStateException> {
            FirApi.init(object : FirApi {
                override val factory: FirFactory get() = error("replacement provider")
                override val builtinTypes: BuiltinFirTypes get() = error("replacement provider")
            })
        }
        assertSame(first, assertFailsWith<IllegalArgumentException> { FirApi.factory })
        assertSame(firstBuiltinTypes, assertFailsWith<IllegalArgumentException> { FirApi.builtinTypes })
    }
}