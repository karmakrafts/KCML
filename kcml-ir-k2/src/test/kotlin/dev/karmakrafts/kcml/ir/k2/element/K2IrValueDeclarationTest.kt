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

import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class K2IrValueDeclarationTest {
    @Test
    fun localVariableExposesItsTypeAndWritesThroughToCompilerIr() = withIr(
        "fun sample(): Int { val local = 42; return local }"
    ) {
        val raw = assertIs<IrBlockBody>(function("sample").body).statements.filterIsInstance<IrVariable>().single()
        val variable = raw.wrap<K2IrValueDeclaration<*>>()
        val original = variable.type

        assertEquals("local", variable.name)
        assertEquals(variable, variable.symbol.owner)
        assertSame(raw.type, original.asK2IrType())
        try {
            variable.type = builtIns.stringType.asKcmlIrType(builtIns)
            assertSame(builtIns.stringType, raw.type)
        }
        finally {
            variable.type = original
        }
    }
}