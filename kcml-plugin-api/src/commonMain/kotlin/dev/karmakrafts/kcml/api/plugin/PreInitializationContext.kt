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

package dev.karmakrafts.kcml.api.plugin

import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.target.CompileTarget
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.updateAndFetch

/**
 * Parses a value for one option registered with [PreInitializationContext.addOption].
 *
 * Receives the raw string value and the compiler configuration later supplied to [CompilerPlugin.init].
 * The parser is responsible for validating and converting the value before storing its result.
 */
public typealias ScopedOptionParser = (value: String, config: CompilerConfig) -> Unit

/**
 * Context supplied to [CompilerPlugin.preInit] before the host initializes the plugin's extensions.
 *
 * KCML snapshots the registered options and parsers after pre-initialization, then processes option
 * values before calling [CompilerPlugin.init]. Option names are local to the plugin; KCML prefixes
 * them with the plugin ID and uppercases their first character when exposing them on the command line.
 *
 * @property storage storage owned by this plugin for the current compiler invocation; the same
 *   instance is supplied through [InitializationContext.storage] during initialization.
 * @property compileTarget The compile target the compiler was invoked for.
 */
public open class PreInitializationContext( // @formatter:off
    final override val storage: PluginStorage,
    final override val compileTarget: CompileTarget
) : AbstractPluginContext() {
    private val options: AtomicReference<List<Pair<CompilerOption, ScopedOptionParser>>> = AtomicReference(emptyList())

    /**
     * Registers an option definition and the parser for its values.
     *
     * The parser runs once for each supplied occurrence of this option. Registration does not invoke
     * the parser; values are processed after pre-initialization and before [CompilerPlugin.init].
     *
     * @param option option definition with an unprefixed, plugin-local name.
     * @param parser validates and stores each value in the compiler configuration.
     */
    public fun addOption(option: CompilerOption, parser: ScopedOptionParser) {
        val _ = options.updateAndFetch { it + (option to parser) }
    }

    /**
     * Creates and registers a compiler CLI option and its value parser.
     *
     * For example, a plugin with ID `example` registering `enabled` exposes the option as
     * `-P plugin:kcml:exampleEnabled=<value>`.
     *
     * @param optionName unprefixed, plugin-local option name.
     * @param valueDescription description of the expected value shown in compiler help.
     * @param description description of the option shown in compiler help.
     * @param required whether the compiler requires a value for this option; defaults to `true`.
     * @param allowMultipleOccurrences whether the option may be supplied more than once; defaults to `false`.
     * @param parser validates and stores each supplied value in the compiler configuration before [CompilerPlugin.init].
     */
    public fun addOption(
        optionName: String,
        valueDescription: String,
        description: String,
        required: Boolean = true,
        allowMultipleOccurrences: Boolean = false,
        parser: ScopedOptionParser
    ): Unit =
        addOption(CompilerOption(optionName, valueDescription, description, required, allowMultipleOccurrences), parser)

    /** Snapshots the registered options and parsers before the loader applies command-line prefixes. */
    @InternalKcmlApi
    public fun snapshotOptions(): List<Pair<CompilerOption, ScopedOptionParser>> = options.load().toList()
}