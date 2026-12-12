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

package dev.karmakrafts.kcml.plugin

import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.plugin.CompilerOption
import dev.karmakrafts.kcml.api.plugin.CompilerPlugin
import dev.karmakrafts.kcml.api.plugin.ScopedOptionParser
import dev.karmakrafts.kcml.api.target.CompileTarget
import dev.karmakrafts.kcml.api.target.NativeArchitectureConfiguration
import dev.karmakrafts.kcml.extension.DefaultExtensionRegistry
import dev.karmakrafts.kcml.extension.ExtensionDispatcher
import dev.karmakrafts.kcml.ipm.IPMImpl
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.target.CompileTargetRegistryImpl
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.konan.target.KonanTarget
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

@InternalKcmlApi
@OptIn(ExperimentalCompilerApi::class)
class CompilationState {
    val owner: Thread = Thread.currentThread()
    lateinit var loggerFactory: MessageCollectorLoggerFactory
    val plugins: HashMap<String, CompilerPlugin> = HashMap()
    val metadata: HashMap<String, SerializablePluginMetadata> = HashMap()
    val sortedPlugins: LinkedHashMap<String, CompilerPlugin> = LinkedHashMap()
    val compileTargetRegistry: CompileTargetRegistryImpl = CompileTargetRegistryImpl()
    var compileTarget: CompileTarget? = null
    internal var konanTarget: KonanTarget? = null
    var nativeArchitecture: NativeArchitectureConfiguration? = null
    internal val pluginOptions: LinkedHashMap<String, List<Pair<CompilerOption, ScopedOptionParser>>> = LinkedHashMap()
    var commandLineProcessor: CommandLineProcessor? = null
    var arePluginsPreInitialized: Boolean = false
    var areOptionsProcessed: Boolean = false
    var arePluginsLoaded: Boolean = false
    var pluginClassLoader: URLClassLoader? = null
    val extensionRegistries: HashMap<String, DefaultExtensionRegistry> = HashMap()
    var dispatcher: ExtensionDispatcher? = null
    val ipms: ConcurrentHashMap<String, IPMImpl> = ConcurrentHashMap()
    val storages: ConcurrentHashMap<String, PluginStorageImpl> = ConcurrentHashMap()
    lateinit var logger: Logger
    var loadingPluginId: String? = null
}