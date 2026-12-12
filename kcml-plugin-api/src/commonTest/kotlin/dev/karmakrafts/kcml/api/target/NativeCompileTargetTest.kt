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

package dev.karmakrafts.kcml.api.target

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class NativeCompileTargetTest {
    @Test
    fun `native targets can describe a custom platform and LLVM settings from common code`() {
        val target = object : NativeCompileTarget {
            override val name = "Custom Linux RISC-V"
            override val platform = NativePlatform(
                "custom_riscv64",
                NativePlatform.Family("CUSTOM_LINUX", "kexe", "lib", "so", "lib", "a"),
                NativePlatform.Architecture("RISCV64", 64)
            )
            override val architecture = nativeArchitecture {
                targetTriple = "riscv64-unknown-linux-gnu"
                binaryFormat = NativeBinaryFormat.ELF
            }
        }

        assertSame(NativeCompileTarget, target.type)
        assertEquals("custom_riscv64", target.platform.name)
        assertEquals(NativePlatform.Architecture("RISCV64", 64), target.platform.architecture)
        assertEquals("riscv64-unknown-linux-gnu", target.architecture.targetTriple)
        assertEquals(NativeBinaryFormat.ELF, target.architecture.binaryFormat)
    }

    @Test
    fun `architecture settings reject blanks but allow an empty feature list`() {
        assertFailsWith<IllegalArgumentException> { nativeArchitecture { dataLayout = " " } }
        assertFailsWith<IllegalArgumentException> { nativeArchitecture { features = " " } }
        assertEquals("", nativeArchitecture { features = "" }.features)
    }
}