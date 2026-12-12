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
import dev.karmakrafts.iridium.pipeline.defaultPipelineSpec
import dev.karmakrafts.iridium.runCompilerTest
import dev.karmakrafts.kcml.api.backend.Backend
import dev.karmakrafts.kcml.api.backend.IrBackend
import dev.karmakrafts.kcml.api.config.CompilerConfigKey
import dev.karmakrafts.kcml.api.extension.ExtensionDependency
import dev.karmakrafts.kcml.api.extension.FirExtension
import dev.karmakrafts.kcml.api.extension.IrExtension
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.frontend.FirFrontend
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrModule
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.target.JsCompileTarget
import dev.karmakrafts.kcml.api.target.JvmCompileTarget
import dev.karmakrafts.kcml.api.target.NativeCompileTarget
import dev.karmakrafts.kcml.api.target.WasmCompileTarget
import dev.karmakrafts.kcml.ir.k2.element.asK2IrElement
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey
import org.jetbrains.kotlin.fir.extensions.PluginServicesInitialization
import org.jetbrains.kotlin.fir.extensions.extensionService
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.konan.config.konanTarget
import org.jetbrains.kotlin.name.FqName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(PluginServicesInitialization::class, UnsafeDuringIrConstructionAPI::class)
class CompilerPipelineBuilderExtensionsTest {
    @Test
    fun `KCML extensions receive active compiler state on every target`() {
        val marker = CompilerConfigurationKey.create<String>("kcml-iridium test marker")
        val backendMarker = CompilerConfigKey<String>("kcml-iridium backend marker")
        for (target in CompilerTarget.entries) {
            lateinit var config: CompilerConfiguration
            val frontends = ArrayList<FirFrontend>()
            val backends = ArrayList<IrBackend>()
            val modules = ArrayList<IrModule>()
            val intTypes = ArrayList<IrType>()
            runCompilerTest {
                pipeline {
                    defaultPipelineSpec()
                    kcmlFirExtension(object : FirExtension {
                        override val id: String = "fir"
                        override val dependencies: List<ExtensionDependency> = emptyList()

                        override fun getTopLevelClassIds(frontend: FirFrontend): Set<FirClassId> {
                            frontends += frontend
                            return emptySet()
                        }
                    })
                    kcmlIrExtension(object : IrExtension {
                        override val id: String = "ir"
                        override val dependencies: List<ExtensionDependency> = emptyList()

                        override fun process(module: IrModule, backend: IrBackend) {
                            modules += module
                            backends += backend
                            intTypes += IrApi.builtinTypes.intType
                        }
                    })
                    compilerTarget = target
                    config {
                        config = this
                        put(marker, target.name)
                        TestCompilerConfig(this, target).put(backendMarker, target.name)
                        if (target == CompilerTarget.NATIVE) konanTarget = "linux_x64"
                    }
                }
                source("class Example\nfun answer(): Int = 42")
                compiler shouldNotReport { error() }
                result firMatches {
                    assertTrue(frontends.isNotEmpty(), "$target: FIR extension was not invoked")
                    for (frontend in frontends) {
                        assertIs<TestFirFrontend>(frontend)
                        assertSame(element.moduleData.session, frontend.session)
                        assertSame(config, frontend.config)
                        frontend.config[marker] shouldBe target.name
                        assertSame(frontend.compileTarget, frontend.compileTarget)
                        when (target) {
                            CompilerTarget.JVM -> assertIs<JvmCompileTarget>(frontend.compileTarget)
                            CompilerTarget.JS -> assertIs<JsCompileTarget>(frontend.compileTarget)
                            CompilerTarget.WASM -> assertIs<WasmCompileTarget>(frontend.compileTarget)
                            CompilerTarget.NATIVE -> {
                                val compileTarget = assertIs<NativeCompileTarget>(frontend.compileTarget)
                                assertEquals("linux_x64", compileTarget.platform.name)
                            }
                        }
                    }
                }
                result irMatches {
                    assertSame(element, modules.single().asK2IrElement())
                    val backend: Backend = backends.single()
                    backend.config[backendMarker] shouldBe target.name
                    assertIs<TestIrBackend>(backend)
                    assertSame(pluginContext.irBuiltIns.intType, intTypes.single().asK2IrType())
                    assertFailsWith<IllegalStateException> { IrApi.factory }
                    when (target) {
                        CompilerTarget.JVM -> assertIs<JvmCompileTarget>(backend.compileTarget)
                        CompilerTarget.JS -> assertIs<JsCompileTarget>(backend.compileTarget)
                        CompilerTarget.WASM -> assertIs<WasmCompileTarget>(backend.compileTarget)
                        CompilerTarget.NATIVE -> {
                            val compileTarget = assertIs<NativeCompileTarget>(backend.compileTarget)
                            assertEquals("linux_x64", compileTarget.platform.name)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `Multiple IR extensions are invoked in registration order`() = runCompilerTest {
        val calls = ArrayList<String>()
        val modules = ArrayList<IrModule>()
        pipeline {
            defaultPipelineSpec()
            for (name in listOf("first", "second")) {
                kcmlIrExtension(object : IrExtension {
                    override val id: String = name
                    override val dependencies: List<ExtensionDependency> = emptyList()

                    override fun process(module: IrModule, backend: IrBackend) {
                        calls += name
                        modules += module
                    }
                })
            }
        }
        compiler shouldNotReport { error() }
        result irMatches {
            calls shouldBe listOf("first", "second")
            modules.forEach { assertSame(element, it.asK2IrElement()) }
            element.files.single() matches {
                containsNoChild<IrDeclaration>()
            }
        }
    }

    @Test
    fun `An IR extension can rewrite the live compiler module`() = runCompilerTest {
        pipeline {
            defaultPipelineSpec()
            kcmlIrExtension(object : IrExtension {
                override val id: String = "rewrite"
                override val dependencies: List<ExtensionDependency> = emptyList()

                override fun process(module: IrModule, backend: IrBackend) {
                    val factory = IrApi.factory
                    factory.transformExpressions(module) { expression ->
                        if (expression is IrConstant && expression.value == 41) factory.createConstant(42) else expression
                    }
                }
            })
        }
        source("fun answer(): Int = 41")
        compiler shouldNotReport { error() }
        result irMatches {
            element.files.single() matches {
                containsChild<IrConst> { it.value == 42 }
            }
        }
    }

    @Test
    fun `Multiple FIR extensions are registered for the same session`() = runCompilerTest {
        val calls = ArrayList<Pair<String, FirFrontend>>()
        pipeline {
            defaultPipelineSpec()
            for (name in listOf("first", "second")) {
                kcmlFirExtension(object : FirExtension {
                    override val id: String = name
                    override val dependencies: List<ExtensionDependency> = emptyList()

                    override fun hasPackage(frontend: FirFrontend, packageName: String): Boolean {
                        calls += name to frontend
                        return false
                    }
                })
            }
        }
        source("package test\nclass Example")
        compiler shouldNotReport { error() }
        result firMatches {
            val adapters = element.moduleData.session.extensionService.getAllExtensions()
                .filterIsInstance<FirExtensionTestAdapter>()
            adapters.size shouldBe 2
            calls.clear()
            adapters.forEach { assertFalse(it.hasPackage(FqName("test"))) }
            calls.map { it.first }.toSet() shouldBe setOf("first", "second")
            calls.forEach { (id, frontend) ->
                assertSame(adapters.single { it.extension.id == id }.frontend, frontend)
                assertSame(element.moduleData.session, assertIs<TestFirFrontend>(frontend).session)
            }
        }
    }
}