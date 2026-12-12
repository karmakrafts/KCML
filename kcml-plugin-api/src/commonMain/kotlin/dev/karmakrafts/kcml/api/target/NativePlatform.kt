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

/**
 * Identifies a native code generation platform. A predefined platform can be selected by [name] alone;
 * a custom platform must also specify its [family] and [architecture].
 */
public data class NativePlatform( // @formatter:off
    val name: String,
    val family: Family? = null,
    val architecture: Architecture? = null
) { // @formatter:on
    /** Platform family name and naming conventions for binaries. */
    public data class Family(
        val name: String,
        val exeSuffix: String,
        val dynamicPrefix: String,
        val dynamicSuffix: String,
        val staticPrefix: String,
        val staticSuffix: String
    )

    /** Architecture name and pointer width in bits. */
    public data class Architecture(val name: String, val bitness: Int)
}