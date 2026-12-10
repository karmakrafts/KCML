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
import dev.karmakrafts.kcml.api.fir.element.FirDefinitelyNotNullType
import dev.karmakrafts.kcml.api.fir.element.FirFlexibleType
import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeParameterType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import dev.karmakrafts.kcml.api.fir.element.FirTypeRef
import dev.karmakrafts.kcml.fir.k2.element.asK2FirElement
import dev.karmakrafts.kcml.fir.k2.element.asK2FirSymbol
import dev.karmakrafts.kcml.fir.k2.element.asK2FirType
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirSymbol
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirType
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirModuleData
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.FirSourceModuleData
import org.jetbrains.kotlin.fir.PrivateSessionConstructor
import org.jetbrains.kotlin.fir.SessionConfiguration
import org.jetbrains.kotlin.fir.caches.FirCachesFactory
import org.jetbrains.kotlin.fir.caches.FirThreadUnsafeCachesFactory
import org.jetbrains.kotlin.fir.declarations.origin
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.resolve.providers.FirSymbolProvider
import org.jetbrains.kotlin.fir.resolve.providers.impl.FirEmptySymbolProvider
import org.jetbrains.kotlin.fir.scopes.FirKotlinScopeProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeDefinitelyNotNullType
import org.jetbrains.kotlin.fir.types.ConeFlexibleType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.platform.jvm.JvmPlatforms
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

    private val session = createSession()
    private val api = K2FirApi(object : FirDeclarationGenerationExtension(session) {}, TestKey)
    private val factory = api.factory

    @Test
    fun exposesAllPrimitiveTypesAndSpecializedArrays() {
        val types = api.builtinTypes
        val primitives = mapOf(
            "Boolean" to (types.booleanType to types.booleanArrayType),
            "Char" to (types.charType to types.charArrayType),
            "Byte" to (types.byteType to types.byteArrayType),
            "Short" to (types.shortType to types.shortArrayType),
            "Int" to (types.intType to types.intArrayType),
            "Long" to (types.longType to types.longArrayType),
            "Float" to (types.floatType to types.floatArrayType),
            "Double" to (types.doubleType to types.doubleArrayType),
            "UByte" to (types.uByteType to types.uByteArrayType),
            "UShort" to (types.uShortType to types.uShortArrayType),
            "UInt" to (types.uIntType to types.uIntArrayType),
            "ULong" to (types.uLongType to types.uLongArrayType)
        )
        for ((name, pair) in primitives) {
            val (type, array) = pair
            assertEquals(factory.createClassType("kotlin", name), type)
            assertEquals(factory.createClassType("kotlin", "${name}Array"), array)
            assertEquals(type, array.elementType())
        }
    }

    @Test
    fun exposesNullableAndStarProjectedBuiltinTypes() {
        val types = api.builtinTypes
        val star = FirTypeProjection.Star
        assertEquals(types.anyType.nullable(), types.nullableAnyType)
        assertEquals(types.nothingType.nullable(), types.nullableNothingType)
        assertEquals(listOf(star), types.arrayType.typeArguments)
        assertEquals(types.nullableAnyType, types.arrayType.elementType())
        assertEquals(types.stringType.array(), types.arrayType.withTypeArguments(listOf(types.stringType)))
        assertEquals(
            factory.createClassType("kotlin.collections", "Map.Entry", typeArguments = listOf(star, star)),
            types.mapEntryType
        )
    }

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
    fun roundTripsNestedProjectionsAndTypeParameterIdentity() {
        val symbol = FirTypeParameterSymbol().asKcmlFirSymbol()
        val parameter = factory.createTypeParameterType(symbol, nullable = true)
        assertTrue(parameter.isMarkedNullable)
        assertEquals(symbol, assertIs<FirTypeParameterType>(parameter).symbol)
        assertIs<ConeTypeParameterType>(parameter.asK2FirType())

        val inner = factory.createClassType("kotlin", "Array", typeArguments = listOf(FirTypeProjection.In(parameter)))
        val arguments = listOf(FirTypeProjection.Out(inner), FirTypeProjection.Star)
        val outer = factory.createClassType("kotlin.collections", "Map", typeArguments = arguments)
        assertEquals(arguments, outer.typeArguments)
        assertEquals(
            listOf(ConeKotlinTypeProjectionOut(inner.asK2FirType()), ConeStarProjection),
            outer.asK2FirType().typeArguments.toList()
        )
        assertEquals(ConeKotlinTypeProjectionIn(parameter.asK2FirType()), inner.asK2FirType().typeArguments.single())
        assertFailsWith<IllegalArgumentException> {
            factory.createTypeParameterType(factory.createTopLevelClass("sample", "NotATypeParameter").symbol)
        }
    }

    @Test
    fun changesOuterNullabilityWithoutChangingTypeArguments() {
        val parameter = factory.createTypeParameterType(FirTypeParameterSymbol().asKcmlFirSymbol(), nullable = true)
        val arguments = listOf(FirTypeProjection.Star, FirTypeProjection.Out(parameter))
        val map = factory.createClassType("kotlin.collections", "Map", typeArguments = arguments)
        val nullableMap = map.nullable()
        assertTrue(nullableMap.isMarkedNullable)
        assertEquals(arguments, nullableMap.typeArguments)
        assertEquals(nullableMap, nullableMap.nullable())
        assertEquals(map, nullableMap.nonnull())
        val nonnullParameter = assertIs<FirTypeParameterType>(parameter.nonnull())
        assertFalse(nonnullParameter.isMarkedNullable)
        assertEquals(parameter.symbol, nonnullParameter.symbol)
        assertEquals(parameter, nonnullParameter.nullable())
    }

    @Test
    fun createsAndInspectsGenericAndSpecializedArrays() {
        val nullableInt = factory.createClassType("kotlin", "Int", nullable = true)
        val array = nullableInt.arrayType()
        assertTrue(array.isArray)
        assertEquals(FirClassId("kotlin", "Array"), assertIs<FirClassLikeType>(array).classId)
        assertFalse(array.isMarkedNullable)
        assertEquals(nullableInt, array.elementType())
        val nullableArray = array.nullable()
        assertSame(nullableArray, nullableArray.arrayType())
        assertEquals(nullableArray, nullableArray.array().elementType())

        val starred = array.starProjected()
        assertTrue(starred.isStarProjected)
        assertSame(starred, starred.starProjected())
        assertEquals(factory.createClassType("kotlin", "Any", nullable = true), starred.elementType())
        val projected = starred.withTypeArguments(listOf(FirTypeProjection.Out(nullableInt)))
        assertEquals(nullableInt, projected.elementType())
        assertEquals(listOf(FirTypeProjection.Out(nullableInt)), projected.typeArguments)
        assertFailsWith<IllegalArgumentException> { array.withTypeArguments(emptyList()) }

        for ((arrayName, elementName) in listOf("IntArray" to "Int", "UIntArray" to "UInt")) {
            val specialized = factory.createClassType("kotlin", arrayName, nullable = true)
            assertTrue(specialized.isArray)
            assertSame(specialized, specialized.arrayType())
            assertEquals(factory.createClassType("kotlin", elementName), specialized.elementType())
        }
        assertFalse(nullableInt.isArray)
        assertNull(nullableInt.elementType())
    }

    @Test
    fun preservesPlatformBoundsAndDefinitelyNonNullTypes() {
        val text = factory.createClassType("kotlin", "String")
        val nullableText = factory.createClassType("kotlin", "String", nullable = true)
        val platform = ConeFlexibleType(
            assertIs<ConeClassLikeType>(text.asK2FirType()),
            assertIs<ConeClassLikeType>(nullableText.asK2FirType()),
            isTrivial = false
        )
        val flexible = assertIs<FirFlexibleType>(platform.asKcmlFirType())
        assertEquals(text, flexible.lowerBound)
        assertEquals(nullableText, flexible.upperBound)
        assertSame(platform, flexible.asK2FirType())
        assertEquals(text, flexible.nonnull())
        assertEquals(nullableText, flexible.nullable())

        val parameter = factory.createTypeParameterType(FirTypeParameterSymbol().asKcmlFirSymbol())
        val nonNull = ConeDefinitelyNotNullType(assertIs<ConeTypeParameterType>(parameter.asK2FirType()))
        val wrapped = assertIs<FirDefinitelyNotNullType>(nonNull.asKcmlFirType())
        assertEquals(parameter, wrapped.original)
        assertFalse(wrapped.isMarkedNullable)
        assertSame(nonNull, wrapped.asK2FirType())
        assertEquals(parameter.nullable(), wrapped.nullable())
        assertEquals(wrapped, wrapped.nonnull())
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

    @OptIn(PrivateSessionConstructor::class, SessionConfiguration::class)
    private fun createSession(): FirSession {
        val session = object : FirSession(Kind.Source) {}
        val module = FirSourceModuleData(
            Name.identifier("test"), emptyList(), emptyList(), emptyList(), JvmPlatforms.defaultJvmPlatform
        )
        module.bindSession(session)
        session.register(FirModuleData::class, module)
        session.register(FirCachesFactory::class, FirThreadUnsafeCachesFactory)
        session.register(FirKotlinScopeProvider::class, FirKotlinScopeProvider())
        session.register(FirSymbolProvider::class, FirEmptySymbolProvider(session))
        return session
    }
}