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

package dev.karmakrafts.kcml.api.ir

import dev.karmakrafts.kcml.api.ir.element.IrBody
import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrClass
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrDeclarationContainer
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrField
import dev.karmakrafts.kcml.api.ir.element.IrFile
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrStatement
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrValueDeclaration
import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol

/**
 * Builds executable IR in one compilation context. Use inputs from that context only.
 * Nodes have a single tree location: move existing nodes rather than sharing them between parents.
 * The caller is responsible for producing well-typed IR with visible, in-scope references.
 */
public interface IrFactory {
    /**
     * Resolves declarations used by generated code by recording lookups from a virtual built-ins file.
     *
     * @throws IllegalStateException if this factory has no lookup context.
     */
    public val builtInsFinder: IrDeclarationFinder

    /**
     * Resolves declarations, recording lookups from [source].
     *
     * @throws IllegalStateException if this factory has no lookup context.
     */
    public fun getFinderForSource(source: IrFile): IrDeclarationFinder

    /**
     * Looks up a class, recording the lookup from [fromFile]. Use an empty [packageName] for the root
     * package and a dot-separated [relativeName] for a nested class. Returns null if no class is found.
     */
    public fun findClass(fromFile: IrFile, packageName: String, relativeName: String): IrClassSymbol? =
        getFinderForSource(fromFile).findClass(packageName, relativeName)

    /**
     * Looks up top-level functions named [name], including overloads, recording the lookup from [fromFile].
     * Use an empty [packageName] for the root package. Returns an empty list if no functions are found.
     */
    public fun findTopLevelFunctions(fromFile: IrFile, packageName: String, name: String): List<IrFunctionSymbol> =
        getFinderForSource(fromFile).findFunctions(packageName, name)

    /**
     * Attaches a private function with [name] and [returnType] to a file or class [owner].
     * A class member receives a dispatch receiver before the supplied regular [parameters].
     * Assign the function body separately if it is required.
     */
    public fun createFunction(
        owner: IrDeclarationContainer, name: String, returnType: IrType, parameters: List<IrParameter> = emptyList()
    ): IrFunction

    /**
     * Adds a private primary constructor to an [owner] that is an object without a constructor.
     * Delegates to its superclass's parameterless constructor and runs the instance initializers.
     */
    public fun createDefaultObjectConstructor(owner: IrClass): IrFunction

    /** Creates an expression that reads the singleton instance of [owner], which must be an object. */
    public fun createGetObject(owner: IrClass): IrExpression

    /**
     * Wraps a local non-suspend [function] with only regular parameters and no type parameters
     * in a lambda expression. The function must not also appear elsewhere in the tree.
     */
    public fun createFunctionExpression(function: IrFunction): IrExpression

    /** Creates a block body containing [statements] in execution order. */
    public fun createBlockBody(statements: List<IrStatement>): IrBody

    /** Creates a body consisting of the single [expression]. */
    public fun createExpressionBody(expression: IrExpression): IrBody

    /**
     * Creates a constant for [value]. Supports null, Boolean, Char, String, Byte, Short, Int, Long, Float and Double.
     *
     * @throws IllegalArgumentException if [value] has an unsupported type.
     */
    public fun createConstant(value: Any?): IrConstant

    /** Creates an expression that reads the in-scope declaration [value]. */
    public fun createGetValue(value: IrValueDeclaration): IrExpression

    /** Reads [field]. Supply a [receiver] for instance fields and omit it for static fields. */
    public fun createGetField(field: IrField, receiver: IrExpression? = null): IrExpression

    /** Assigns [value] to [field]. Supply a [receiver] for instance fields and omit it for static fields. */
    public fun createSetField(field: IrField, value: IrExpression, receiver: IrExpression? = null): IrExpression

    /** Creates a return of [value] from [target]. The return expression has type `Nothing`. */
    public fun createReturn(target: IrFunction, value: IrExpression): IrExpression

    /**
     * Calls a function or constructs a class using its bound [target] symbol. Supply [arguments] in
     * [IrFunction.parameters] order, including receivers; use null for an omitted defaulted regular argument
     * or vararg. Supply all [typeArguments], with class arguments before constructor arguments for a constructor.
     * By default the call has the declared return type; supply [resultType] when type substitution changes it.
     * This does not create `this` or `super` delegation.
     */
    public fun createCall(
        target: IrFunctionSymbol,
        arguments: List<IrExpression?>,
        typeArguments: List<IrType> = emptyList(),
        resultType: IrType? = null
    ): IrCall

    /**
     * Applies [transform] to expressions strictly below [root], in post-order. Return the same expression to
     * leave it in place. Replacement expressions are not revisited.
     * The caller must preserve the type, evaluation order and side effects where required.
     */
    public fun transformExpressions(root: IrElement, transform: (IrExpression) -> IrExpression)
}