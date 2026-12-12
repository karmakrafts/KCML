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

package dev.karmakrafts.kcml.api.ir

import kotlin.concurrent.atomics.AtomicReference

/** Access to a host's intermediate representation (IR). Use the companion in compiler callbacks. */
public interface IrApi {
    /** Global entry point backed by the host provider installed through [init]. */
    public companion object : IrApi {
        private val instance: AtomicReference<IrApi?> = AtomicReference(null)

        private val provider: IrApi
            get() = checkNotNull(instance.load()) {
                "IrApi has not been initialized"
            }

        /** The installed provider's factory. Throws [IllegalStateException] before initialization. */
        override val factory: IrFactory get() = provider.factory

        /** The installed provider's built-in types. Throws [IllegalStateException] before initialization. */
        override val builtinTypes: BuiltinIrTypes get() = provider.builtinTypes

        /**
         * Installs the host provider once. A host serving multiple compilations must ensure that
         * the provider supplies services for the active compilation.
         *
         * @throws IllegalArgumentException if [impl] is this companion object.
         * @throws IllegalStateException if a provider is already installed.
         */
        @InternalIrApi
        public fun init(impl: IrApi) {
            require(impl !== this) { "IrApi cannot provide its own implementation" }
            check(instance.compareAndSet(null, impl)) {
                "IrApi has already been initialized"
            }
        }
    }

    /** Creates and modifies IR in the provider's compilation context. */
    public val factory: IrFactory

    /** Common Kotlin types in the provider's compilation context. */
    public val builtinTypes: BuiltinIrTypes
}