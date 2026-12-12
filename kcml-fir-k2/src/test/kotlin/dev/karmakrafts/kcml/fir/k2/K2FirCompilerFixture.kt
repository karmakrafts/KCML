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

import dev.karmakrafts.kcml.api.fir.FirCallableId
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.FirParameter
import dev.karmakrafts.kcml.api.fir.element.FirClass
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import dev.karmakrafts.kcml.api.fir.hasAnnotation
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirElement
import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal fun compileFirConsumer(source: Path, destination: Path, vararg options: String): Pair<ExitCode, String> {
    val stdlib = Path.of(Unit::class.java.protectionDomain.codeSource.location.toURI())
    val output = ByteArrayOutputStream()
    val exit = PrintStream(output, false, Charsets.UTF_8).use { stream ->
        K2JVMCompiler().exec(
            stream,
            "-no-stdlib",
            "-no-reflect",
            "-classpath",
            stdlib.toString(),
            "-Xrender-internal-diagnostic-names",
            "-d",
            destination.toString(),
            *options,
            source.toString()
        )
    }
    return exit to output.toString(Charsets.UTF_8)
}

@OptIn(ExperimentalCompilerApi::class)
internal fun createFirTestPluginJar(path: Path): Path {
    // The compiler's plugin loader discovers the service here and loads its class from the test classpath.
    JarOutputStream(Files.newOutputStream(path)).use { jar ->
        jar.putNextEntry(JarEntry("META-INF/services/${CompilerPluginRegistrar::class.java.name}"))
        jar.write("${K2FirCompilerTestRegistrar::class.java.name}\n".toByteArray())
        jar.closeEntry()
    }
    return path
}

@OptIn(ExperimentalCompilerApi::class)
class K2FirCompilerTestRegistrar : CompilerPluginRegistrar() {
    override val supportsK2: Boolean = true
    override val pluginId: String = "kcml.fir.integration-test"

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        FirExtensionRegistrarAdapter.registerExtension(object : FirExtensionRegistrar() {
            override fun ExtensionRegistrarContext.configurePlugin() {
                +::CompilerTestFirExtension
            }
        })
    }
}

@OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
private class CompilerTestFirExtension(session: FirSession) : FirDeclarationGenerationExtension(session) {
    private object TestKey : GeneratedDeclarationKey()

    private val extensionId = FirCallableId("fixture.generated", "generatedExtension")
    private val markerId = FirClassId("fixture.consumer", "GenerateMembers")
    private val hostId = FirClassId("fixture.consumer", "Host")
    private val propertyId = FirCallableId("fixture.consumer", "generatedValue", "Host")
    private val nestedName = "Nested"
    private val nestedId = FirClassId("fixture.consumer", "Host.Nested")
    private val factory = K2FirFactory(this, TestKey)
    private val builtinTypes = K2BuiltinFirTypes()

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(LookupPredicate.create { annotated(markerId.asK2ClassId().asSingleFqName()) })
    }

    override fun hasPackage(packageFqName: FqName): Boolean = packageFqName.asString() == extensionId.packageName

    override fun getTopLevelCallableIds(): Set<CallableId> = setOf(extensionId.asK2CallableId())

    override fun generateFunctions(
        callableId: CallableId, context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val id = callableId.asKcmlFirCallableId()
        if (id != extensionId || context != null) return emptyList()
        val function = factory.createTopLevelFunction(
            id.packageName,
            id.callableName,
            builtinTypes.intType,
            extensionReceiverType = builtinTypes.stringType,
            generateBodyStub = true
        )
        return listOf(function.symbol.asK2FirSymbol())
    }

    @OptIn(SymbolInternals::class)
    override fun getCallableNamesForClass(classSymbol: FirClassSymbol<*>, context: MemberGenerationContext): Set<Name> =
        when (context.asKcmlFirMemberGenerationContext().ownerId) {
            hostId -> if (classSymbol.fir.asKcmlFirElement().hasAnnotation(markerId)) {
                setOf(propertyId.callableName.asK2FirName())
            }
            else emptySet()

            nestedId -> setOf(FirCallableId.CONSTRUCTOR_NAME.asK2FirName())
            else -> emptySet()
        }

    @OptIn(SymbolInternals::class)
    override fun generateProperties(
        callableId: CallableId, context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val id = callableId.asKcmlFirCallableId()
        val input = context?.asKcmlFirMemberGenerationContext() ?: return emptyList()
        if (id != propertyId) return emptyList()
        val parameter = assertIs<FirClass>(context.owner.fir.asKcmlFirElement()).typeParameters.single()
        assertEquals("T", parameter.name)
        val element = factory.createTypeParameterType(parameter.symbol, nullable = true)
        val list = builtinTypes.listType.withTypeArguments(listOf(element))
        val map = builtinTypes.mapType.withTypeArguments(listOf(FirTypeProjection.Star, list))
        val property = factory.createMemberProperty(
            input.owner, id.callableName, map, generateInitializerStub = true
        )
        return listOf(property.symbol.asK2FirSymbol())
    }

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>, context: NestedClassGenerationContext
    ): Set<Name> = if (context.asKcmlFirNestedClassGenerationContext().ownerId == hostId) {
        setOf(nestedName.asK2FirName())
    }
    else emptySet()

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>, name: Name, context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        val input = context.asKcmlFirNestedClassGenerationContext()
        if (input.ownerId != hostId || name.asString() != nestedName) return null
        return factory.createNestedClass(
            input.owner, name.asString()
        ).symbol.asK2FirSymbol()
    }

    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        val input = context.asKcmlFirMemberGenerationContext()
        if (input.ownerId != nestedId) return emptyList()
        val constructor = factory.createConstructor(
            input.owner,
            listOf(FirParameter("seed", builtinTypes.intType)),
            isPrimary = true,
            delegateToNoArgSuperConstructor = true
        )
        return listOf(constructor.symbol.asK2FirSymbol())
    }
}