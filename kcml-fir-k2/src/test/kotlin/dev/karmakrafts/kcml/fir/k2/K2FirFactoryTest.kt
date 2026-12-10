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

package dev.karmakrafts.kcml.fir.k2

import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.FirClassKind
import dev.karmakrafts.kcml.api.fir.FirDeclarationStatus
import dev.karmakrafts.kcml.api.fir.FirModality
import dev.karmakrafts.kcml.api.fir.FirParameter
import dev.karmakrafts.kcml.api.fir.FirSymbol
import dev.karmakrafts.kcml.api.fir.FirVisibility
import dev.karmakrafts.kcml.api.fir.element.FirClassLikeType
import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeParameterType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import dev.karmakrafts.kcml.api.fir.element.FirTypeRef
import dev.karmakrafts.kcml.fir.k2.element.asK2FirElement
import dev.karmakrafts.kcml.fir.k2.element.asK2FirSymbol
import dev.karmakrafts.kcml.fir.k2.element.asK2FirType
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirSymbol
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.declarations.origin
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import java.lang.reflect.InvocationTargetException
import java.net.URLClassLoader
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.jetbrains.kotlin.fir.declarations.FirConstructor as KotlinFirConstructor
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction as KotlinFirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty as KotlinFirProperty
import org.jetbrains.kotlin.fir.declarations.FirRegularClass as KotlinFirRegularClass
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol as KotlinFirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol as KotlinFirPropertySymbol

class K2FirFactoryTest {
    private object TestKey : GeneratedDeclarationKey()

    private val session = createTestFirSession()
    private val factory = K2FirFactory(object : FirDeclarationGenerationExtension(session) {}, TestKey)

    @Test
    fun buildsTopLevelDeclarationsWithPluginOrigin() {
        val text = factory.createClassType("kotlin", "String", nullable = true)
        val function = factory.createTopLevelFunction("sample", "greet", text, listOf(FirParameter("who", text)))
        val nativeFunction = assertIs<KotlinFirNamedFunction>(function.asK2FirElement())
        val functionSymbol = assertIs<KotlinFirNamedFunctionSymbol>(function.symbol.asK2FirSymbol())
        assertEquals("sample.greet", functionSymbol.callableId.asSingleFqName().asString())
        assertSame(nativeFunction.symbol, functionSymbol)
        assertSame(session, nativeFunction.moduleData.session)
        assertEquals(TestKey.origin, nativeFunction.origin)
        assertEquals("greet", function.name)
        assertEquals("who", nativeFunction.valueParameters.single().name.asString())
        assertEquals(text, function.returnTypeRef.resolvedType)
        assertNull(nativeFunction.body)

        val property = factory.createTopLevelProperty("", "message", text, isVal = false, hasBackingField = false)
        val nativeProperty = assertIs<KotlinFirProperty>(property.asK2FirElement())
        val propertySymbol = assertIs<KotlinFirPropertySymbol>(property.symbol.asK2FirSymbol())
        assertTrue(assertNotNull(propertySymbol.callableId).packageName.isRoot)
        assertFalse(property.isVal)
        assertNull(nativeProperty.backingField)
        assertEquals(text, property.returnTypeRef.resolvedType)
    }

    @Test
    fun keepsGeneratedMembersSeparateFromClassTree() {
        val parent = factory.createTopLevelClass("sample", "Parent")
        val parentType = factory.createClassType("sample", "Parent")
        val nested = factory.createNestedClass(parent.symbol, "Nested", FirClassKind.INTERFACE, listOf(parentType))
        val nativeNested = assertIs<KotlinFirRegularClass>(nested.asK2FirElement())
        assertEquals(ClassKind.INTERFACE, nativeNested.classKind)
        assertEquals(ClassId(FqName("sample"), FqName("Parent.Nested"), false), nativeNested.symbol.classId)
        assertEquals(parentType, nested.children.filterIsInstance<FirTypeRef>().single().resolvedType)

        val member = factory.createMemberFunction(parent.symbol, "make", parentType)
        val memberSymbol = assertIs<KotlinFirNamedFunctionSymbol>(member.symbol.asK2FirSymbol())
        assertEquals("sample.Parent.make", memberSymbol.callableId.asSingleFqName().asString())
        val property = factory.createMemberProperty(parent.symbol, "value", parentType)
        val propertySymbol = assertIs<KotlinFirPropertySymbol>(property.symbol.asK2FirSymbol())
        assertEquals(memberSymbol.callableId.classId, assertNotNull(propertySymbol.callableId).classId)
        assertTrue(property.isVal)
        val constructor =
            factory.createConstructor(parent.symbol, listOf(FirParameter("value", parentType)), isPrimary = true)
        assertTrue(constructor.isPrimary)
        assertEquals(1, constructor.valueParameters.size)
        assertTrue(parent.declarations.isEmpty())
    }

    @Test
    fun preservesNestedTypeIdsAndArguments() {
        val text = factory.createClassType("kotlin", "String")
        val entry = factory.createClassType("kotlin.collections", "Map.Entry", true, listOf(text, null))
        val nativeType = assertIs<ConeClassLikeType>(entry.asK2FirType())
        assertTrue(entry.isMarkedNullable)
        assertEquals(ClassId(FqName("kotlin.collections"), FqName("Map.Entry"), false), nativeType.lookupTag.classId)
        assertEquals(listOf(text.asK2FirType(), ConeStarProjection), nativeType.typeArguments.toList())
        val classLike = assertIs<FirClassLikeType>(entry)
        assertEquals(FirClassId("kotlin.collections", "Map.Entry"), classLike.classId)
        assertEquals(listOf(text, FirTypeProjection.Star), entry.typeArguments)
    }

    @Test
    fun createsTypeParameterTypesWithTheRequestedIdentityAndNullability() {
        val symbol = FirTypeParameterSymbol().asKcmlFirSymbol()
        val parameter = factory.createTypeParameterType(symbol, nullable = true)
        assertTrue(parameter.isMarkedNullable)
        assertEquals(symbol, assertIs<FirTypeParameterType>(parameter).symbol)
        assertIs<ConeTypeParameterType>(parameter.asK2FirType())
        assertFalse(factory.createTypeParameterType(symbol).isMarkedNullable)
        assertFailsWith<IllegalArgumentException> {
            factory.createTypeParameterType(factory.createTopLevelClass("sample", "NotATypeParameter").symbol)
        }
    }

    @Test
    fun buildsNestedVariantTypeArguments() {
        val text = factory.createClassType("kotlin", "String")
        val inner = factory.createClassType("kotlin", "Array", typeArguments = listOf(FirTypeProjection.In(text)))
        val arguments = listOf(FirTypeProjection.Out(inner), FirTypeProjection.Star)
        val outer = factory.createClassType("kotlin.collections", "Map", typeArguments = arguments)
        assertEquals(arguments, outer.typeArguments)
        assertEquals(
            listOf(ConeKotlinTypeProjectionOut(inner.asK2FirType()), ConeStarProjection),
            outer.asK2FirType().typeArguments.toList()
        )
        assertEquals(ConeKotlinTypeProjectionIn(text.asK2FirType()), inner.asK2FirType().typeArguments.single())
    }

    @Test
    fun configuresGeneratedMemberSignatures() {
        val text = factory.createClassType("kotlin", "String")
        val array = factory.createClassType("kotlin", "Array", typeArguments = listOf(text))
        val owner =
            factory.createTopLevelClass("sample", "Owner", status = FirDeclarationStatus(modality = FirModality.OPEN))
        assertEquals(Modality.OPEN, assertIs<KotlinFirRegularClass>(owner.asK2FirElement()).status.modality)

        val function = factory.createMemberFunction(
            owner.symbol,
            "append",
            text,
            listOf(FirParameter("parts", array, isVararg = true)),
            status = FirDeclarationStatus(FirVisibility.PROTECTED, FirModality.OPEN, isOverride = true),
            extensionReceiverType = text
        )
        val nativeFunction = assertIs<KotlinFirNamedFunction>(function.asK2FirElement())
        assertEquals(Visibilities.Protected, nativeFunction.status.visibility)
        assertEquals(Modality.OPEN, nativeFunction.status.modality)
        assertTrue(nativeFunction.status.isOverride)
        assertEquals(text.asK2FirType(), assertNotNull(nativeFunction.receiverParameter).typeRef.coneType)
        val parameter = nativeFunction.valueParameters.single()
        assertTrue(parameter.isVararg)
        assertEquals(array.asK2FirType(), parameter.returnTypeRef.coneType)

        val property = factory.createMemberProperty(
            owner.symbol, "description", text, hasBackingField = false, extensionReceiverType = text
        )
        val nativeProperty = assertIs<KotlinFirProperty>(property.asK2FirElement())
        assertNull(nativeProperty.backingField)
        assertEquals(text.asK2FirType(), assertNotNull(nativeProperty.receiverParameter).typeRef.coneType)
    }

    @Test
    fun generatesCompanionWithPrivateConstructor() {
        val owner = factory.createTopLevelClass("sample", "Owner")
        val companion = factory.createCompanionObject(owner.symbol)
        val nativeCompanion = assertIs<KotlinFirRegularClass>(companion.asK2FirElement())
        assertEquals(ClassKind.OBJECT, nativeCompanion.classKind)
        assertTrue(nativeCompanion.status.isCompanion)
        assertEquals("sample.Owner.Companion", nativeCompanion.symbol.classId.asSingleFqName().asString())
        val constructor =
            factory.createConstructor(companion.symbol, isPrimary = true, visibility = FirVisibility.PRIVATE)
        assertEquals(
            Visibilities.Private, assertIs<KotlinFirConstructor>(constructor.asK2FirElement()).status.visibility
        )
        assertTrue(owner.declarations.isEmpty())
    }

    @Test
    fun rejectsIncompatibleGenerationOptions() {
        val text = factory.createClassType("kotlin", "String")
        val owner = factory.createTopLevelClass("sample", "Owner", FirClassKind.INTERFACE)
        assertFailsWith<IllegalArgumentException> {
            factory.createMemberFunction(
                owner.symbol,
                "value",
                text,
                status = FirDeclarationStatus(modality = FirModality.ABSTRACT),
                generateBodyStub = true
            )
        }
        assertFailsWith<IllegalArgumentException> {
            factory.createTopLevelProperty("sample", "value", text, extensionReceiverType = text)
        }
        assertFailsWith<IllegalArgumentException> {
            factory.createTopLevelProperty(
                "sample", "value", text, hasBackingField = false, generateInitializerStub = true
            )
        }
        assertFailsWith<IllegalArgumentException> {
            factory.createMemberProperty(
                owner.symbol, "value", text, status = FirDeclarationStatus(modality = FirModality.ABSTRACT)
            )
        }
    }

    @Test
    fun rejectsOverrideStatusOutsideMemberCallables() {
        val status = FirDeclarationStatus(isOverride = true)
        val text = factory.createClassType("kotlin", "String")
        assertFailsWith<IllegalArgumentException> { factory.createTopLevelClass("sample", "Owner", status = status) }
        assertFailsWith<IllegalArgumentException> {
            factory.createTopLevelFunction("sample", "read", text, status = status)
        }
        assertFailsWith<IllegalArgumentException> {
            factory.createTopLevelProperty("sample", "value", text, status = status)
        }
    }

    @Test
    fun rejectsInvalidNamesAndUnsupportedInputs() {
        assertFailsWith<IllegalArgumentException> { factory.createTopLevelClass("invalid..package", "Type") }
        assertFailsWith<IllegalArgumentException> { factory.createTopLevelClass("sample", "Outer.Inner") }
        assertFailsWith<IllegalArgumentException> { factory.createConstructor(object : FirSymbol {}) }
        val foreignType = object : FirType {
            override val isMarkedNullable: Boolean = false
            override val isArray: Boolean = false
            override fun nullable(): FirType = error("Not supported")
            override fun nonnull(): FirType = this
            override fun array(): FirType = error("Not supported")
            override fun elementType(): FirType? = null
            override fun withTypeArguments(arguments: List<FirTypeProjection>): FirType = error("Not supported")
        }
        assertFailsWith<IllegalArgumentException> { factory.createTopLevelFunction("sample", "test", foreignType) }
        assertFailsWith<IllegalArgumentException> {
            factory.createClassType("kotlin", "Array", typeArguments = listOf(FirTypeProjection.Out(foreignType)))
        }
        val validType = factory.createClassType("kotlin", "String")
        val notAClass = factory.createTopLevelFunction("sample", "test", validType).symbol
        assertFailsWith<IllegalArgumentException> { factory.createConstructor(notAClass) }
    }

    @Test
    fun kotlinConsumerDiscoversAndLinksGeneratedDeclarations() {
        val directory = Files.createTempDirectory("kcml-fir-compiler-")
        try {
            val source = Files.writeString(
                directory.resolve("Consumer.kt"), """
                    package fixture.consumer

                    import fixture.generated.generatedExtension

                    class Host<T>

                    fun callExtension(): Int = "receiver".generatedExtension()
                    fun readProperty(): Map<*, List<String?>> = Host<String>().generatedValue
                    fun constructNested(): Host.Nested = Host.Nested(seed = 42)
                """.trimIndent()
            )
            val [controlExit, controlOutput] = compileFirConsumer(source, directory.resolve("control"))
            assertEquals(ExitCode.COMPILATION_ERROR, controlExit, controlOutput)
            for (name in listOf("generatedExtension", "generatedValue", "Nested")) {
                assertTrue(
                    controlOutput.lineSequence().any { "[UNRESOLVED_REFERENCE]" in it && "'$name'" in it },
                    controlOutput
                )
            }

            val classes = directory.resolve("classes")
            val plugin = createFirTestPluginJar(directory.resolve("plugin.jar"))
            val [exit, output] = compileFirConsumer(source, classes, "-Xplugin=$plugin")
            assertEquals(ExitCode.OK, exit, output)

            URLClassLoader(arrayOf(classes.toUri().toURL()), javaClass.classLoader).use { loader ->
                val consumer = loader.loadClass("fixture.consumer.ConsumerKt")
                val nested = consumer.getMethod("constructNested").invoke(null)
                assertEquals("fixture.consumer.Host\$Nested", nested.javaClass.name)
                for (method in listOf("callExtension", "readProperty")) {
                    val failure = assertFailsWith<InvocationTargetException> { consumer.getMethod(method).invoke(null) }
                    assertTrue(
                        failure.targetException.message.orEmpty().startsWith("Stub for declaration generated by "),
                        failure.targetException.stackTraceToString()
                    )
                }
            }
        }
        finally {
            directory.toFile().deleteRecursively()
        }
    }
}