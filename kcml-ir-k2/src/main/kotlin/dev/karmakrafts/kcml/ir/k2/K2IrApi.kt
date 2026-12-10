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

import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.IrFactory
import dev.karmakrafts.kcml.api.ir.element.IrModule
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment

internal class K2IrApi(context: IrPluginContext) : IrApi {
    override val factory: IrFactory = K2IrFactory(context)
}

/**
 * Creates a scoped KCML IR API bound to this K2 extension callback's compiler context.
 * This does not install or replace the provider behind the [IrApi] companion.
 */
fun IrPluginContext.asKcmlIrApi(): IrApi = K2IrApi(this)

/** Wraps the module passed to a K2 IR generation extension, without copying its tree. */
fun IrModuleFragment.asKcmlIrModule(builtIns: IrBuiltIns): IrModule = asKcmlIrElement(builtIns) as IrModule