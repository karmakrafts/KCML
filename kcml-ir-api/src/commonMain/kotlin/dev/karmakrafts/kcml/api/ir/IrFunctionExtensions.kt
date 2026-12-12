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

import dev.karmakrafts.kcml.api.ir.element.IrCall
import dev.karmakrafts.kcml.api.ir.element.IrClass
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrFunction
import dev.karmakrafts.kcml.api.ir.element.IrFunctionAccess
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrTypeParameter
import dev.karmakrafts.kcml.api.ir.element.IrValueParameter
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol

/**
 * Replaces named argument slots without changing any unspecified slots or the expression's result type.
 * A constructor's own type parameters take precedence over same-named class parameters.
 *
 * @throws IllegalStateException if the target is unbound or an argument name is unknown.
 */
public fun IrFunctionAccess.putArguments(
    typeArguments: Map<String, IrType>, valueArguments: Map<String, IrExpression>
) {
    val function = target.requireFunction()
    val newTypes = this.typeArguments.toMutableList()
    val newValues = arguments.toMutableList()
    function.putNamedTypes(function.callTypeParameters(), typeArguments, newTypes)
    function.putNamedValues(function.parameters, valueArguments, newValues)
    if (typeArguments.isNotEmpty()) this.typeArguments = newTypes
    if (valueArguments.isNotEmpty()) arguments = newValues
}

/**
 * Builds a call to this function or constructor from named arguments. Supply all type arguments;
 * only defaulted regular arguments and varargs may be omitted. Context arguments can be supplied by name.
 * Receivers can be supplied by their dedicated parameters or by name, but not both.
 * Arguments are evaluated in IR parameter order, not map iteration order.
 *
 * By default, substitutes the supplied type arguments into the declared return type. Supply [resultType]
 * explicitly when other substitutions are needed, such as from a generic dispatch receiver.
 */
public fun IrFunction.call(
    typeArguments: Map<String, IrType> = emptyMap(),
    valueArguments: Map<String, IrExpression> = emptyMap(),
    dispatchReceiver: IrExpression? = null,
    extensionReceiver: IrExpression? = null,
    resultType: IrType? = null,
    factory: IrFactory = IrApi.factory
): IrCall {
    val typeParameters = callTypeParameters()
    val types = MutableList<IrType?>(typeParameters.size) { null }
    putNamedTypes(typeParameters, typeArguments, types)
    val resolvedTypes = types.mapIndexed { index, type ->
        checkNotNull(type) { "Missing type argument for ${typeParameters[index].name} in $name" }
    }
    val valueParameters = parameters
    val arguments = MutableList<IrExpression?>(valueParameters.size) { null }
    putNamedValues(valueParameters, valueArguments, arguments)
    fun putReceiver(kind: IrParameterKind, receiver: IrExpression?) {
        if (receiver == null) return
        val index = valueParameters.indexOfFirst { it.kind == kind }
        check(index >= 0) { "No $kind parameter found in $name" }
        check(arguments[index] == null) { "Receiver ${valueParameters[index].name} already supplied by name in $name" }
        arguments[index] = receiver
    }
    putReceiver(IrParameterKind.DISPATCH_RECEIVER, dispatchReceiver)
    putReceiver(IrParameterKind.EXTENSION_RECEIVER, extensionReceiver)
    val type = resultType ?: resolvedTypes.takeIf { it.isNotEmpty() }?.let {
        returnType.substitute(typeParameters.zip(it).toMap())
    }
    return factory.createCall(symbol, arguments, resolvedTypes, type)
}

/** Builds a named call to the function or constructor identified by this bound symbol. */
public fun IrFunctionSymbol.call(
    typeArguments: Map<String, IrType> = emptyMap(),
    valueArguments: Map<String, IrExpression> = emptyMap(),
    dispatchReceiver: IrExpression? = null,
    extensionReceiver: IrExpression? = null,
    resultType: IrType? = null,
    factory: IrFactory = IrApi.factory
): IrCall =
    requireFunction().call(typeArguments, valueArguments, dispatchReceiver, extensionReceiver, resultType, factory)

/** Wraps this local lambda function in an expression. The function must not also appear elsewhere in the tree. */
public fun IrFunction.createExpression(factory: IrFactory = IrApi.factory): IrExpression =
    factory.createFunctionExpression(this)

private fun IrFunctionSymbol.requireFunction(): IrFunction =
    checkNotNull(owner) { "Expected a bound IR function symbol" }

private fun IrFunction.callTypeParameters(): List<IrTypeParameter> =
    if (isConstructor) (parent as? IrClass)?.typeParameters.orEmpty() + typeParameters else typeParameters

private fun IrFunction.putNamedTypes(
    parameters: List<IrTypeParameter>, named: Map<String, IrType>, slots: MutableList<IrType?>
) {
    for ([argument, type] in named) {
        val index = parameters.indexOfLast { it.name == argument }
        check(index in slots.indices) { "No type parameter named $argument found in $name" }
        slots[index] = type
    }
}

private fun IrFunction.putNamedValues(
    parameters: List<IrValueParameter>, named: Map<String, IrExpression>, slots: MutableList<IrExpression?>
) {
    for ([argument, expression] in named) {
        val index = parameters.indexOfFirst { it.name == argument }
        check(index in slots.indices) { "No value parameter named $argument found in $name" }
        slots[index] = expression
    }
}