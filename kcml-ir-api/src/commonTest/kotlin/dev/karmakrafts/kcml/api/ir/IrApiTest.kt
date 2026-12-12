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

package dev.karmakrafts.kcml.api.ir

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class IrApiTest {
    @OptIn(InternalIrApi::class)
    @Test
    fun companionKeepsTheFirstProvider() {
        val first = IllegalStateException("first provider")
        val firstBuiltinTypes = IllegalStateException("first provider built-in types")
        val provider = object : IrApi {
            override val factory: IrFactory get() = throw first
            override val builtinTypes: BuiltinIrTypes get() = throw firstBuiltinTypes
        }

        assertFailsWith<IllegalStateException> { IrApi.factory }
        assertFailsWith<IllegalStateException> { IrApi.builtinTypes }
        val selfInstall = assertFailsWith<IllegalArgumentException> { IrApi.init(IrApi) }
        assertContains(selfInstall.message.orEmpty(), "IrApi")
        IrApi.init(provider)
        assertSame(first, assertFailsWith<IllegalStateException> { IrApi.factory })

        val secondInstall = assertFailsWith<IllegalStateException> {
            IrApi.init(object : IrApi {
                override val factory: IrFactory get() = error("replacement provider")
                override val builtinTypes: BuiltinIrTypes get() = error("replacement provider")
            })
        }
        assertContains(secondInstall.message.orEmpty(), "IrApi")
        assertSame(first, assertFailsWith<IllegalStateException> { IrApi.factory })
        assertSame(firstBuiltinTypes, assertFailsWith<IllegalStateException> { IrApi.builtinTypes })
    }
}