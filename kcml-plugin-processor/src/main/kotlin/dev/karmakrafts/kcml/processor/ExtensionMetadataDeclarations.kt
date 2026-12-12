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

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds

internal object ExtensionMetadataKey : GeneratedDeclarationKey()

internal class ExtensionMetadataDeclarations(session: FirSession) : FirDeclarationGenerationExtension(session) {
    private val idMarker = LookupPredicate.create { annotated(KCMLNames.extensionIdMarker.asSingleFqName()) }
    private val dependencyMarker =
        LookupPredicate.create { annotated(KCMLNames.extensionDependencyMarker.asSingleFqName()) }

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(idMarker, dependencyMarker)
    }

    @OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
    override fun getCallableNamesForClass(classSymbol: FirClassSymbol<*>, context: MemberGenerationContext): Set<Name> {
        val provider = session.predicateBasedProvider
        val hasId = provider.matches(idMarker, classSymbol)
        val hasDependencies = provider.matches(dependencyMarker, classSymbol)
        if (!hasId && !hasDependencies) return emptySet()
        val declared = classSymbol.fir.declarations.filterIsInstance<FirProperty>()
        return buildSet {
            if (hasId && declared.none { it.name == KCMLNames.id }) add(KCMLNames.id)
            if (declared.none { it.name == KCMLNames.dependencies }) add(KCMLNames.dependencies)
        }
    }

    override fun generateProperties(
        callableId: CallableId, context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner ?: return emptyList()
        val name = callableId.callableName
        if (name !in getCallableNamesForClass(owner, context)) return emptyList()
        val type = if (name == KCMLNames.id) StandardClassIds.String.constructClassLikeType()
        else StandardClassIds.List.constructClassLikeType(arrayOf(KCMLNames.dependencyType.constructClassLikeType()))
        return listOf(createMemberProperty(owner, ExtensionMetadataKey, name, type, hasBackingField = false) {
            status { isOverride = true }
        }.symbol)
    }
}