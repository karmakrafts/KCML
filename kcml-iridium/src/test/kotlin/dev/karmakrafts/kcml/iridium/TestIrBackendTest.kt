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
import dev.karmakrafts.kcml.api.config.CompilerConfigKey
import dev.karmakrafts.kcml.api.ir.IrApi
import dev.karmakrafts.kcml.ir.k2.asKcmlIrModule
import dev.karmakrafts.kcml.ir.k2.element.asK2IrType
import dev.karmakrafts.kcml.ir.k2.symbol.asK2IrSymbol
import dev.karmakrafts.kcml.ir.k2.withKcmlIrApi
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class TestIrBackendTest {
    @Test
    fun `Backend exposes compiler services and caches its own services`() = runCompilerTest {
        lateinit var config: CompilerConfiguration
        val marker = CompilerConfigKey<String>("test marker")
        pipeline {
            defaultPipelineSpec()
            config {
                config = this
                TestCompilerConfig(this, CompilerTarget.JVM).put(marker, "example")
            }
        }
        source("package test\nclass Example")
        compiler shouldNotReport { error() }
        result irMatches {
            val backend = TestIrBackend(CompilerTarget.JVM, config)
            assertSame(TestIrBackend.Type, backend.type)
            backend.config[marker] shouldBe "example"
            backend.pluginId shouldBe "iridium"
            assertIrServices(pluginContext, element)
            assertSame(backend.compileTarget, backend.compileTarget)
            assertIs<TestLoggerFactory>(backend.loggerFactory)
            assertSame(backend.loggerFactory, backend.loggerFactory)
            assertIs<TestLogger>(backend.logger)
            assertSame(backend.loggerFactory("Iridium"), backend.logger)
            assertSame(backend.logger, backend.logger)
            backend.logger.name shouldBe "Iridium"
            assertIs<TestPluginLoader>(backend.loader)
            assertSame(backend.loader, backend.loader)
            assertSame(backend.logger, backend.loader.logger)

            val other = TestIrBackend(CompilerTarget.JVM, config)
            assertNotSame(backend.compileTarget, other.compileTarget)
            assertNotSame(backend.loggerFactory, other.loggerFactory)
            assertNotSame(backend.logger, other.logger)
            assertNotSame(backend.loader, other.loader)
        }
    }

    internal fun assertIrServices(context: IrPluginContext, module: IrModuleFragment) {
        context.withKcmlIrApi {
            val factory = IrApi.factory
            val builtinTypes = IrApi.builtinTypes
            assertSame(factory, IrApi.factory)
            assertSame(context.irBuiltIns.stringType, builtinTypes.stringType.asK2IrType())
            val source = module.asKcmlIrModule(context.irBuiltIns).files.single()
            val exampleId = ClassId.topLevel(FqName("test.Example"))
            assertSame(
                assertNotNull(context.finderForSource(module.files.single()).findClass(exampleId)),
                assertNotNull(factory.findClass(source, "test", "Example")).asK2IrSymbol()
            )
            assertNull(factory.findClass(source, "test", "Missing"))
            assertFailsWith<IllegalStateException> {
                context.irBuiltIns.withKcmlIrApi {
                    assertNotSame(factory, IrApi.factory)
                    assertNotSame(builtinTypes, IrApi.builtinTypes)
                    assertSame(context.irBuiltIns.unitType, IrApi.builtinTypes.unitType.asK2IrType())
                    IrApi.factory.getFinderForSource(source)
                }
            }
            assertSame(factory, IrApi.factory)
            assertSame(builtinTypes, IrApi.builtinTypes)
        }
        assertFailsWith<IllegalStateException> { IrApi.factory }
        assertFailsWith<IllegalStateException> { IrApi.builtinTypes }
    }
}