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

package dev.karmakrafts.kcml.extension

import dev.karmakrafts.kcml.api.extension.FirExtension
import dev.karmakrafts.kcml.api.frontend.FirFrontend
import dev.karmakrafts.kcml.api.log.LoggerFactory
import dev.karmakrafts.kcml.api.plugin.PluginLoader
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
import dev.karmakrafts.kcml.frontend.FirFrontendImpl
import dev.karmakrafts.kcml.plugin.PluginLoaderImpl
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

internal class FirExtensionAdapter( // @formatter:off
    val loader: PluginLoader,
    val config: CompilerConfiguration,
    val loggerFactory: LoggerFactory,
    session: FirSession,
    val extensions: List<Pair<String, FirExtension>>
) : FirDeclarationGenerationExtension(session) { // @formatter:on
    private object DeclarationKey : GeneratedDeclarationKey()

    private val fir = K2FirApi(this, DeclarationKey)
    init {
        loader.logger.info("Initializing FIR extension adapter")
    }

    private fun createFrontend(pluginId: String): FirFrontend {
        val logger = loggerFactory.getForPlugin(pluginId)
        return FirFrontendImpl( // @formatter:off
            pluginId = pluginId,
            loggerFactory = loggerFactory,
            logger = logger,
            loader = loader,
            compileTarget = PluginLoaderImpl.getCompileTarget(config)
        ) // @formatter:on
    }

    override fun generateConstructors(context: MemberGenerationContext): List<FirConstructorSymbol> {
        val generationContext = context.asKcmlFirMemberGenerationContext()
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.generateConstructors(createFrontend(pluginId), generationContext) }
                .map { it.asK2FirSymbol() }
        }
    }

    override fun generateFunctions( // @formatter:off
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> { // @formatter:on
        val id = callableId.asKcmlFirCallableIdOrNull() ?: return emptyList()
        val generationContext = context?.asKcmlFirMemberGenerationContext()
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.generateFunctions(createFrontend(pluginId), id, generationContext) }
                .map { it.asK2FirSymbol() }
        }
    }

    override fun generateNestedClassLikeDeclaration( // @formatter:off
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? { // @formatter:on
        val ownerSymbol = owner.asKcmlFirSymbol()
        val generationContext = context.asKcmlFirNestedClassGenerationContext()
        for ([pluginId, extension] in extensions) {
            val symbol = fir.withScope {
                extension.generateNestedClassLikeDeclaration(createFrontend(pluginId), ownerSymbol, name.asString(), generationContext)
            } ?: continue
            return symbol.asK2FirSymbol()
        }
        return null
    }

    override fun generateProperties( // @formatter:off
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> { // @formatter:on
        val id = callableId.asKcmlFirCallableIdOrNull() ?: return emptyList()
        val generationContext = context?.asKcmlFirMemberGenerationContext()
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.generateProperties(createFrontend(pluginId), id, generationContext) }
                .map { it.asK2FirSymbol() }
        }
    }

    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        val id = classId.asKcmlFirClassId()
        for ([pluginId, extension] in extensions) {
            val symbol = fir.withScope { extension.generateTopLevelClassLikeDeclaration(createFrontend(pluginId), id) }
                ?: continue
            return symbol.asK2FirSymbol()
        }
        return null
    }

    override fun getCallableNamesForClass( // @formatter:off
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> { // @formatter:on
        val symbol = classSymbol.asKcmlFirSymbol()
        val generationContext = context.asKcmlFirMemberGenerationContext()
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.getCallableNamesForClass(createFrontend(pluginId), symbol, generationContext) }
        }.mapTo(mutableSetOf(), String::asK2FirName)
    }

    override fun getNestedClassifiersNames( // @formatter:off
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> { // @formatter:on
        val symbol = classSymbol.asKcmlFirSymbol()
        val generationContext = context.asKcmlFirNestedClassGenerationContext()
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.getNestedClassifiersNames(createFrontend(pluginId), symbol, generationContext) }
        }.mapTo(mutableSetOf(), String::asK2FirName)
    }

    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelCallableIds(): Set<CallableId> {
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.getTopLevelCallableIds(createFrontend(pluginId)) }
        }.mapTo(mutableSetOf()) { it.asK2CallableId() }
    }

    @ExperimentalTopLevelDeclarationsGenerationApi
    override fun getTopLevelClassIds(): Set<ClassId> {
        return extensions.flatMap { [pluginId, extension] ->
            fir.withScope { extension.getTopLevelClassIds(createFrontend(pluginId)) }
        }.mapTo(mutableSetOf()) { it.asK2ClassId() }
    }

    override fun hasPackage(packageFqName: FqName): Boolean {
        return extensions.any { [pluginId, extension] ->
            fir.withScope { extension.hasPackage(createFrontend(pluginId), packageFqName.asString()) }
        }
    }
}