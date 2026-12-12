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

package dev.karmakrafts.kcml.api.frontend

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.psi.PsiApi

/**
 * Provides the compiler context for syntax extensions before a FIR session exists.
 * Use [Frontend.logger] to report diagnostics for the owning plugin.
 * Use [PsiApi] for PSI services; factories that create PSI trees require a project-backed callback.
 */
@ExperimentalKcmlApi
public interface SyntaxFrontend : Frontend {
    /** Compiler configuration for the active compilation or IDE syntax session. */
    public val config: CompilerConfig
}