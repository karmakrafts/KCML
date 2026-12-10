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
import dev.karmakrafts.kcml.api.ir.element.IrConstant
import dev.karmakrafts.kcml.api.ir.element.IrDeclarationContainer
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrField
import dev.karmakrafts.kcml.api.ir.element.IrFile
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrStatement
import dev.karmakrafts.kcml.api.ir.element.IrSymbol
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrValueDeclaration

/**
 * Builds executable IR in one compilation context. Use inputs from that context only.
 * Nodes have a single tree location: move existing nodes rather than sharing them between parents.
 * The caller is responsible for producing well-typed IR with visible, in-scope references.
 */
public interface IrFactory {
    public fun builtinType(type: IrBuiltinType): IrType

    /** Looks up a class using a dot-separated relative name, recording the lookup from [fromFile]. */
    public fun findClass(fromFile: IrFile, packageName: String, relativeName: String): IrSymbol?

    /** Looks up top-level functions, including overloads, recording the lookup from [fromFile]. */
    public fun findTopLevelFunctions(fromFile: IrFile, packageName: String, name: String): List<IrSymbol>

    /** Creates and attaches a private function. A class member receives a dispatch receiver. */
    public fun createFunction(
        owner: IrDeclarationContainer, name: String, returnType: IrType, parameters: List<IrParameter> = emptyList()
    ): IrFunction

    public fun createBlockBody(statements: List<IrStatement>): IrBody

    public fun createExpressionBody(expression: IrExpression): IrBody

    /** Supports null, Boolean, Char, String and signed primitive numbers. */
    public fun createConstant(value: Any?): IrConstant

    public fun createGetValue(value: IrValueDeclaration): IrExpression

    /** Reads [field]. Omit the receiver for static fields. */
    public fun createGetField(field: IrField, receiver: IrExpression? = null): IrExpression

    /** Writes [field]. Omit the receiver for static fields. */
    public fun createSetField(field: IrField, value: IrExpression, receiver: IrExpression? = null): IrExpression

    public fun createReturn(target: IrFunction, value: IrExpression): IrExpression

    /**
     * Calls a function or constructs a class. Arguments follow [IrFunction.parameters] order (including receivers);
     * null omits a defaulted regular argument or a vararg. Supply all type arguments and, when type
     * substitution changes the return type, the substituted [resultType]. For a constructor, class type
     * arguments precede constructor type arguments. This does not create `this` or `super` delegation.
     */
    public fun createCall(
        target: IrSymbol,
        arguments: List<IrExpression?>,
        typeArguments: List<IrType> = emptyList(),
        resultType: IrType? = null
    ): IrCall

    /**
     * Replaces expressions strictly below [root], in post-order. Replacements are not revisited.
     * The caller must preserve the type, evaluation order and side effects where required.
     */
    public fun transformExpressions(root: IrElement, transform: (IrExpression) -> IrExpression)
}