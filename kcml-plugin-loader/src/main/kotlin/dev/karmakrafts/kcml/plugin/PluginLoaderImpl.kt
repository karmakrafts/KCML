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

import dev.karmakrafts.kcml.KCMLConstants
import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.extension.ExtensionRegistry
import dev.karmakrafts.kcml.api.ipm.IPM
import dev.karmakrafts.kcml.api.log.Logger
import dev.karmakrafts.kcml.api.plugin.CompilerPlugin
import dev.karmakrafts.kcml.api.plugin.InitializationContext
import dev.karmakrafts.kcml.api.plugin.Plugin
import dev.karmakrafts.kcml.api.plugin.PluginLoader
import dev.karmakrafts.kcml.api.plugin.PluginMetadata
import dev.karmakrafts.kcml.api.plugin.PluginStorage
import dev.karmakrafts.kcml.api.plugin.PreInitializationContext
import dev.karmakrafts.kcml.api.plugin.ScopedOptionParser
import dev.karmakrafts.kcml.api.plugin.nameOrId
import dev.karmakrafts.kcml.api.target.CompileTarget
import dev.karmakrafts.kcml.api.target.IdeCompileTarget
import dev.karmakrafts.kcml.api.target.NativeArchitectureConfiguration
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.OnlyOn
import dev.karmakrafts.kcml.config.K2CompilerConfig
import dev.karmakrafts.kcml.extension.DefaultExtensionRegistry
import dev.karmakrafts.kcml.extension.ExtensionDispatcher
import dev.karmakrafts.kcml.extension.SyntaxExtensionAdapter
import dev.karmakrafts.kcml.hooks.CommonHooks
import dev.karmakrafts.kcml.hooks.KCMLHookApi
import dev.karmakrafts.kcml.ipm.IPMImpl
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.target.CompileTargetRegistryImpl
import dev.karmakrafts.kcml.target.IdeCompileTargetImpl
import dev.karmakrafts.kcml.target.NativeTargetConfiguration
import dev.karmakrafts.kcml.util.connectVertices
import dev.karmakrafts.kcml.util.json
import dev.karmakrafts.kcml.util.kcmlCompileTarget
import dev.karmakrafts.kcml.util.kcmlNativeTarget
import dev.karmakrafts.kcml.util.kcmlPluginClasspaths
import io.github.alexandrepiveteau.graphs.DirectedGraph
import io.github.alexandrepiveteau.graphs.Vertex
import io.github.alexandrepiveteau.graphs.algorithms.topologicalSort
import io.github.alexandrepiveteau.graphs.builder.buildDirectedGraph
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import org.jetbrains.kotlin.cli.common.arguments.CommonCompilerArguments
import org.jetbrains.kotlin.cli.plugins.processCompilerPluginOptions
import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CliOptionProcessingException
import org.jetbrains.kotlin.compiler.plugin.CliOptionValue
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.compiler.plugin.parseLegacyPluginOption
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.MessageCollectorAccess
import org.jetbrains.kotlin.config.messageCollector
import org.jetbrains.kotlin.konan.target.KonanTarget
import java.lang.reflect.Modifier
import java.net.URL
import java.net.URLClassLoader
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import kotlin.io.path.Path
import kotlin.io.path.absolute

@OptIn(ExperimentalCompilerApi::class, InternalKcmlApi::class, KCMLHookApi::class)
object PluginLoaderImpl : PluginLoader {
    // Compiler invocations are isolated, while code generation workers share their parent's state.
    private val compilationState: InheritableThreadLocal<CompilationState> =
        object : InheritableThreadLocal<CompilationState>() {
            override fun initialValue(): CompilationState = CompilationState()
        }

    private var loggerFactory: MessageCollectorLoggerFactory
        get() = compilationState.get().loggerFactory
        set(value) {
            compilationState.get().loggerFactory = value
        }

    private val plugins: HashMap<String, CompilerPlugin>
        get() = compilationState.get().plugins

    private val metadata: HashMap<String, SerializablePluginMetadata>
        get() = compilationState.get().metadata

    private val sortedPlugins: LinkedHashMap<String, CompilerPlugin>
        get() = compilationState.get().sortedPlugins

    private val compileTargetRegistry: CompileTargetRegistryImpl
        get() = compilationState.get().compileTargetRegistry

    internal val compileTargetOrNull: CompileTarget?
        get() = compilationState.get().compileTarget

    internal val konanTargetOrNull: KonanTarget?
        get() = compilationState.get().konanTarget

    internal val nativeArchitectureOrNull: NativeArchitectureConfiguration?
        get() = compilationState.get().nativeArchitecture

    internal fun getCompileTarget(config: CompilerConfiguration): CompileTarget {
        val state = compilationState.get()
        return state.compileTarget ?: compileTargetRegistry.createTarget(K2CompilerConfig(config)).let { target ->
            @Suppress("KCML_TARGET_SPECIFIC_CODE") //
            if (target is NativeCompileTarget) {
                NativeTargetConfiguration.configure(target, config)
            } else {
                require(NativeTargetConfiguration.get(config) == null) { "Native target configuration requires a Native compile target" }
                target
            }
        }.also { target ->
            state.compileTarget = target
            state.konanTarget = NativeTargetConfiguration.selectedTarget(config)
            state.nativeArchitecture = NativeTargetConfiguration.architecture(config)
        }
    }

    private var arePluginsLoaded: Boolean
        get() = compilationState.get().arePluginsLoaded
        set(value) {
            compilationState.get().arePluginsLoaded = value
        }

    private var pluginClassLoader: URLClassLoader?
        get() = compilationState.get().pluginClassLoader
        set(value) {
            compilationState.get().pluginClassLoader = value
        }

    private val extensionRegistries: HashMap<String, DefaultExtensionRegistry>
        get() = compilationState.get().extensionRegistries

    private var dispatcher: ExtensionDispatcher?
        get() = compilationState.get().dispatcher
        set(value) {
            compilationState.get().dispatcher = value
        }

    internal val extensionDispatcher: ExtensionDispatcher
        get() = checkNotNull(dispatcher) { "KCML plugins have not been loaded" }

    internal val syntaxAdapterOrNull: SyntaxExtensionAdapter?
        get() = dispatcher?.syntaxAdapter

    private val preparingSyntax: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

    internal fun prepareSyntaxParsing(config: CompilerConfiguration): Boolean {
        if (preparingSyntax.get()) return false
        if (arePluginsLoaded) return syntaxAdapterOrNull != null
        if (!compilationState.get().arePluginsPreInitialized) return false
        preparingSyntax.set(true)
        try {
            setupLogging(config)
            loadAllPlugins(config)
            return syntaxAdapterOrNull != null
        }
        finally {
            preparingSyntax.remove()
        }
    }

    private val ipms: ConcurrentHashMap<String, IPMImpl>
        get() = compilationState.get().ipms

    private val storages: ConcurrentHashMap<String, PluginStorageImpl>
        get() = compilationState.get().storages

    override var logger: Logger
        get() = compilationState.get().logger
        set(value) {
            compilationState.get().logger = value
        }

    override var loadingPluginId: String?
        get() = compilationState.get().loadingPluginId
        set(value) {
            compilationState.get().loadingPluginId = value
        }

    @Synchronized
    internal fun reset() {
        val previous = compilationState.get()
        // A nested compiler invocation must not close its parent's plugin class loader.
        if (previous.owner === Thread.currentThread()) previous.pluginClassLoader?.close()
        compilationState.set(CompilationState())
    }

    private fun getOrCreateIpm(pluginId: String): IPM = ipms.getOrPut(pluginId) {
        IPMImpl(pluginId, this@PluginLoaderImpl)
    }

    private fun getOrCreateExtensionRegistry(pluginId: String): DefaultExtensionRegistry {
        return extensionRegistries.getOrPut(pluginId) { DefaultExtensionRegistry(this, pluginId, logger) }
    }

    private fun getOrCreatePluginStorage(pluginId: String): PluginStorageImpl {
        return storages.getOrPut(pluginId) { PluginStorageImpl(pluginId) }
    }

    override fun findIpm(pluginId: String): IPM? = ipms[pluginId]

    override fun getIpm(pluginId: String): IPM = requireNotNull(findIpm(pluginId)) {
        "No IPM for plugin with ID '$pluginId'"
    }

    override fun findPlugin(id: String): CompilerPlugin? = plugins[id]

    override fun getPlugin(id: String): CompilerPlugin = requireNotNull(findPlugin(id)) {
        "No plugin with ID '$id'"
    }

    override fun findMetadata(pluginId: String): PluginMetadata? = metadata[pluginId]

    override fun getMetadata(pluginId: String): PluginMetadata = requireNotNull(findMetadata(pluginId)) {
        "No metadata for plugin ID '$pluginId'"
    }

    override fun findExtensionRegistry(pluginId: String): ExtensionRegistry? = extensionRegistries[pluginId]

    override fun getExtensionRegistry(pluginId: String): ExtensionRegistry =
        requireNotNull(findExtensionRegistry(pluginId)) {
            "No extension registry for plugin ID '$pluginId'"
        }

    override fun findPluginStorage(pluginId: String): PluginStorage? = storages[pluginId]

    override fun getPluginStorage(pluginId: String): PluginStorage = requireNotNull(findPluginStorage(pluginId)) {
        "No plugin storage for plugin ID '$pluginId'"
    }

    override fun allPlugins(): List<String> = plugins.keys.toList()

    override fun allPluginsSorted(): List<String> {
        check(arePluginsLoaded) { "KCML plugins have not been loaded" }
        return sortedPlugins.keys.toList()
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun tryLoadMetadata( // @formatter:off
        pluginClass: Class<out CompilerPlugin>,
        pluginId: String
    ) { // @formatter:on
        try {
            pluginClass.getResourceAsStream("/META-INF/$pluginId.json")!!.use {
                metadata[pluginId] = json.decodeFromStream<SerializablePluginMetadata>(it)
            }
        } catch (_: Throwable) {
            logger.warn("Plugin with ID '$pluginId' has missing or malformed metadata, this should be fixed")
        }
    }

    @OptIn(MessageCollectorAccess::class)
    private fun setupLogging(config: CompilerConfiguration) {
        loggerFactory = MessageCollectorLoggerFactory(this, config.messageCollector)
        logger = loggerFactory("KCML")
    }

    private fun loadCandidates(
        urls: List<URL>,
        classLoaderFactory: (Array<URL>, ClassLoader) -> URLClassLoader = ::URLClassLoader,
        preparationExecutor: Executor? = null
    ): List<CompilerPlugin> {
        logger.info("Loading plugins")
        val parentClassLoader = this::class.java.classLoader
        val classLoader = classLoaderFactory(urls.toTypedArray(), parentClassLoader)
        pluginClassLoader = classLoader
        val classNames = PluginClassScanner.scan(urls, preparationExecutor)
        fun instantiate(className: String, loadClass: () -> Class<*>): CompilerPlugin? = try {
            val pluginClass = loadClass()
            if (!CompilerPlugin::class.java.isAssignableFrom(pluginClass)) {
                logger.warn("Annotated class '$className' does not implement CompilerPlugin, skipping load")
                null
            }
            else if (Modifier.isAbstract(pluginClass.modifiers) || pluginClass.isInterface) null
            else pluginClass.asSubclass(CompilerPlugin::class.java).getDeclaredConstructor().newInstance()
        } catch (error: Throwable) {
            logger.warn("Could not load plugin candidate '$className', skipping load", error)
            null
        }

        if (preparationExecutor == null) return classNames.mapNotNull { name ->
            instantiate(name) { classLoader.loadClass(name) }
        }
        val prepared = ArrayList<CompletableFuture<Result<Class<*>>>>()
        try {
            for (name in classNames) {
                // Only load/transform bytecode here; constructors and callbacks retain their loader state and order.
                prepared += CompletableFuture.supplyAsync(
                    { runCatching { classLoader.loadClass(name) } }, preparationExecutor
                )
            }
            return classNames.mapIndexedNotNull { index, name ->
                instantiate(name) { prepared[index].join().getOrThrow() }
            }
        }
        finally {
            // A rejected submission must not leave workers using a classloader that the caller is about to close.
            prepared.forEach { it.join() }
        }
    }

    // Used for regular direct compiler invocations
    private fun loadCandidates(config: CompilerConfiguration): List<CompilerPlugin> {
        return loadCandidates(config.kcmlPluginClasspaths.map { path ->
            val absolutePath = path.absolute().normalize()
            logger.debug("Found classpath dependency $absolutePath")
            absolutePath.toUri().toURL()
        })
    }

    // Used in cases where we abuse the regular pluginClasspaths for passing KCML plugins
    private fun loadCandidates(arguments: CommonCompilerArguments): List<CompilerPlugin> {
        return loadCandidates(arguments.pluginClasspaths.map { path ->
            val absolutePath = Path(path).absolute().normalize()
            logger.debug("Found classpath dependency $absolutePath")
            absolutePath.toUri().toURL()
        })
    }

    private fun loadMetadata(candidates: List<CompilerPlugin>) {
        for (plugin in candidates) {
            val pluginClass = plugin::class.java
            if (!pluginClass.isAnnotationPresent(Plugin::class.java)) {
                logger.warn("$pluginClass is missing the @Plugin annotation, skipping load")
                continue
            }
            val pluginId = pluginClass.getAnnotation(Plugin::class.java).id
            if (plugins.containsKey(pluginId)) {
                logger.error("Plugin with ID '$pluginId' was loaded more than once, check your plugin dependencies")
                continue
            }
            tryLoadMetadata(pluginClass, pluginId)
            plugins[pluginId] = plugin
        }
    }

    private fun loadPlugins(config: CompilerConfiguration) {
        val pluginConfig = K2CompilerConfig(config)
        for ([pluginId, plugin] in sortedPlugins) {
            try {
                loadingPluginId = pluginId
                plugin.init(InitializationContext( // @formatter:off
                    extensionRegistry = getOrCreateExtensionRegistry(pluginId),
                    config = pluginConfig,
                    loggerFactory = loggerFactory,
                    logger = loggerFactory.getForPlugin(pluginId),
                    loader = this,
                    ipm = getOrCreateIpm(pluginId),
                    storage = getOrCreatePluginStorage(pluginId),
                    compileTarget = getCompileTarget(config)
                )
                ) // @formatter:on
            } catch (error: Throwable) {
                logger.error("Could not load plugin with ID '$pluginId'", error)
            }
        }
        loadingPluginId = null
    }

    private fun processIpms() {
        logger.info("Processing IPMs..")
        for ([pluginId, plugin] in sortedPlugins) {
            logger.info("Processing IPMs for plugin '$pluginId'")
            plugin.processIpms(getIpm(pluginId))
        }
    }

    private fun preInitializePlugins(config: CompilerConfiguration, candidates: () -> List<CompilerPlugin>) {
        val state = compilationState.get()
        if (state.arePluginsPreInitialized) return
        val candidates = candidates()
        logger.info("Found ${candidates.size} plugin candidates")
        // Try to load metadata for all plugins
        loadMetadata(candidates)
        sortedPlugins.putAll(sortPlugins())
        // Log plugin load order for debugging purposes
        val sortedNames = sortedPlugins.keys.joinToString { pluginId -> findMetadata(pluginId)?.nameOrId ?: pluginId }
        logger.info("Sorted plugins into load order: $sortedNames")
        try {
            for ([pluginId, plugin] in sortedPlugins) {
                loadingPluginId = pluginId
                plugin.registerTargets(compileTargetRegistry)
            }
            if (config.kcmlNativeTarget != null) getCompileTarget(config)
            for ([pluginId, plugin] in sortedPlugins) {
                loadingPluginId = pluginId
                val context = PreInitializationContext( // @formatter:off
                    storage = getOrCreatePluginStorage(pluginId),
                    compileTarget = getCompileTarget(config)
                ) // @formatter:on
                plugin.preInit(context)
                state.pluginOptions[pluginId] = context.snapshotOptions()
            }
        }
        finally {
            loadingPluginId = null
        }
        state.arePluginsPreInitialized = true
    }

    private fun processPluginOptions(config: CompilerConfiguration, options: Iterable<String>?) {
        val state = compilationState.get()
        if (state.areOptionsProcessed) return
        val processor = createOptionsProcessor()
        val values = parseOptions(options).filter { it.pluginId == KCMLConstants.PLUGIN_ID }
        processCompilerPluginOptions(processor, values, config)
        state.areOptionsProcessed = true
    }

    private fun parseOptions(options: Iterable<String>?): List<CliOptionValue> =
        (options ?: emptyList()).map { option ->
            parseLegacyPluginOption(option) ?: throw CliOptionProcessingException("Wrong plugin option format: $option")
        }

    private fun createOptionsProcessor(): CommandLineProcessor {
        val delegates = LinkedHashMap<AbstractCliOption, ScopedOptionParser>()
        val names = HashSet<String>()

        for ((pluginId, options) in compilationState.get().pluginOptions) {
            for ((option, parser) in options) {
                val optionName = "$pluginId${option.optionName.replaceFirstChar { it.uppercase() }}"
                require(names.add(optionName)) { "Duplicate KCML option '$optionName'" }
                val scopedOption = CliOption(
                    optionName = optionName,
                    valueDescription = option.valueDescription,
                    description = option.description,
                    required = option.required,
                    allowMultipleOccurrences = option.allowMultipleOccurrences
                )
                delegates[scopedOption] = parser
            }
        }

        return object : CommandLineProcessor {
            override val pluginId: String = KCMLConstants.PLUGIN_ID
            override val pluginOptions: Collection<AbstractCliOption> = delegates.keys

            override fun processOption(option: AbstractCliOption, value: String, configuration: CompilerConfiguration) {
                delegates.getValue(option)(value, K2CompilerConfig(configuration))
            }
        }
    }

    val commandLineProcessor: CommandLineProcessor
        get() = checkNotNull(compilationState.get().commandLineProcessor) { "KCML has not been pre-initialized" }

    @Synchronized
    fun preInitialize(config: CompilerConfiguration) {
        reset()
        setupLogging(config)
        preInitializePlugins(config) { loadCandidates(config) }
        compilationState.get().commandLineProcessor = createOptionsProcessor()
        compilationState.get().areOptionsProcessed = true
    }

    private fun loadAllPlugins(
        config: CompilerConfiguration,
        options: Iterable<String>? = CommonHooks.compilerArgumentsOrNull?.pluginOptions?.asIterable(),
        candidates: () -> List<CompilerPlugin> = { loadCandidates(config) }
    ) {
        if (arePluginsLoaded) return
        preInitializePlugins(config, candidates)
        processPluginOptions(config, options)
        // Load all plugins in the proper order
        loadPlugins(config)
        // Invoke all inter-plugin messaging
        processIpms()
        logger.info("Initialized ${plugins.size} plugins")
        extensionRegistries.values.forEach(DefaultExtensionRegistry::freeze)
        dispatcher = ExtensionDispatcher(this, extensionRegistries, config, loggerFactory)
        arePluginsLoaded = true
    }

    private fun standaloneConfiguration(
        config: CompilerConfiguration, options: Iterable<String>?, fallbackTarget: String? = null
    ): CompilerConfiguration {
        if (config.kcmlCompileTarget != null) return config
        val target = parseOptions(options).lastOrNull { (val pluginId, val optionName) ->
            pluginId == "${KCMLConstants.PLUGIN_ID}.bootstrap" && optionName == "compileTarget"
        }?.value ?: fallbackTarget ?: return config
        // Incremental JS/Wasm link contexts omit bootstrap settings and may be read-only.
        return config.copy().apply { kcmlCompileTarget = target }
    }

    internal fun <T> withState(state: CompilationState, action: CompilationState.() -> T): T {
        val previous = compilationState.get()
        compilationState.set(state)
        return try {
            action(state)
        }
        finally {
            compilationState.set(previous)
        }
    }

    @OnlyOn(IdeCompileTarget::class)
    @JvmOverloads
    fun loadForIde(
        config: CompilerConfiguration,
        pluginPaths: List<URL>,
        options: List<String> = emptyList(),
        classLoaderFactory: (Array<URL>, ClassLoader) -> URLClassLoader = ::URLClassLoader
    ): IdeSyntaxSession = loadForIde(config, pluginPaths, options, classLoaderFactory, null)

    @OnlyOn(IdeCompileTarget::class)
    fun loadForIde(
        config: CompilerConfiguration,
        pluginPaths: List<URL>,
        options: List<String>,
        classLoaderFactory: (Array<URL>, ClassLoader) -> URLClassLoader,
        preparationExecutor: Executor?
    ): IdeSyntaxSession {
        val state = CompilationState().apply { compileTarget = IdeCompileTargetImpl }
        try {
            withState(state) {
                setupLogging(config)
                loadAllPlugins(config, options) { loadCandidates(pluginPaths, classLoaderFactory, preparationExecutor) }
            }
        } catch (error: Throwable) {
            state.pluginClassLoader?.close()
            throw error
        }
        return IdeSyntaxSession(state)
    }

    // Invoked standalone for things like linking tasks
    @Synchronized
    fun loadAndInvokeStandalone(config: CompilerConfiguration, arguments: CommonCompilerArguments) {
        val options = arguments.pluginOptions.asIterable()
        val loaderConfig = standaloneConfiguration(config, options)
        setupLogging(loaderConfig)
        loadAllPlugins(loaderConfig, options) { loadCandidates(arguments) }
    }

    @Synchronized
    fun loadAndInvokeStandalone(config: CompilerConfiguration, pluginPaths: List<URL>, fallbackTarget: String? = null) {
        val options = CommonHooks.compilerArgumentsOrNull?.pluginOptions?.asIterable()
        val loaderConfig = standaloneConfiguration(config, options, fallbackTarget)
        setupLogging(loaderConfig)
        loadAllPlugins(loaderConfig, options) { loadCandidates(pluginPaths) }
    }

    // Invoked through a delegate IR plugin
    @Synchronized
    fun CompilerPluginRegistrar.ExtensionStorage.loadAndInvoke(config: CompilerConfiguration) {
        setupLogging(config)
        loadAllPlugins(config)
        // Register adapters for extension dispatcher
        extensionDispatcher.registerAdapters(this, config, loggerFactory)
        logger.info("Registered extension adapters")
    }

    private fun buildPluginGraph(): Pair<DirectedGraph, HashMap<String, Vertex>> {
        val vertices = HashMap<String, Vertex>()
        val loadedPlugins = allPlugins()
        val graph = buildDirectedGraph {
            // First create a vertex for each plugin in the graph
            for (pluginId in loadedPlugins) {
                val vertex = addVertex()
                vertices[pluginId] = vertex
            }
            // Then connect vertices according to each plugins dependency metadata
            for (pluginId in loadedPlugins) {
                val pluginVertex = vertices[pluginId]!!
                val pluginMetadata = metadata[pluginId] ?: continue
                for ([dependencyId, required, order, requiredVersion] in pluginMetadata.dependencies) {
                    // Handle required dependencies
                    if (dependencyId !in loadedPlugins) {
                        if (required) {
                            logger.error("Plugin '$pluginId' is missing required dependency '$dependencyId'")
                        }
                        continue
                    }
                    // Check version requirement if present
                    val dependencyMetadata = metadata[dependencyId]
                    val dependencyVersion = dependencyMetadata?.version
                    if (requiredVersion != null) { // No constraints mean any version is accepted
                        if (dependencyVersion == null || !requiredVersion.isSatisfiedBy(dependencyVersion)) {
                            logger.error("Plugin '$pluginId' requested dependency '$dependencyId' version $requiredVersion, but got $dependencyVersion")
                            continue
                        }
                    }
                    // Connect the vertices according to load order
                    val dependencyVertex = vertices[dependencyId]!!
                    order.connectVertices(pluginVertex, dependencyVertex, this)
                }
            }
        }
        return graph to vertices
    }

    private fun sortPlugins(): LinkedHashMap<String, CompilerPlugin> {
        val [graph, vertices] = buildPluginGraph()
        // Apply topological sort to bring plugins into dependency order
        val sorted = LinkedHashMap<String, CompilerPlugin>()
        try {
            val sortedVertices = graph.topologicalSort()
            for (vertex in sortedVertices) {
                val pluginId = vertices.entries.find { it.value == vertex }?.key
                if (pluginId == null) {
                    logger.error("Could not find plugin with ID '$pluginId' while sorting")
                    continue
                }
                val instance = plugins[pluginId]
                if (instance == null) {
                    logger.error("Could not retrieve plugin instance for id '$pluginId'")
                    continue
                }
                sorted[pluginId] = instance
            }
        } catch (error: IllegalArgumentException) {
            logger.error("Detected dependency cycle while sorting plugins", error)
        }
        return sorted
    }
}