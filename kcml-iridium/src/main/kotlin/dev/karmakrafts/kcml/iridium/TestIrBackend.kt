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

package dev.karmakrafts.kcml.iridium

import dev.karmakrafts.iridium.pipeline.CompilerTarget
import dev.karmakrafts.kcml.api.backend.BackendType
import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.log.LoggerFactory
import dev.karmakrafts.kcml.api.plugin.PluginLoader
import dev.karmakrafts.kcml.api.target.CompileTarget
import org.jetbrains.kotlin.config.CompilerConfiguration

/**
 * Provides KCML IR backend services for an Iridium compilation.
 *
 * Built-ins and declaration lookup use the active IR callback's compiler context. Logging uses
 * console-backed test loggers, and the plugin loader exposes no loaded plugins.
 *
 * @param compilerTarget Iridium target to expose as a KCML compile target.
 * @param config compiler configuration for the compilation.
 */
public class TestIrBackend( // @formatter:off
    private val compilerTarget: CompilerTarget,
    config: CompilerConfiguration
) : IrBackend { // @formatter:on
    /** Identifies the IR backend supplied by the Iridium test integration. */
    public companion object Type : BackendType

    /** Backend type identifying this Iridium test backend. */
    override val type: BackendType get() = Type

    /** Plugin settings for the current Iridium compilation. */
    override val config: CompilerConfig = TestCompilerConfig(config, compilerTarget)


    /** Fixed plugin ID used by the Iridium test integration. */
    override val pluginId: String = "iridium"

    /** Lazily created KCML descriptor for the configured Iridium compiler target. */
    override val compileTarget: CompileTarget by lazy { compilerTarget.createCompileTarget(config) }

    /** Lazily created factory for named console-backed test loggers. */
    override val loggerFactory: LoggerFactory by lazy { TestLoggerFactory() }

    /** Logger named `Iridium` used by this backend. */
    override val logger: Logger by lazy { loggerFactory("Iridium") }

    /** Lazily created test loader that exposes no loaded plugins. */
    override val loader: PluginLoader by lazy { TestPluginLoader(logger) }
}