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

package dev.karmakrafts.kcml.fir.k2

import dev.karmakrafts.kcml.api.fir.BuiltinFirTypes
import dev.karmakrafts.kcml.api.fir.FirApi
import dev.karmakrafts.kcml.api.fir.FirFactory
import dev.karmakrafts.kcml.api.fir.InternalFirApi
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.extensions.FirExtension as KotlinFirExtension

/** FIR provider scoped to the host [extension]'s session and its generated declaration [key]. */
class K2FirApi(extension: KotlinFirExtension, key: GeneratedDeclarationKey) : FirApi {
    companion object {
        @OptIn(InternalFirApi::class)
        private object GlobalProvider : FirApi {
            val current = ThreadLocal<K2FirApi>()
            private val active: K2FirApi
                get() = checkNotNull(current.get()) { "FIR services require an active FIR callback." }

            override val factory: FirFactory get() = active.factory
            override val builtinTypes: BuiltinFirTypes get() = active.builtinTypes

            init {
                FirApi.init(this)
            }
        }
    }

    /** Makes this session's services available through [FirApi] for the duration of [action]. */
    fun <T> withScope(action: () -> T): T {
        val previous = GlobalProvider.current.get()
        GlobalProvider.current.set(this)
        try {
            return action()
        }
        finally {
            if (previous == null) GlobalProvider.current.remove() else GlobalProvider.current.set(previous)
        }
    }

    override val factory: FirFactory = K2FirFactory(extension, key)
    override val builtinTypes: BuiltinFirTypes = K2BuiltinFirTypes()
}