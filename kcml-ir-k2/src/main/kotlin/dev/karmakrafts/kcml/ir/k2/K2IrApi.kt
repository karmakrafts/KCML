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

package dev.karmakrafts.kcml.ir.k2

import dev.karmakrafts.kcml.api.ir.BuiltinIrTypes
import dev.karmakrafts.kcml.api.ir.InternalIrApi
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.IrFactory
import dev.karmakrafts.kcml.api.ir.element.IrModule
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment

/** A scoped API for K2 IR. A built-ins-only instance supports construction and mutation, not scoped declaration lookup. */
class K2IrApi private constructor(builtIns: IrBuiltIns, context: IrPluginContext?) : IrApi {
    @OptIn(InternalIrApi::class)
    private object GlobalProvider : IrApi {
        val current = ThreadLocal<K2IrApi>()

        private val active: K2IrApi
            get() = checkNotNull(current.get()) { "IR services require an active IR callback." }

        override val factory: IrFactory get() = active.factory
        override val builtinTypes: BuiltinIrTypes get() = active.builtinTypes

        init {
            IrApi.init(this)
        }
    }

    constructor(builtIns: IrBuiltIns) : this(builtIns, null)

    internal constructor(context: IrPluginContext) : this(context.irBuiltIns, context)

    override val factory: IrFactory by lazy(LazyThreadSafetyMode.PUBLICATION) { K2IrFactory(builtIns, context) }
    override val builtinTypes: BuiltinIrTypes = K2BuiltinIrTypes(builtIns)

    /** Makes this compilation's services available through [IrApi] for the duration of [action]. */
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
}

/** Runs [action] with the full KCML IR services for this K2 extension callback. */
fun <T> IrPluginContext.withKcmlIrApi(action: () -> T): T = K2IrApi(this).withScope(action)

/** Runs [action] with the built-ins-only KCML IR services for a late backend callback. */
fun <T> IrBuiltIns.withKcmlIrApi(action: () -> T): T = K2IrApi(this).withScope(action)

/**
 * Creates a scoped KCML IR API bound to this K2 extension callback's compiler context.
 * This does not install or replace the provider behind the [IrApi] companion.
 */
fun IrPluginContext.asKcmlIrApi(): IrApi = K2IrApi(this)

/** Creates a scoped KCML IR API for a backend phase without a plugin context. */
fun IrBuiltIns.asKcmlIrApi(): IrApi = K2IrApi(this)

/** Wraps the module passed to a K2 IR generation extension, without copying its tree. */
fun IrModuleFragment.asKcmlIrModule(builtIns: IrBuiltIns): IrModule = asKcmlIrElement(builtIns) as IrModule