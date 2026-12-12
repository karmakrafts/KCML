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

package dev.karmakrafts.kcml.api.fir

import dev.karmakrafts.kcml.api.fir.element.FirClass
import dev.karmakrafts.kcml.api.fir.element.FirConstructor
import dev.karmakrafts.kcml.api.fir.element.FirFunction
import dev.karmakrafts.kcml.api.fir.element.FirProperty
import dev.karmakrafts.kcml.api.fir.element.FirType
import dev.karmakrafts.kcml.api.fir.element.FirTypeParameterType
import dev.karmakrafts.kcml.api.fir.element.FirTypeProjection
import dev.karmakrafts.kcml.api.fir.symbol.FirClassSymbol
import dev.karmakrafts.kcml.api.fir.symbol.FirTypeParameterSymbol

/**
 * Creates FIR types and declarations for compiler extension callbacks. Use types and owner symbols from the
 * same compilation context. Declarations are not registered automatically: return their symbols from the
 * appropriate callbacks and supply executable implementations in backend IR.
 */
public interface FirFactory {
    /**
     * Creates a type without looking up its classifier.
     *
     * @param packageName Dot-separated package name, or the empty string for the root package.
     * @param relativeName Classifier name relative to the package, such as `Outer.Inner`.
     * @param nullable Whether to mark the type nullable.
     * @param typeArguments One projection per type parameter, in order. A bare [FirType] is invariant.
     * Use [FirTypeProjection.Star] for a star projection; `null` is also accepted for compatibility.
     */
    public fun createClassType(
        packageName: String,
        relativeName: String,
        nullable: Boolean = false,
        typeArguments: List<FirTypeProjection?> = emptyList()
    ): FirType

    /** Creates a reference to an existing type parameter, identified by its declaration [symbol]. */
    public fun createTypeParameterType(symbol: FirTypeParameterSymbol, nullable: Boolean = false): FirTypeParameterType

    /** Creates a top-level classifier. Use an empty [packageName] for the root package. */
    public fun createTopLevelClass(
        packageName: String,
        name: String,
        kind: FirClassKind = FirClassKind.CLASS,
        superTypes: List<FirType> = emptyList(),
        status: FirDeclarationStatus = FirDeclarationStatus()
    ): FirClass

    /** Creates a nested classifier for the supplied class [owner] symbol. */
    public fun createNestedClass(
        owner: FirClassSymbol,
        name: String,
        kind: FirClassKind = FirClassKind.CLASS,
        superTypes: List<FirType> = emptyList(),
        status: FirDeclarationStatus = FirDeclarationStatus()
    ): FirClass

    /** Creates the default-named companion of [owner], without attaching it to the owner tree. */
    public fun createCompanionObject(owner: FirClassSymbol, superTypes: List<FirType> = emptyList()): FirClass

    /**
     * Creates a top-level function. Use an empty [packageName] for the root package.
     * [extensionReceiverType] adds an extension receiver; [generateBodyStub] requests a throwing body for IR to replace.
     */
    public fun createTopLevelFunction(
        packageName: String,
        name: String,
        returnType: FirType,
        parameters: List<FirParameter> = emptyList(),
        status: FirDeclarationStatus = FirDeclarationStatus(),
        extensionReceiverType: FirType? = null,
        generateBodyStub: Boolean = false
    ): FirFunction

    /**
     * Creates a function for the class [owner]. [extensionReceiverType] adds an extension receiver.
     * [generateBodyStub] requests a throwing body for IR to replace; leave it off for abstract functions.
     */
    public fun createMemberFunction(
        owner: FirClassSymbol,
        name: String,
        returnType: FirType,
        parameters: List<FirParameter> = emptyList(),
        status: FirDeclarationStatus = FirDeclarationStatus(),
        extensionReceiverType: FirType? = null,
        generateBodyStub: Boolean = false
    ): FirFunction

    /**
     * Creates a top-level property. Use an empty [packageName] for the root package and set [isVal] to `false` for `var`.
     * Set [hasBackingField] to `false` when supplying an [extensionReceiverType].
     * [generateInitializerStub] requests a throwing initializer for IR to replace and requires a backing field.
     */
    public fun createTopLevelProperty(
        packageName: String,
        name: String,
        type: FirType,
        isVal: Boolean = true,
        hasBackingField: Boolean = true,
        status: FirDeclarationStatus = FirDeclarationStatus(),
        extensionReceiverType: FirType? = null,
        generateInitializerStub: Boolean = false
    ): FirProperty

    /**
     * Creates a property for the class [owner]. Set [isVal] to `false` for `var`.
     * Set [hasBackingField] to `false` for abstract properties or when supplying an [extensionReceiverType].
     * [generateInitializerStub] requests a throwing initializer for IR to replace and requires a backing field.
     */
    public fun createMemberProperty(
        owner: FirClassSymbol,
        name: String,
        type: FirType,
        isVal: Boolean = true,
        hasBackingField: Boolean = true,
        status: FirDeclarationStatus = FirDeclarationStatus(),
        extensionReceiverType: FirType? = null,
        generateInitializerStub: Boolean = false
    ): FirProperty

    /**
     * Creates a constructor for the class [owner]. Set [isPrimary] to generate the primary constructor.
     * [delegateToNoArgSuperConstructor] requests a call to the superclass's no-argument constructor.
     */
    public fun createConstructor(
        owner: FirClassSymbol,
        parameters: List<FirParameter> = emptyList(),
        isPrimary: Boolean = false,
        delegateToNoArgSuperConstructor: Boolean = false,
        visibility: FirVisibility = FirVisibility.PUBLIC
    ): FirConstructor
}