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

package dev.karmakrafts.kcml.psi.k2

import dev.karmakrafts.kcml.api.psi.BuiltinElementTypes
import dev.karmakrafts.kcml.api.psi.PsiApi
import dev.karmakrafts.kcml.api.psi.PsiFactory
import org.jetbrains.kotlin.com.intellij.openapi.project.Project

/**
 * PSI provider for a Kotlin compiler project, without in-place tree edits or reference resolution.
 * The caller owns the project lifetime.
 */
class K2PsiApi(project: Project) : PsiApi {
    override val factory: PsiFactory = K2PsiFactory(project)
    override val builtinElementTypes: BuiltinElementTypes get() = K2BuiltinElementTypes
    override val supportsTreeEdits: Boolean = false
    override val supportsResolution: Boolean = false
}