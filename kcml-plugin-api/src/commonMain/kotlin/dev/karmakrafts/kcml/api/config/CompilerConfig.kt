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

/** Configuration for the active compiler invocation. The compiler may make plugin settings read-only. */
public interface CompilerConfig {
    /** The requested target name or alias, if known to the compiler host. */
    public val targetName: String?

    /** Returns the value stored under [key], or `null` if it has not been set. */
    public operator fun <T : Any> get(key: CompilerConfigKey<T>): T?

    /** Stores [value] under [key], replacing any previous value. */
    public fun <T : Any> put(key: CompilerConfigKey<T>, value: T)

    /** Appends [value] to the list under [key], creating it if needed. */
    public fun <T : Any> add(key: CompilerConfigKey<List<T>>, value: T) {
        put(key, get(key).orEmpty() + value)
    }
}