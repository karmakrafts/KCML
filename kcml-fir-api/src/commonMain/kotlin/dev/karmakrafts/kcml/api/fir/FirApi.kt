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

package dev.karmakrafts.kcml.api.fir

import kotlin.concurrent.atomics.AtomicReference

/** Access to a host's Frontend Intermediate Representation (FIR). Prefer a scoped instance in compiler callbacks. */
public interface FirApi {
    /** Global entry point backed by the provider installed through [init]. */
    public companion object : FirApi {
        private val instance: AtomicReference<FirApi?> = AtomicReference(null)

        /** The installed provider's factory. Throws [IllegalStateException] before initialization. */
        override val factory: FirFactory
            get() = checkNotNull(instance.load()) {
                "FirApi has not been initialized"
            }.factory

        /** The installed provider's built-in types. Throws [IllegalStateException] before initialization. */
        override val builtinTypes: BuiltinFirTypes
            get() = checkNotNull(instance.load()) {
                "FirApi has not been initialized"
            }.builtinTypes

        /**
         * Installs the host provider once.
         *
         * @throws IllegalArgumentException if [impl] is this companion object.
         * @throws IllegalStateException if a provider is already installed.
         */
        @InternalFirApi
        public fun init(impl: FirApi) {
            require(impl !== this) { "FirApi cannot provide its own implementation" }
            check(instance.compareAndSet(null, impl)) {
                "FirApi has already been initialized"
            }
        }
    }

    /** Factory bound to this provider's compilation context. */
    public val factory: FirFactory

    /** Common Kotlin types for use in generated declarations. */
    public val builtinTypes: BuiltinFirTypes
}