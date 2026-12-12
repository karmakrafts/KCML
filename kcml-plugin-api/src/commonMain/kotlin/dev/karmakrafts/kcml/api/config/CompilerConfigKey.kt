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

package dev.karmakrafts.kcml.api.config

/** A typed settings key. Reuse the same instance to read and write a setting; [name] is diagnostic only. */
public class CompilerConfigKey<T : Any>(public val name: String) {
    public companion object {
        /** Creates a key with a diagnostic name prefixed by [pluginId]. */
        public fun <T : Any> createForPlugin(pluginId: String, key: String): CompilerConfigKey<T> =
            CompilerConfigKey("$pluginId${key.replaceFirstChar { it.uppercase() }}")
    }

    override fun toString(): String = name
}