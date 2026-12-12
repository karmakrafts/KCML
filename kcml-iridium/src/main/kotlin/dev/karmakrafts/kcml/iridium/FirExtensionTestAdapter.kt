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
import dev.karmakrafts.kcml.api.extension.FirExtension
import dev.karmakrafts.kcml.fir.k2.K2FirApi
import dev.karmakrafts.kcml.fir.k2.asK2CallableId
import dev.karmakrafts.kcml.fir.k2.asK2ClassId
import dev.karmakrafts.kcml.fir.k2.asK2FirName
import dev.karmakrafts.kcml.fir.k2.asKcmlFirCallableIdOrNull
import dev.karmakrafts.kcml.fir.k2.asKcmlFirClassId
import dev.karmakrafts.kcml.fir.k2.asKcmlFirMemberGenerationContext
import dev.karmakrafts.kcml.fir.k2.asKcmlFirNestedClassGenerationContext
import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol
import dev.karmakrafts.kcml.fir.k2.symbol.asKcmlFirSymbol
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * Adapts a KCML [FirExtension] to Kotlin's FIR declaration-generation API for Iridium tests.
 *
 * Every generation and discovery query is forwarded to [extension] with a session-scoped [frontend].
 *
 * @param session FIR session to which this declaration-generation extension belongs.
 * @param compilerTarget Iridium target used for the frontend context.
 * @param config compiler configuration for the compilation.
 * @property extension KCML extension that supplies generated declarations and discovery results.
 */
public class FirExtensionTestAdapter( // @formatter:off
    session: FirSession,
    compilerTarget: CompilerTarget,
    config: CompilerConfiguration,
    public val extension: FirExtension
) : FirDeclarationGenerationExtension(session) { // @formatter:on
    private object DeclarationKey : GeneratedDeclarationKey()

    private val fir = K2FirApi(this, DeclarationKey)

    /** KCML frontend context passed to each extension callback. */
    public val frontend: TestFirFrontend = TestFirFrontend(session, compilerTarget, config)
    /**
     * Requests constructors from [extension] using [frontend].
     *
     * @param context member-generation context for the class receiving constructors.
     * @return constructor symbols supplied by the KCML extension.
     */
    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        return fir.withScope { extension.generateConstructors(frontend, context.asKcmlFirMemberGenerationContext()) }
            .map { it.asK2FirSymbol() }
    }

    /**
     * Requests functions from [extension] using [frontend].
     *
     * @param callableId identifier of the requested function.
     * @param context member-generation context, or `null` for a top-level request.
     * @return function symbols supplied by the KCML extension.
     */
    override fun generateFunctions(
        callableId: CallableId, context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val id = callableId.asKcmlFirCallableIdOrNull() ?: return emptyList()
        return fir.withScope { extension.generateFunctions(frontend, id, context?.asKcmlFirMemberGenerationContext()) }
            .map { it.asK2FirSymbol() }
    }

    /**
     * Requests a nested class-like declaration from [extension] using [frontend].
     *
     * @param owner class that owns the requested nested declaration.
     * @param name simple name of the requested declaration.
     * @param context FIR context for nested-class generation.
     * @return the generated symbol, or `null` if the KCML extension does not provide it.
     */
    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>, name: Name, context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        return fir.withScope {
            extension.generateNestedClassLikeDeclaration(
                frontend, owner.asKcmlFirSymbol(), name.asString(), context.asKcmlFirNestedClassGenerationContext()
            )
        }?.asK2FirSymbol()
    }

    /**
     * Requests properties from [extension] using [frontend].
     *
     * @param callableId identifier of the requested property.
     * @param context member-generation context, or `null` for a top-level request.
     * @return property symbols supplied by the KCML extension.
     */
    override fun generateProperties(
        callableId: CallableId, context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val id = callableId.asKcmlFirCallableIdOrNull() ?: return emptyList()
        return fir.withScope { extension.generateProperties(frontend, id, context?.asKcmlFirMemberGenerationContext()) }
            .map { it.asK2FirSymbol() }
    }

    /**
     * Requests a top-level class-like declaration from [extension] using [frontend].
     *
     * @param classId identifier of the requested class or type alias.
     * @return the generated symbol, or `null` if the KCML extension does not provide it.
     */
    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        return fir.withScope { extension.generateTopLevelClassLikeDeclaration(frontend, classId.asKcmlFirClassId()) }
            ?.asK2FirSymbol()
    }

    /**
     * Requests callable member names from [extension] using [frontend].
     *
     * @param classSymbol class for which callable names are requested.
     * @param context member-generation context for [classSymbol].
     * @return names of callable members the KCML extension can generate.
     */
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>, context: MemberGenerationContext
    ): Set<Name> {
        return fir.withScope {
            extension.getCallableNamesForClass(frontend, classSymbol.asKcmlFirSymbol(), context.asKcmlFirMemberGenerationContext())
        }.mapTo(mutableSetOf(), String::asK2FirName)
    }

    /**
     * Requests nested classifier names from [extension] using [frontend].
     *
     * @param classSymbol class for which nested classifier names are requested.
     * @param context FIR context for nested-class generation.
     * @return names of nested classifiers the KCML extension can generate.
     */
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>, context: NestedClassGenerationContext
    ): Set<Name> {
        return fir.withScope {
            extension.getNestedClassifiersNames(frontend, classSymbol.asKcmlFirSymbol(), context.asKcmlFirNestedClassGenerationContext())
        }.mapTo(mutableSetOf(), String::asK2FirName)
    }

    /**
     * Requests top-level callable identifiers from [extension] using [frontend].
     *
     * @return identifiers of top-level functions and properties the KCML extension can generate.
     */
    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelCallableIds(): Set<CallableId> =
        fir.withScope { extension.getTopLevelCallableIds(frontend) }.mapTo(mutableSetOf()) { it.asK2CallableId() }

    /**
     * Requests top-level classifier identifiers from [extension] using [frontend].
     *
     * @return identifiers of top-level class-like declarations the KCML extension can generate.
     */
    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelClassIds(): Set<ClassId> =
        fir.withScope { extension.getTopLevelClassIds(frontend) }.mapTo(mutableSetOf()) { it.asK2ClassId() }

    /**
     * Asks [extension] whether it contributes declarations to a package using [frontend].
     *
     * @param packageFqName fully qualified name of the package queried by FIR.
     * @return `true` when the KCML extension reports that it supplies the package.
     */
    override fun hasPackage(packageFqName: FqName): Boolean {
        return fir.withScope { extension.hasPackage(frontend, packageFqName.asString()) }
    }
}