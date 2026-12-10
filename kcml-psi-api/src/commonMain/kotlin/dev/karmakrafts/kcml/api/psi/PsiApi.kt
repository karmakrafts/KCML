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

package dev.karmakrafts.kcml.api.psi

import kotlin.concurrent.atomics.AtomicReference

/** Entry point for accessing a host's program structure interface (PSI). */
public interface PsiApi {
    public companion object : PsiApi {
        private const val ERR_NOT_INITIALIZED: String = "PSI API has not been initialized."
        private val instance: AtomicReference<PsiApi?> = AtomicReference(null)

        override val factory: PsiFactory
            get() = checkNotNull(instance.load()) { ERR_NOT_INITIALIZED }.factory

        override val builtinElementTypes: BuiltinElementTypes
            get() = checkNotNull(instance.load()) { ERR_NOT_INITIALIZED }.builtinElementTypes

        override val supportsResolution: Boolean
            get() = checkNotNull(instance.load()) { ERR_NOT_INITIALIZED }.supportsResolution

        override val supportsTreeEdits: Boolean
            get() = checkNotNull(instance.load()) { ERR_NOT_INITIALIZED }.supportsTreeEdits

        /** Installs the process-wide default provider. Hosts may also pass a scoped [PsiApi] directly. */
        @InternalPsiApi
        public fun init(impl: PsiApi) {
            require(impl !== this) { "The PSI API cannot be its own provider." }
            check(instance.compareAndSet(null, impl)) {
                "PSI API has already been initialized."
            }
        }
    }

    /** Creates PSI objects in this host's context. */
    public val factory: PsiFactory

    /** The host's built-in Kotlin token and node types. */
    public val builtinElementTypes: BuiltinElementTypes

    /** Whether this host supports resolution. */
    public val supportsResolution: Boolean

    /** Whether this host supports tree edits. */
    public val supportsTreeEdits: Boolean
}