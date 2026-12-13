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

package dev.karmakrafts.kcml.gradle

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinWasmWasiTargetDsl
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget

inline fun KotlinMultiplatformExtension.k2( // @formatter:off
    name: String = "k2",
    crossinline config: KotlinJvmTarget.() -> Unit = {}
) { // @formatter:on
    jvm(name) {
        config()
    }
}

@OptIn(ExperimentalWasmDsl::class)
inline fun KotlinMultiplatformExtension.komodo( // @formatter:off
    name: String = "komodo",
    crossinline config: KotlinWasmWasiTargetDsl.() -> Unit = {}
) { // @formatter:on
    wasmWasi(name) {
        wasmtime()
        binaries.executable() // We need to build a library as an "executable" to obtain an actual binary
        config()
    }
}