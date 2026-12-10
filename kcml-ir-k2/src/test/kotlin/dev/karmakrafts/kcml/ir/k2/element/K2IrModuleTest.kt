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

package dev.karmakrafts.kcml.ir.k2.element

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2IrModuleTest {
    @Test
    fun exposesModuleNameAndWrappedFiles() = withIr("package example.module\n\nfun entry() = Unit") {
        val wrapped = module.wrap<K2IrModule>()
        assertEquals(module.name.asString(), wrapped.name)

        val wrappedFile = assertIs<K2IrFile>(wrapped.files.single())
        assertSame(file, wrappedFile.asK2IrElement())
        assertEquals("example.module", wrappedFile.packageName)
    }
}