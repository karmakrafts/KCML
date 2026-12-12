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
import dev.karmakrafts.kcml.api.extension.ExtensionDependency
import dev.karmakrafts.kcml.api.extension.FirExtension
import dev.karmakrafts.kcml.api.fir.FirApi
import dev.karmakrafts.kcml.api.fir.FirCallableId
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.FirClassKind
import dev.karmakrafts.kcml.api.fir.FirMemberGenerationContext
import dev.karmakrafts.kcml.api.fir.FirNestedClassGenerationContext
import dev.karmakrafts.kcml.api.fir.element.FirFunction
import dev.karmakrafts.kcml.api.fir.symbol.FirClassLikeSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirFunctionSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirConstructorSymbol as KcmlFirConstructorSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirPropertySymbol as KcmlFirPropertySymbol
import dev.karmakrafts.kcml.api.frontend.FirFrontend
import dev.karmakrafts.kcml.fir.k2.asKcmlFirCallableId
import dev.karmakrafts.kcml.fir.k2.asKcmlFirClassId
import dev.karmakrafts.kcml.fir.k2.asKcmlFirMemberGenerationContext
import dev.karmakrafts.kcml.fir.k2.asKcmlFirNestedClassGenerationContext
import dev.karmakrafts.kcml.fir.k2.symbol.asKcmlFirSymbol
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirConstructor
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
class FirExtensionTestAdapterTest {
    private class AdapterContext(
        val session: FirSession,
        val config: CompilerConfiguration,
        val owner: FirRegularClassSymbol,
        val constructorSymbol: FirConstructorSymbol,
        val functionSymbol: FirNamedFunctionSymbol,
        val propertySymbol: FirPropertySymbol,
        val nestedSymbol: FirRegularClassSymbol
    ) {
        val classId = owner.classId
        val name = Name.identifier("generated")
        val callableId = CallableId(classId, name)
        val memberContext = MemberGenerationContext(owner, null)
        val nestedContext = NestedClassGenerationContext(owner, null)

        fun adapt(extension: FirExtension) = FirExtensionTestAdapter(session, CompilerTarget.JVM, config, extension)
    }

    private fun testAdapter(block: AdapterContext.() -> Unit) = runCompilerTest {
        lateinit var config: CompilerConfiguration
        pipeline {
            defaultPipelineSpec()
            config { config = this }
        }
        source(
            """
            package test
            class Example {
                val generated: Int = 42
                fun generated(): Int = generated
                class Nested
            }
            """.trimIndent()
        )
        compiler shouldNotReport { error() }
        result firMatches {
            val session = element.moduleData.session
            getChild<FirRegularClass> { it.symbol.classId == ClassId.topLevel(FqName("test.Example")) } matches {
                AdapterContext(
                    session,
                    config,
                    element.symbol,
                    getChild<FirConstructor> { it.symbol.callableId.classId == element.symbol.classId }.symbol,
                    getChild<FirNamedFunction> { it.name.asString() == "generated" }.symbol,
                    getChild<FirProperty> { it.name.asString() == "generated" }.symbol,
                    getChild<FirRegularClass> { it.name.asString() == "Nested" }.symbol
                ).block()
            }
        }
    }

    private fun assertArguments(actual: List<Any?>, vararg expected: Any?) {
        assertEquals(expected.size, actual.size)
        assertSame(expected.first(), actual.first())
        assertEquals(expected.drop(1), actual.drop(1))
    }

    @Test
    fun `Constructor queries preserve frontend context and result`() = testAdapter {
        val result = listOf(constructorSymbol.asKcmlFirSymbol())
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateConstructors(
                frontend: FirFrontend, context: FirMemberGenerationContext
            ): List<KcmlFirConstructorSymbol> {
                calls += listOf(frontend, context)
                return result
            }
        }
        val adapter = adapt(extension)
        assertSame(extension, adapter.extension)
        assertSame(constructorSymbol, adapter.generateConstructors(memberContext).single())
        assertArguments(calls.single(), adapter.frontend, memberContext.asKcmlFirMemberGenerationContext())
    }

    @Test
    fun `Function queries preserve both member and top level contexts`() = testAdapter {
        val result = listOf(functionSymbol.asKcmlFirSymbol())
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateFunctions(
                frontend: FirFrontend, callableId: FirCallableId, context: FirMemberGenerationContext?
            ): List<FirFunctionSymbol> {
                calls += listOf(frontend, callableId, context)
                return result
            }
        }
        val adapter = adapt(extension)
        for (context in listOf(memberContext, null)) {
            assertSame(functionSymbol, adapter.generateFunctions(callableId, context).single())
            assertArguments(
                calls.last(), adapter.frontend, callableId.asKcmlFirCallableId(), context?.asKcmlFirMemberGenerationContext()
            )
        }
        assertEquals(2, calls.size)
    }

    @Test
    fun `Property queries preserve both member and top level contexts`() = testAdapter {
        val result = listOf(propertySymbol.asKcmlFirSymbol())
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateProperties(
                frontend: FirFrontend, callableId: FirCallableId, context: FirMemberGenerationContext?
            ): List<KcmlFirPropertySymbol> {
                calls += listOf(frontend, callableId, context)
                return result
            }
        }
        val adapter = adapt(extension)
        for (context in listOf(memberContext, null)) {
            assertSame(propertySymbol, adapter.generateProperties(callableId, context).single())
            assertArguments(
                calls.last(), adapter.frontend, callableId.asKcmlFirCallableId(), context?.asKcmlFirMemberGenerationContext()
            )
        }
        assertEquals(2, calls.size)
    }

    @Test
    fun `Nested class queries preserve all arguments and nullable results`() = testAdapter {
        val symbol = nestedSymbol
        var result: FirClassLikeSymbol? = symbol.asKcmlFirSymbol()
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateNestedClassLikeDeclaration(
                frontend: FirFrontend, owner: FirClassSymbol, name: String, context: FirNestedClassGenerationContext
            ): FirClassLikeSymbol? {
                calls += listOf(frontend, owner, name, context)
                return result
            }
        }
        val adapter = adapt(extension)
        assertSame(symbol, adapter.generateNestedClassLikeDeclaration(owner, name, nestedContext))
        assertArguments(
            calls.single(), adapter.frontend, owner.asKcmlFirSymbol(), name.asString(),
            nestedContext.asKcmlFirNestedClassGenerationContext()
        )
        result = null
        assertNull(adapter.generateNestedClassLikeDeclaration(owner, name, nestedContext))
        assertEquals(2, calls.size)
    }

    @Test
    fun `Top level class queries preserve the class id and nullable results`() = testAdapter {
        var result: FirClassLikeSymbol? = owner.asKcmlFirSymbol()
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateTopLevelClassLikeDeclaration(
                frontend: FirFrontend, classId: FirClassId
            ): FirClassLikeSymbol? {
                calls += listOf(frontend, classId)
                return result
            }
        }
        val adapter = adapt(extension)
        assertSame(owner, adapter.generateTopLevelClassLikeDeclaration(classId))
        assertArguments(calls.single(), adapter.frontend, classId.asKcmlFirClassId())
        result = null
        assertNull(adapter.generateTopLevelClassLikeDeclaration(classId))
        assertEquals(2, calls.size)
    }

    @Test
    fun `Class name queries preserve the owner context and returned sets`() = testAdapter {
        val callableNames = setOf(name.asString(), FirCallableId.CONSTRUCTOR_NAME)
        val classifierNames = setOf("Nested")
        val callableCalls = ArrayList<List<Any?>>()
        val classifierCalls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun getCallableNamesForClass(
                frontend: FirFrontend, classSymbol: FirClassSymbol, context: FirMemberGenerationContext
            ): Set<String> {
                callableCalls += listOf(frontend, classSymbol, context)
                return callableNames
            }

            override fun getNestedClassifiersNames(
                frontend: FirFrontend, classSymbol: FirClassSymbol, context: FirNestedClassGenerationContext
            ): Set<String> {
                classifierCalls += listOf(frontend, classSymbol, context)
                return classifierNames
            }
        }
        val adapter = adapt(extension)
        assertEquals(setOf(name, Name.special("<init>")), adapter.getCallableNamesForClass(owner, memberContext))
        assertArguments(
            callableCalls.single(), adapter.frontend, owner.asKcmlFirSymbol(), memberContext.asKcmlFirMemberGenerationContext()
        )
        assertEquals(setOf(Name.identifier("Nested")), adapter.getNestedClassifiersNames(owner, nestedContext))
        assertArguments(
            classifierCalls.single(), adapter.frontend, owner.asKcmlFirSymbol(), nestedContext.asKcmlFirNestedClassGenerationContext()
        )
    }

    @Test
    fun `Top level identifier queries forward the frontend and returned sets`() = testAdapter {
        val callableIds = setOf(callableId.asKcmlFirCallableId())
        val classIds = setOf(classId.asKcmlFirClassId())
        val callableCalls = ArrayList<List<Any?>>()
        val classCalls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun getTopLevelCallableIds(frontend: FirFrontend): Set<FirCallableId> {
                callableCalls += listOf(frontend)
                return callableIds
            }

            override fun getTopLevelClassIds(frontend: FirFrontend): Set<FirClassId> {
                classCalls += listOf(frontend)
                return classIds
            }
        }
        val adapter = adapt(extension)
        assertEquals(setOf(callableId), adapter.getTopLevelCallableIds())
        assertArguments(callableCalls.single(), adapter.frontend)
        assertEquals(setOf(classId), adapter.getTopLevelClassIds())
        assertArguments(classCalls.single(), adapter.frontend)
    }

    @Test
    fun `Package queries forward the package and both boolean results`() = testAdapter {
        val expectedPackage = FqName("test.generated")
        val calls = ArrayList<List<Any?>>()
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun hasPackage(frontend: FirFrontend, packageName: String): Boolean {
                calls += listOf(frontend, packageName)
                return packageName == "test.generated"
            }
        }
        val adapter = adapt(extension)
        assertTrue(adapter.hasPackage(expectedPackage))
        assertArguments(calls.single(), adapter.frontend, "test.generated")
        assertFalse(adapter.hasPackage(FqName.ROOT))
        assertArguments(calls.last(), adapter.frontend, "")
        assertEquals(2, calls.size)
    }

    @Test
    fun `Default extensions contribute no declarations names or packages`() = testAdapter {
        val extension = object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()
        }
        val adapter = adapt(extension)
        assertTrue(adapter.generateConstructors(memberContext).isEmpty())
        for (context in listOf(memberContext, null)) {
            assertTrue(adapter.generateFunctions(callableId, context).isEmpty())
            assertTrue(adapter.generateProperties(callableId, context).isEmpty())
        }
        assertNull(adapter.generateNestedClassLikeDeclaration(owner, name, nestedContext))
        assertNull(adapter.generateTopLevelClassLikeDeclaration(classId))
        assertTrue(adapter.getCallableNamesForClass(owner, memberContext).isEmpty())
        assertTrue(adapter.getNestedClassifiersNames(owner, nestedContext).isEmpty())
        assertTrue(adapter.getTopLevelCallableIds().isEmpty())
        assertTrue(adapter.getTopLevelClassIds().isEmpty())
        assertFalse(adapter.hasPackage(FqName.ROOT))
    }

    @Test
    fun `Foreign symbols are rejected`() = testAdapter {
        val result = object : FirFunctionSymbol {
            override val owner: FirFunction? = null
        }
        val adapter = adapt(object : FirExtension {
            override val id: String = "test"
            override val dependencies: List<ExtensionDependency> = emptyList()

            override fun generateFunctions(
                frontend: FirFrontend, callableId: FirCallableId, context: FirMemberGenerationContext?
            ): List<FirFunctionSymbol> = listOf(result)
        })
        assertFailsWith<IllegalArgumentException> { adapter.generateFunctions(callableId, memberContext) }
    }

    @Test
    fun `Source can implement a classifier generated with the scoped FIR factory`() = runCompilerTest {
        val generated = FirClassId("test.generated", "Generated")
        pipeline {
            defaultPipelineSpec()
            kcmlFirExtension(object : FirExtension {
                override val id: String = "test"
                override val dependencies: List<ExtensionDependency> = emptyList()

                override fun hasPackage(frontend: FirFrontend, packageName: String): Boolean = packageName == generated.packageName

                override fun getTopLevelClassIds(frontend: FirFrontend): Set<FirClassId> = setOf(generated)

                override fun generateTopLevelClassLikeDeclaration(frontend: FirFrontend, classId: FirClassId): FirClassLikeSymbol? {
                    if (classId != generated) return null
                    return FirApi.factory.createTopLevelClass(
                        classId.packageName, classId.relativeClassName, FirClassKind.INTERFACE
                    ).symbol
                }
            })
        }
        source("class Implementation : test.generated.Generated")
        compiler shouldNotReport { error() }
    }
}