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

package dev.karmakrafts.kcml.api.extension

/**
 * Base contract for a KCML contribution to one or more Kotlin compiler extension points.
 *
 * Implementations are registered by KCML and dispatched to their FIR, IR, or native-intrinsics
 * adapter according to their specialized extension type.
 *
 * Use [ExtensionId] with the KCML plugin processor to generate metadata, and add [ExtensionDependsOn]
 * for each dependency. Without generation, override both properties explicitly.
 */
public interface Extension {
    /** Stable identifier used to resolve this extension and its dependencies. */
    public val id: String
        get() = error("Extension ID metadata is missing. Use @ExtensionId with the KCML plugin processor or override id.")

    /** Dependencies that KCML resolves before dispatching this extension. */
    public val dependencies: List<ExtensionDependency>
        get() = error(
            "Extension dependency metadata is missing. Use @ExtensionId or @ExtensionDependsOn with the KCML plugin processor, " + "or override dependencies."
        )
}