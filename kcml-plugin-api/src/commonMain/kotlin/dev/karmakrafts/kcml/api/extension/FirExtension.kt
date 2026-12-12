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

package dev.karmakrafts.kcml.api.extension

import dev.karmakrafts.kcml.api.fir.FirCallableId
import dev.karmakrafts.kcml.api.fir.FirClassId
import dev.karmakrafts.kcml.api.fir.FirMemberGenerationContext
import dev.karmakrafts.kcml.api.fir.FirNestedClassGenerationContext
import dev.karmakrafts.kcml.api.fir.symbol.FirClassLikeSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirConstructorSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirFunctionSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirPropertySymbol
import dev.karmakrafts.kcml.api.frontend.FirFrontend

/**
 * Supplies declarations to Kotlin's Frontend IR (FIR) through KCML.
 *
 * KCML forwards Kotlin FIR generation queries to registered implementations. Override only the
 * callbacks for declarations the extension owns; the default implementations report no generated
 * declarations or packages. Return symbols of the requested declaration kind from declarations
 * created with [FirFrontend.fir].
 */
public interface FirExtension : Extension {
    /**
     * Generates a top-level class-like declaration requested by FIR.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param classId identifier of the requested class or type alias.
     * @return the generated FIR symbol, or `null` when this extension does not provide [classId].
     */
    public fun generateTopLevelClassLikeDeclaration( // @formatter:off
        frontend: FirFrontend,
        classId: FirClassId
    ): FirClassLikeSymbol? = null // @formatter:on

    /**
     * Generates a nested class-like declaration requested from a FIR class owner.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param owner symbol of the class that owns the requested nested declaration.
     * @param name simple name requested by FIR.
     * @param context FIR context for nested-class generation.
     * @return the generated FIR symbol, or `null` when this extension does not provide [name].
     */
    public fun generateNestedClassLikeDeclaration( // @formatter:off
        frontend: FirFrontend,
        owner: FirClassSymbol,
        name: String,
        context: FirNestedClassGenerationContext
    ): FirClassLikeSymbol? = null // @formatter:on

    /**
     * Generates functions matching a callable identifier.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param callableId identifier of the requested function.
     * @param context member-generation context, or `null` for a top-level request.
     * @return symbols for the functions contributed for [callableId].
     */
    public fun generateFunctions( // @formatter:off
        frontend: FirFrontend,
        callableId: FirCallableId,
        context: FirMemberGenerationContext?
    ): List<FirFunctionSymbol> = emptyList() // @formatter:on

    /**
     * Generates properties matching a callable identifier.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param callableId identifier of the requested property.
     * @param context member-generation context, or `null` for a top-level request.
     * @return symbols for the properties contributed for [callableId].
     */
    public fun generateProperties( // @formatter:off
        frontend: FirFrontend,
        callableId: FirCallableId,
        context: FirMemberGenerationContext?
    ): List<FirPropertySymbol> = emptyList() // @formatter:on

    /**
     * Generates constructors for the class represented by a FIR member-generation context.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param context member-generation context for the class receiving constructors.
     * @return symbols for the constructors contributed by this extension.
     */
    public fun generateConstructors( // @formatter:off
        frontend: FirFrontend,
        context: FirMemberGenerationContext
    ): List<FirConstructorSymbol> = emptyList() // @formatter:on

    /**
     * Reports whether this extension contributes declarations to a package.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param packageName dot-separated package name, or the empty string for the root package.
     * @return `true` when the package is supplied by this extension.
     */
    public fun hasPackage( // @formatter:off
        frontend: FirFrontend,
        packageName: String
    ): Boolean = false // @formatter:on

    /**
     * Lists callable names this extension can generate for a FIR class.
     *
     * FIR uses the returned names to decide which member generation callbacks to invoke.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param classSymbol class for which member names are requested.
     * @param context member-generation context for [classSymbol].
     * @return names of callable members that may be generated; use [FirCallableId.CONSTRUCTOR_NAME]
     * to request constructor generation.
     */
    public fun getCallableNamesForClass( // @formatter:off
        frontend: FirFrontend,
        classSymbol: FirClassSymbol,
        context: FirMemberGenerationContext
    ): Set<String> = emptySet() // @formatter:on

    /**
     * Lists nested classifier names this extension can generate for a FIR class.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @param classSymbol class for which nested classifier names are requested.
     * @param context FIR context for nested-class generation.
     * @return names of nested classes or type aliases that may be generated.
     */
    public fun getNestedClassifiersNames( // @formatter:off
        frontend: FirFrontend,
        classSymbol: FirClassSymbol,
        context: FirNestedClassGenerationContext
    ): Set<String> = emptySet() // @formatter:on

    /**
     * Lists identifiers of top-level callables generated by this extension.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @return identifiers FIR can use to request generated top-level functions and properties.
     */
    public fun getTopLevelCallableIds(frontend: FirFrontend): Set<FirCallableId> = emptySet()

    /**
     * Lists identifiers of top-level class-like declarations generated by this extension.
     *
     * @param frontend KCML services scoped to the active FIR session.
     * @return identifiers FIR can use to request generated top-level classifiers.
     */
    public fun getTopLevelClassIds(frontend: FirFrontend): Set<FirClassId> = emptySet()
}