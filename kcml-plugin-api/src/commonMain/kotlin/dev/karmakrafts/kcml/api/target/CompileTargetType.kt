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

import dev.karmakrafts.kcml.api.config.CompilerConfig

/** Describes a category of compilation targets. */
public interface CompileTargetType {
    /** Names accepted to select this type from compiler configuration. */
    public val aliases: Set<String>

    /** Whether this target type is eligible for the active compilation. */
    public fun isSelected(config: CompilerConfig): Boolean = true
}
