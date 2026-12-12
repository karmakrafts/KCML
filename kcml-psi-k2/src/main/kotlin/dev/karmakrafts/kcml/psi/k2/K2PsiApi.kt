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
import dev.karmakrafts.kcml.api.psi.InternalPsiApi
import dev.karmakrafts.kcml.api.psi.PsiApi
import dev.karmakrafts.kcml.api.psi.PsiFactory
import org.jetbrains.kotlin.com.intellij.openapi.project.Project

/**
 * PSI provider for a Kotlin compiler project, without in-place tree edits or reference resolution.
 * The caller owns the project lifetime.
 */
class K2PsiApi(project: Project? = null) : PsiApi {
    companion object {
        private object GlobalProvider : PsiApi {
            val projectApi: ThreadLocal<K2PsiApi> = ThreadLocal()
            private val projectlessApi: K2PsiApi = K2PsiApi()

            override val factory: PsiFactory get() = (projectApi.get() ?: projectlessApi).factory
            override val builtinElementTypes: BuiltinElementTypes get() = projectlessApi.builtinElementTypes
            override val supportsTreeEdits: Boolean get() = projectlessApi.supportsTreeEdits
            override val supportsResolution: Boolean get() = projectlessApi.supportsResolution

            @OptIn(InternalPsiApi::class)
            fun install() = PsiApi.init(this)
        }

        /** Installs the K2 provider once per classloader. */
        fun initialize(): Unit = installation

        private val installation: Unit by lazy { GlobalProvider.install() }

        /** Makes project-backed factories available through [PsiApi] for the duration of [action]. */
        fun <T> withProject(project: Project, action: () -> T): T {
            initialize()
            val previous = GlobalProvider.projectApi.get()
            GlobalProvider.projectApi.set(K2PsiApi(project))
            try {
                return action()
            }
            finally {
                if (previous == null) GlobalProvider.projectApi.remove() else GlobalProvider.projectApi.set(previous)
            }
        }
    }

    override val factory: PsiFactory = K2PsiFactory(project)
    override val builtinElementTypes: BuiltinElementTypes get() = K2BuiltinElementTypes
    override val supportsTreeEdits: Boolean = false
    override val supportsResolution: Boolean = false
}