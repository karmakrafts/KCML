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

package dev.karmakrafts.kcml.mixin.jvm

import dev.karmakrafts.kcml.api.mixin.DirectMixin
import dev.karmakrafts.kcml.api.mixin.Inject
import dev.karmakrafts.kcml.api.mixin.Inject.Order
import dev.karmakrafts.kcml.api.mixin.ThisAware
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.hooks.KCMLHookApi
import dev.karmakrafts.kcml.hooks.jvm.JVMHooks
import org.jetbrains.kotlin.backend.jvm.codegen.ClassCodegen

@OnlyOn(JvmCompileTarget::class)
@OptIn(KCMLHookApi::class)
@DirectMixin(ClassCodegen::class, -999)
internal class ClassCodegenMixin : ThisAware<ClassCodegen> {
    @Inject(name = "generate", descriptor = "()V", order = Order.BEFORE)
    fun generate() {
        JVMHooks.onGenerateClass(getThis().context)
    }
}