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

import org.jetbrains.kotlin.CoreEnvironmentDeprecation
import org.jetbrains.kotlin.cli.extensionsStorage
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.cli.jvm.compiler.setupIdeaStandaloneExecution
import org.jetbrains.kotlin.com.intellij.openapi.Disposable
import org.jetbrains.kotlin.com.intellij.openapi.application.ApplicationManager
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar.ExtensionStorage
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfiguration.Internals
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

@OptIn(CoreEnvironmentDeprecation::class, ExperimentalCompilerApi::class, Internals::class)
abstract class K2PsiTestFixture {
    private lateinit var disposable: Disposable
    protected lateinit var api: K2PsiApi
        private set

    @BeforeTest
    fun setUp() {
        disposable = Disposer.newDisposable()
        setupIdeaStandaloneExecution()
        val environment = KotlinCoreEnvironment.createForProduction(
            disposable,
            CompilerConfiguration().apply { extensionsStorage = ExtensionStorage() },
            EnvironmentConfigFiles.JVM_CONFIG_FILES
        )
        api = K2PsiApi(environment.project)
    }

    @AfterTest
    fun tearDown() {
        ApplicationManager.getApplication().runWriteAction { Disposer.dispose(disposable) }
    }
}