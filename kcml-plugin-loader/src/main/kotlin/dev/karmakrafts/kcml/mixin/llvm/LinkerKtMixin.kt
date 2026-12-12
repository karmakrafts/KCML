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

package dev.karmakrafts.kcml.mixin.llvm

import dev.karmakrafts.kcml.api.mixin.Capture
import dev.karmakrafts.kcml.api.mixin.IndirectMixin
import dev.karmakrafts.kcml.api.mixin.Inject
import dev.karmakrafts.kcml.api.mixin.Inject.Order
import dev.karmakrafts.kcml.api.mixin.ReturnContext
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.target.CustomNativeConfigurables
import dev.karmakrafts.kcml.target.CustomNativeLinker
import org.jetbrains.kotlin.konan.target.Configurables
import org.jetbrains.kotlin.konan.target.LinkerFlags

@OnlyOn(NativeCompileTarget::class)
@IndirectMixin("org.jetbrains.kotlin.konan.target.LinkerKt", -999)
internal object LinkerKtMixin {
    @Inject(name = "linker", order = Order.BEFORE)
    @JvmStatic
    fun linker(context: ReturnContext<LinkerFlags>, @Capture(index = 0) configurables: Configurables) {
        if (configurables is CustomNativeConfigurables) {
            context.returnFromTarget(CustomNativeLinker(configurables))
        }
    }
}