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

import dev.karmakrafts.kcml.api.fir.FirClassKind
import dev.karmakrafts.kcml.api.fir.FirDeclarationStatus
import dev.karmakrafts.kcml.api.fir.FirFactory
import dev.karmakrafts.kcml.api.fir.FirModality
import dev.karmakrafts.kcml.api.fir.FirParameter
import dev.karmakrafts.kcml.api.fir.FirVisibility
import dev.karmakrafts.kcml.api.fir.element.FirClass
import dev.karmakrafts.kcml.api.fir.element.FirConstructor
import dev.karmakrafts.kcml.api.fir.element.FirFunction
import dev.karmakrafts.kcml.api.fir.element.FirProperty
import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeParameterType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirTypeParameterSymbol
import dev.karmakrafts.kcml.fir.k2.element.K2FirTypeParameterType
import dev.karmakrafts.kcml.fir.k2.element.asK2FirType
import dev.karmakrafts.kcml.fir.k2.element.asK2FirTypeProjection
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirElement
import dev.karmakrafts.kcml.fir.k2.element.asKcmlFirType
import dev.karmakrafts.kcml.fir.k2.symbol.asK2FirSymbol
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.plugin.ClassBuildingContext
import org.jetbrains.kotlin.fir.plugin.DeclarationBuildingContext
import org.jetbrains.kotlin.fir.plugin.FunctionBuildingContext
import org.jetbrains.kotlin.fir.plugin.PropertyBuildingContext
import org.jetbrains.kotlin.fir.plugin.SimpleFunctionBuildingContext
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.plugin.createTopLevelFunction
import org.jetbrains.kotlin.fir.plugin.createTopLevelProperty
import org.jetbrains.kotlin.fir.types.ConeClassLikeTypeImpl
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.toLookupTag
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.fir.extensions.FirExtension as KotlinFirExtension

@OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
internal class K2FirFactory( // @formatter:off
    private val extension: KotlinFirExtension,
    private val key: GeneratedDeclarationKey
) : FirFactory { // @formatter:on
    override fun createClassType(
        packageName: String, relativeName: String, nullable: Boolean, typeArguments: List<FirTypeProjection?>
    ): FirType {
        val id = ClassId(qualifiedName(packageName, allowRoot = true), qualifiedName(relativeName), false)
        val arguments = typeArguments.map { (it ?: FirTypeProjection.Star).asK2FirTypeProjection() }.toTypedArray()
        return ConeClassLikeTypeImpl(id.toLookupTag(), arguments, nullable).asKcmlFirType()
    }

    override fun createTypeParameterType(symbol: FirTypeParameterSymbol, nullable: Boolean): FirTypeParameterType {
        val parameter = symbol.asK2FirSymbol()
        return K2FirTypeParameterType(ConeTypeParameterType(parameter.toLookupTag(), nullable))
    }

    override fun createTopLevelClass(
        packageName: String, name: String, kind: FirClassKind, superTypes: List<FirType>, status: FirDeclarationStatus
    ): FirClass {
        val id = ClassId(qualifiedName(packageName, allowRoot = true), identifier(name))
        return extension.createTopLevelClass(id, key, kind.asK2Kind()) {
            configureClass(kind, superTypes, status)
        }.asKcmlFirElement() as FirClass
    }

    override fun createNestedClass(
        owner: FirClassSymbol, name: String, kind: FirClassKind, superTypes: List<FirType>, status: FirDeclarationStatus
    ): FirClass = extension.createNestedClass(owner.asK2FirSymbol(), identifier(name), key, kind.asK2Kind()) {
        configureClass(kind, superTypes, status)
    }.asKcmlFirElement() as FirClass

    override fun createCompanionObject(owner: FirClassSymbol, superTypes: List<FirType>): FirClass =
        extension.createCompanionObject(owner.asK2FirSymbol(), key) {
            superTypes.forEach { superType(it.asK2FirType()) }
        }.asKcmlFirElement() as FirClass

    override fun createTopLevelFunction(
        packageName: String,
        name: String,
        returnType: FirType,
        parameters: List<FirParameter>,
        status: FirDeclarationStatus,
        extensionReceiverType: FirType?,
        generateBodyStub: Boolean
    ): FirFunction {
        require(!status.isOverride) { "Only member callables can override declarations" }
        val id = CallableId(qualifiedName(packageName, allowRoot = true), identifier(name))
        return extension.createTopLevelFunction(key, id, returnType.asK2FirType()) {
            configureFunction(parameters, status, extensionReceiverType, generateBodyStub)
        }.asKcmlFirElement() as FirFunction
    }

    override fun createMemberFunction(
        owner: FirClassSymbol,
        name: String,
        returnType: FirType,
        parameters: List<FirParameter>,
        status: FirDeclarationStatus,
        extensionReceiverType: FirType?,
        generateBodyStub: Boolean
    ): FirFunction =
        extension.createMemberFunction(owner.asK2FirSymbol(), key, identifier(name), returnType.asK2FirType()) {
            configureFunction(parameters, status, extensionReceiverType, generateBodyStub)
        }.asKcmlFirElement() as FirFunction

    override fun createTopLevelProperty(
        packageName: String,
        name: String,
        type: FirType,
        isVal: Boolean,
        hasBackingField: Boolean,
        status: FirDeclarationStatus,
        extensionReceiverType: FirType?,
        generateInitializerStub: Boolean
    ): FirProperty {
        require(!status.isOverride) { "Only member callables can override declarations" }
        val id = CallableId(qualifiedName(packageName, allowRoot = true), identifier(name))
        return extension.createTopLevelProperty(key, id, type.asK2FirType(), isVal, hasBackingField) {
            configureProperty(hasBackingField, status, extensionReceiverType, generateInitializerStub)
        }.asKcmlFirElement() as FirProperty
    }

    override fun createMemberProperty(
        owner: FirClassSymbol,
        name: String,
        type: FirType,
        isVal: Boolean,
        hasBackingField: Boolean,
        status: FirDeclarationStatus,
        extensionReceiverType: FirType?,
        generateInitializerStub: Boolean
    ): FirProperty = extension.createMemberProperty(
        owner.asK2FirSymbol(), key, identifier(name), type.asK2FirType(), isVal, hasBackingField
    ) {
        configureProperty(hasBackingField, status, extensionReceiverType, generateInitializerStub)
    }.asKcmlFirElement() as FirProperty

    override fun createConstructor(
        owner: FirClassSymbol,
        parameters: List<FirParameter>,
        isPrimary: Boolean,
        delegateToNoArgSuperConstructor: Boolean,
        visibility: FirVisibility
    ): FirConstructor =
        extension.createConstructor(owner.asK2FirSymbol(), key, isPrimary, delegateToNoArgSuperConstructor) {
            this.visibility = visibility.asK2Visibility()
            addParameters(parameters)
        }.asKcmlFirElement() as FirConstructor

    private fun ClassBuildingContext.configureClass(
        kind: FirClassKind, superTypes: List<FirType>, status: FirDeclarationStatus
    ) {
        require(!status.isOverride) { "Only member callables can override declarations" }
        configureStatus(status, if (kind == FirClassKind.INTERFACE) Modality.ABSTRACT else Modality.FINAL)
        superTypes.forEach { superType(it.asK2FirType()) }
    }

    private fun SimpleFunctionBuildingContext.configureFunction(
        parameters: List<FirParameter>, status: FirDeclarationStatus, receiverType: FirType?, generateBodyStub: Boolean
    ) {
        configureStatus(status)
        require(!generateBodyStub || modality != Modality.ABSTRACT) { "Abstract functions cannot have a body" }
        addParameters(parameters)
        if (receiverType != null) extensionReceiverType(receiverType.asK2FirType())
        if (generateBodyStub) withGeneratedDefaultBody()
    }

    private fun PropertyBuildingContext.configureProperty(
        hasBackingField: Boolean, status: FirDeclarationStatus, receiverType: FirType?, generateInitializerStub: Boolean
    ) {
        configureStatus(status)
        require(!hasBackingField || (receiverType == null && modality != Modality.ABSTRACT)) {
            "Extension and abstract properties cannot have backing fields"
        }
        require(!generateInitializerStub || hasBackingField) { "An initializer requires a backing field" }
        if (receiverType != null) extensionReceiverType(receiverType.asK2FirType())
        if (generateInitializerStub) withGeneratedDefaultInitializer()
    }

    private fun DeclarationBuildingContext<*>.configureStatus(
        modifiers: FirDeclarationStatus, defaultModality: Modality = Modality.FINAL
    ) {
        visibility = modifiers.visibility.asK2Visibility()
        modality = when (modifiers.modality) {
            FirModality.FINAL -> Modality.FINAL
            FirModality.OPEN -> Modality.OPEN
            FirModality.ABSTRACT -> Modality.ABSTRACT
            FirModality.SEALED -> Modality.SEALED
            null -> defaultModality
        }
        if (modifiers.isOverride) status { isOverride = true }
    }

    private fun FunctionBuildingContext<*>.addParameters(parameters: List<FirParameter>) {
        parameters.forEach {
            valueParameter(
                identifier(it.name), it.type.asK2FirType(), isVararg = it.isVararg, hasDefaultValue = it.hasDefaultValue
            )
        }
    }

    private fun FirVisibility.asK2Visibility() = when (this) {
        FirVisibility.PUBLIC -> Visibilities.Public
        FirVisibility.INTERNAL -> Visibilities.Internal
        FirVisibility.PROTECTED -> Visibilities.Protected
        FirVisibility.PRIVATE -> Visibilities.Private
    }


    private fun FirClassKind.asK2Kind(): ClassKind = when (this) {
        FirClassKind.CLASS -> ClassKind.CLASS
        FirClassKind.INTERFACE -> ClassKind.INTERFACE
        FirClassKind.OBJECT -> ClassKind.OBJECT
        FirClassKind.ENUM_CLASS -> ClassKind.ENUM_CLASS
        FirClassKind.ANNOTATION_CLASS -> ClassKind.ANNOTATION_CLASS
    }

    private fun qualifiedName(value: String, allowRoot: Boolean = false): FqName {
        if (allowRoot && value.isEmpty()) return FqName.ROOT
        value.split('.').forEach(::identifier)
        return FqName(value)
    }

    private fun identifier(value: String): Name {
        require(Name.isValidIdentifier(value) && value.isNotBlank()) { "Invalid FIR identifier: '$value'" }
        return Name.identifier(value)
    }
}