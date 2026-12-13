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

package dev.karmakrafts.kcml.example.extension.llvm

import dev.karmakrafts.kcml.api.backend.llvm.LateNativeBackend
import dev.karmakrafts.kcml.api.extension.ExtensionId
import dev.karmakrafts.kcml.api.extension.llvm.LateNativeExtension
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.example.target.ExampleNativeCompileTarget

@OnlyOn(NativeCompileTarget::class)
@ExtensionId("late_native_example")
internal class ExampleLateNativeExtension : LateNativeExtension {
    override fun init(backend: LateNativeBackend) {
        check(backend.compileTarget is ExampleNativeCompileTarget)
        backend.logger.info("Hello from the late native extension")
    }
}