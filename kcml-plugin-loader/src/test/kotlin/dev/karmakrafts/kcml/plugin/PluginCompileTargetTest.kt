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

import dev.karmakrafts.kcml.api.ExperimentalKcmlApi
import dev.karmakrafts.kcml.api.InternalKcmlApi
import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.config.CompilerConfig
import dev.karmakrafts.kcml.api.config.CompilerConfigKey
import dev.karmakrafts.kcml.api.extension.ExtensionDependency
import dev.karmakrafts.kcml.api.extension.FirExtension
import dev.karmakrafts.kcml.api.extension.syntax.SyntaxExtension
import dev.karmakrafts.kcml.api.frontend.FirFrontend
import dev.karmakrafts.kcml.api.frontend.SyntaxFrontend
import dev.karmakrafts.kcml.api.plugin.CompilerPlugin
import dev.karmakrafts.kcml.api.plugin.InitializationContext
import dev.karmakrafts.kcml.api.plugin.Plugin
import dev.karmakrafts.kcml.api.plugin.PreInitializationContext
import dev.karmakrafts.kcml.api.psi.PsiLexer
import dev.karmakrafts.kcml.api.target.CompileTarget
import dev.karmakrafts.kcml.api.target.CompileTargetFactory
import dev.karmakrafts.kcml.api.target.CompileTargetRegistry
import dev.karmakrafts.kcml.api.target.CompileTargetType
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.NativeBinaryFormat
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.NativePlatform
import dev.karmakrafts.kcml.api.target.WasmCompileTarget
import dev.karmakrafts.kcml.api.target.nativeArchitecture
import dev.karmakrafts.kcml.backend.create
import dev.karmakrafts.kcml.config.K2CompilerConfig
import dev.karmakrafts.kcml.extension.FirExtensionAdapter
import dev.karmakrafts.kcml.hooks.CommonHooks
import dev.karmakrafts.kcml.hooks.KCMLHookApi
import dev.karmakrafts.kcml.hooks.llvm.NativeTargetHooks
import dev.karmakrafts.kcml.log.MessageCollectorLoggerFactory
import dev.karmakrafts.kcml.target.CompileTargetRegistryImpl
import dev.karmakrafts.kcml.target.describe
import dev.karmakrafts.kcml.util.kcmlCompileTarget
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.cli.common.arguments.K2JVMCompilerArguments
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.PrivateSessionConstructor
import org.jetbrains.kotlin.fir.SessionConfiguration
import org.jetbrains.kotlin.fir.caches.FirCachesFactory
import org.jetbrains.kotlin.fir.caches.FirThreadUnsafeCachesFactory
import org.jetbrains.kotlin.konan.config.konanTarget
import org.jetbrains.kotlin.konan.target.BinaryFormat
import org.jetbrains.kotlin.konan.target.HostManager
import org.jetbrains.kotlin.konan.target.KonanTarget
import org.jetbrains.kotlin.lexer.KotlinLexer
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.platform.TargetPlatform
import org.jetbrains.kotlin.platform.js.JsPlatforms
import org.jetbrains.kotlin.platform.jvm.JvmPlatforms
import org.jetbrains.kotlin.platform.konan.NativePlatformWithTarget
import org.jetbrains.kotlin.platform.toTargetPlatform
import org.jetbrains.kotlin.platform.wasm.WasmPlatforms
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue


@Plugin("target_wiring_test")
@OptIn(ExperimentalKcmlApi::class)
class TargetWiringTestPlugin : CompilerPlugin {
    var creationCount: Int = 0
    lateinit var preInitTarget: CompileTarget
    lateinit var initTarget: CompileTarget

    override fun registerTargets(registry: CompileTargetRegistry) {
        for (alias in listOf("custom_jvm", "custom_js", "custom_native", "custom_wasm")) {
            registry.register(object : CompileTargetType {
                override val aliases: Set<String> = setOf(alias)
            }, CompileTargetFactory { config ->
                assertEquals(alias, config.targetName)
                ++creationCount
                when (alias) {
                    "custom_jvm" -> object : JvmCompileTarget {
                        override val name: String = "Custom Android"
                        override val isAndroid: Boolean = true
                    }

                    "custom_js" -> object : JsCompileTarget {
                        override val name: String = "Custom JS"
                    }

                    "custom_native" -> object : NativeCompileTarget {
                        override val name: String = "Custom Native"
                        override val platform = NativePlatform(
                            "custom_linux_x64",
                            NativePlatform.Family("LINUX", "kexe", "lib", "so", "lib", "a"),
                            NativePlatform.Architecture("X64", 64)
                        )
                        override val architecture = nativeArchitecture { binaryFormat = NativeBinaryFormat.PE_COFF }
                    }

                    else -> object : WasmCompileTarget {
                        override val name: String = "Custom Wasm"
                    }
                }
            })
        }
    }

    override fun preInit(context: PreInitializationContext) {
        preInitTarget = context.compileTarget
    }

    override fun init(context: InitializationContext) {
        initTarget = context.compileTarget
        context.extensionRegistry.register(object : SyntaxExtension {
            override val id: String = "target"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun createLexer(delegate: PsiLexer, frontend: SyntaxFrontend): PsiLexer {
                assertSame(initTarget, frontend.compileTarget)
                return delegate
            }
        })
    }
}

@OptIn(KCMLHookApi::class, CompilerConfiguration.Internals::class, InternalKcmlApi::class, ExperimentalKcmlApi::class)
class PluginCompileTargetTest {
    private fun withTarget(alias: String, action: (CompilerConfiguration, TargetWiringTestPlugin) -> Unit) {
        val directory = Files.createTempDirectory(Path.of("build"), "plugin-target-")
        try {
            val pluginClass = TargetWiringTestPlugin::class.java
            val classResource = pluginClass.name.replace('.', '/') + ".class"
            val classFile = directory.resolve(classResource)
            Files.createDirectories(classFile.parent)
            pluginClass.getResourceAsStream("/$classResource")!!.use { Files.copy(it, classFile) }
            CommonHooks.onExecImpl(K2JVMCompiler(), K2JVMCompilerArguments())
            val config = CompilerConfiguration().apply { kcmlCompileTarget = alias }
            PluginLoaderImpl.loadAndInvokeStandalone(config, listOf(directory.toUri().toURL()))
            action(config, PluginLoaderImpl.getPlugin("target_wiring_test") as TargetWiringTestPlugin)
        }
        finally {
            CommonHooks.onExecImpl(K2JVMCompiler(), K2JVMCompilerArguments())
            directory.toFile().deleteRecursively()
        }
    }

    private fun backend(config: CompilerConfiguration, platform: TargetPlatform): IrBackend {
        val context = Proxy.newProxyInstance(
            IrPluginContext::class.java.classLoader, arrayOf(IrPluginContext::class.java)
        ) { _, method, _ ->
            check(method.name == "getPlatform") { "Unexpected context access: ${method.name}" }
            platform
        } as IrPluginContext
        val loggerFactory = MessageCollectorLoggerFactory(PluginLoaderImpl, MessageCollector.NONE)
        return IrBackend.create(
            "target_wiring_test", context, config, loggerFactory, PluginLoaderImpl.logger, PluginLoaderImpl
        )
    }

    @Test
    fun `target selection checks the matching type's compiler configuration predicate`() {
        val enabled = CompilerConfigKey<Boolean>("enabled")
        val conditionalType = object : CompileTargetType {
            override val aliases: Set<String> = setOf("conditional_jvm")

            override fun isSelected(config: CompilerConfig): Boolean = config[enabled] == true
        }
        val target = object : JvmCompileTarget {
            override val name: String = "Conditional JVM"
            override val type: CompileTargetType = conditionalType
            override val isAndroid: Boolean = false
        }
        val registry = CompileTargetRegistryImpl()
        registry.register(conditionalType) { target }
        val config = K2CompilerConfig(CompilerConfiguration().apply { kcmlCompileTarget = "conditional_jvm" })

        assertFailsWith<NoSuchElementException> { registry.createTarget(config) }
        config.put(enabled, true)
        assertSame(target, registry.createTarget(config))
    }

    @Test
    @OptIn(PrivateSessionConstructor::class, SessionConfiguration::class)
    fun `frontends retain the selected custom target`() = withTarget("custom_jvm") { config, plugin ->
        val lexer = KotlinLexer()
        assertSame(lexer, PluginLoaderImpl.syntaxAdapterOrNull!!.createLexer(lexer))
        val extension = object : FirExtension {
            override val id: String = "target"

            override fun hasPackage(frontend: FirFrontend, packageName: String): Boolean {
                assertSame(plugin.initTarget, frontend.compileTarget)
                assertEquals("test", packageName)
                return true
            }
        }
        val session = object : FirSession(FirSession.Kind.Source) {}.apply {
            register(FirCachesFactory::class, FirThreadUnsafeCachesFactory)
        }
        val loggerFactory = MessageCollectorLoggerFactory(PluginLoaderImpl, MessageCollector.NONE)
        val adapter = FirExtensionAdapter(
            PluginLoaderImpl, config, loggerFactory, session, listOf("target_wiring_test" to extension)
        )
        assertTrue(adapter.hasPackage(FqName("test")))
        assertEquals(1, plugin.creationCount)
    }

    @Test
    fun `JVM backend retains custom Android target`() = withTarget("custom_jvm") { config, plugin ->
        val backend = backend(config, JvmPlatforms.defaultJvmPlatform)
        assertSame(plugin.initTarget, backend.compileTarget)
        assertTrue((backend.compileTarget as JvmCompileTarget).isAndroid)
    }

    @Test
    fun `JS backend retains custom target`() = withTarget("custom_js") { config, plugin ->
        assertSame(plugin.initTarget, backend(config, JsPlatforms.defaultJsPlatform).compileTarget)
    }

    @Test
    fun `Native backend accepts custom Konan platform`() = withTarget("custom_native") { config, plugin ->
        val target = plugin.initTarget as NativeCompileTarget
        val konanTarget = checkNotNull(PluginLoaderImpl.konanTargetOrNull)
        val backend = backend(config, NativePlatformWithTarget(konanTarget).toTargetPlatform())
        assertSame(target, backend.compileTarget)
        assertEquals(target.platform, konanTarget.describe())
        assertEquals(target.platform.name, config.konanTarget)
    }

    @Test
    fun `Wasm backend retains custom target`() = withTarget("custom_wasm") { config, plugin ->
        assertSame(plugin.initTarget, backend(config, WasmPlatforms.wasmJs).compileTarget)
    }

    @Test
    fun `target is realized once and shared between lifecycle phases`() = withTarget("custom_jvm") { _, plugin ->
        assertEquals(1, plugin.creationCount)
        assertSame(plugin.preInitTarget, plugin.initTarget)
    }

    @Test
    fun `code generation workers inherit the selected target`() = withTarget("custom_jvm") { config, plugin ->
        val result = CompletableFuture<CompileTarget>()
        val worker = Thread {
            try {
                result.complete(PluginLoaderImpl.getCompileTarget(config))
            } catch (error: Throwable) {
                result.completeExceptionally(error)
            }
        }
        try {
            worker.start()
            assertSame(plugin.initTarget, result.get(10, TimeUnit.SECONDS))
            assertEquals(1, plugin.creationCount)
        }
        finally {
            worker.join(10_000)
        }
    }

    @Test
    fun `native target hooks are scoped to the current compilation`() = withTarget("custom_native") { _, _ ->
        val target = checkNotNull(PluginLoaderImpl.konanTargetOrNull)
        assertSame(target, NativeTargetHooks.onGetTargetValues()!!.single { it.name == target.name })
        assertSame(target, NativeTargetHooks.onGetEnabled(HostManager())!!.single { it.name == target.name })
        assertFalse(KonanTarget.predefinedTargets.containsKey(target.name))
        assertEquals(BinaryFormat.PE_COFF, NativeTargetHooks.onBinaryFormat(target))
        assertNull(NativeTargetHooks.onBinaryFormat(KonanTarget.LINUX_X64))

        CommonHooks.onExecImpl(K2JVMCompiler(), K2JVMCompilerArguments())

        assertNull(PluginLoaderImpl.compileTargetOrNull)
        assertNull(PluginLoaderImpl.konanTargetOrNull)
        assertNull(NativeTargetHooks.onGetTargetValues())
        assertNull(NativeTargetHooks.onGetEnabled(HostManager()))
        val config = CompilerConfiguration().apply { kcmlCompileTarget = "jvm" }
        assertFalse((PluginLoaderImpl.getCompileTarget(config) as JvmCompileTarget).isAndroid)
    }

    @Test
    fun `incompatible target is not silently replaced by a built in target`() = withTarget("custom_js") { config, _ ->
        assertFailsWith<ClassCastException> {
            backend(config, JvmPlatforms.defaultJvmPlatform).compileTarget
        }
    }
}