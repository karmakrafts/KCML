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

package dev.karmakrafts.kcml.processor

import dev.karmakrafts.iridium.pipeline.CompilerPipelineBuilder
import dev.karmakrafts.iridium.pipeline.addJvmClasspathRootByType
import dev.karmakrafts.iridium.pipeline.defaultPipelineSpec
import dev.karmakrafts.iridium.runCompilerTest
import dev.karmakrafts.kcml.api.extension.Extension
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.PluginServicesInitialization
import org.jetbrains.kotlin.fir.extensions.extensionService
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrGetEnumValue
import org.jetbrains.kotlin.ir.expressions.IrReturn
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.StandardClassIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(PluginServicesInitialization::class, UnsafeDuringIrConstructionAPI::class)
class ExtensionMetadataTest {
    private companion object {
        val fixtureSource = """
            import dev.karmakrafts.kcml.api.extension.Extension
            import dev.karmakrafts.kcml.api.extension.ExtensionDependency
            import dev.karmakrafts.kcml.api.extension.ExtensionDependsOn
            import dev.karmakrafts.kcml.api.extension.ExtensionId
            import dev.karmakrafts.kcml.api.util.Order

            const val GENERATED_ID = "generated"

            @ExtensionId(GENERATED_ID)
            @ExtensionDependsOn("foundation")
            @ExtensionDependsOn("optional", order = Order.BEFORE, isRequired = false)
            class Generated : Extension

            @ExtensionId("id-only")
            class IdOnly : Extension

            @ExtensionDependsOn("foundation")
            class DependencyOnly : Extension

            @ExtensionId("ignored")
            @ExtensionDependsOn("ignored")
            class Explicit : Extension {
                override val id: String get() = "explicit"
                override val dependencies: List<ExtensionDependency> get() = emptyList()
            }

            class Unmarked : Extension
        """.trimIndent()
    }

    private fun CompilerPipelineBuilder.metadataDeclarations() {
        defaultPipelineSpec()
        config { addJvmClasspathRootByType<Extension>() }
        firExtensionRegistrar {
            object : FirExtensionRegistrar() {
                override fun ExtensionRegistrarContext.configurePlugin() {
                    +::ExtensionMetadataDeclarations
                }
            }
        }
    }

    @Test
    fun `FIR declares generated metadata only where markers require it`() = runCompilerTest {
        pipeline { metadataDeclarations() }
        source(fixtureSource)
        compiler shouldNotReport { error() }
        result firMatches {
            val extension = element.moduleData.session.extensionService.getAllExtensions()
                .filterIsInstance<ExtensionMetadataDeclarations>()
                .single()
            val metadataNames = setOf(KCMLNames.id, KCMLNames.dependencies)
            val expectedByClass = mapOf(
                "Generated" to metadataNames,
                "IdOnly" to metadataNames,
                "DependencyOnly" to setOf(KCMLNames.dependencies),
                "Explicit" to emptySet(),
                "Unmarked" to emptySet()
            )
            for ((className, expected) in expectedByClass) {
                val owner = getChild<FirRegularClass> { it.name.asString() == className }.symbol
                val context = MemberGenerationContext(owner, null)
                assertEquals(expected, extension.getCallableNamesForClass(owner, context), className)
                for (name in metadataNames) {
                    val callableId = CallableId(owner.classId, name)
                    val properties = extension.generateProperties(callableId, context)
                    if (name !in expected) {
                        assertTrue(properties.isEmpty(), "$callableId should not be generated")
                        continue
                    }
                    val property = properties.single()
                    property.callableId shouldBe callableId
                    assertSame(ExtensionMetadataKey, assertIs<FirDeclarationOrigin.Plugin>(property.origin).key)
                    val type = property.resolvedReturnType
                    if (name == KCMLNames.id) type.classId shouldBe StandardClassIds.String
                    else {
                        type.classId shouldBe StandardClassIds.List
                        assertIs<ConeKotlinType>(type.typeArguments.single()).classId shouldBe KCMLNames.dependencyType
                    }
                }
            }
        }
    }

    @Test
    fun `IR returns the marker ID and builds dependencies in annotation order`() = runCompilerTest {
        pipeline {
            metadataDeclarations()
            irExtension(ExtensionMetadataBodies())
        }
        source(fixtureSource)
        compiler shouldNotReport { error() }
        result irMatches {
            getChild<IrClass> { it.name.asString() == "Generated" } matches {
                val id = getChild<IrProperty> { it.name == KCMLNames.id }
                assertIs<IrConst>(id.generatedReturn().value).value shouldBe "generated"

                val dependencies = getChild<IrProperty> { it.name == KCMLNames.dependencies }.dependencyCalls()
                dependencies.size shouldBe 2
                val (foundation, optional) = dependencies
                assertIs<IrConst>(foundation.arguments[0]).value shouldBe "foundation"
                assertNull(foundation.arguments[1])
                assertNull(foundation.arguments[2])
                assertIs<IrConst>(optional.arguments[0]).value shouldBe "optional"
                assertIs<IrConst>(optional.arguments[1]).value shouldBe false
                assertIs<IrGetEnumValue>(optional.arguments[2]).symbol.owner.name.asString() shouldBe "BEFORE"
            }
            getChild<IrClass> { it.name.asString() == "IdOnly" } matches {
                assertTrue(getChild<IrProperty> { it.name == KCMLNames.dependencies }.dependencyCalls().isEmpty())
            }
            getChild<IrClass> { it.name.asString() == "Explicit" } matches {
                containsNoChild<IrProperty> { it.origin is IrDeclarationOrigin.GeneratedByPlugin }
                val getter = assertNotNull(getChild<IrProperty> { it.name == KCMLNames.id }.getter)
                val returned = assertIs<IrReturn>(assertIs<IrBlockBody>(getter.body).statements.single())
                assertIs<IrConst>(returned.value).value shouldBe "explicit"
            }
        }
    }
}

internal fun IrProperty.generatedReturn(): IrReturn {
    assertSame(ExtensionMetadataKey, assertIs<IrDeclarationOrigin.GeneratedByPlugin>(origin).pluginKey)
    val getter = assertNotNull(getter)
    val returned = assertIs<IrReturn>(assertIs<IrBlockBody>(getter.body).statements.single())
    assertSame(getter.symbol, returned.returnTargetSymbol)
    return returned
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
internal fun IrProperty.dependencyCalls(): List<IrCall> {
    val list = assertIs<IrCall>(generatedReturn().value)
    assertEquals(getter?.returnType, list.type)
    assertEquals(KCMLNames.listOf.asSingleFqName(), list.symbol.owner.kotlinFqName)
    return assertIs<IrVararg>(list.arguments.single()).elements.map {
        assertIs<IrCall>(it).also { call ->
            assertEquals(KCMLNames.dependencyFactory.asSingleFqName(), call.symbol.owner.kotlinFqName)
        }
    }
}
