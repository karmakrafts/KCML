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
import dev.karmakrafts.kcml.api.ir.element.IrConstructor
import dev.karmakrafts.kcml.api.ir.element.IrDeclaration
import dev.karmakrafts.kcml.api.ir.element.IrDeclarationContainer
import dev.karmakrafts.kcml.api.ir.element.IrElement
import dev.karmakrafts.kcml.api.ir.element.IrEnumEntry
import dev.karmakrafts.kcml.api.ir.element.IrExpression
import dev.karmakrafts.kcml.api.ir.element.IrType
import dev.karmakrafts.kcml.api.ir.element.IrValueDeclaration
import dev.karmakrafts.kcml.api.ir.element.descendants
import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrConstructorSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrEnumEntrySymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrValueSymbol

/** Returns the nearest enclosing declaration container, or null if none exists. */
public fun IrDeclaration.findContainingParent(): IrDeclarationContainer? {
    var current = parent
    while (current is IrDeclaration && current !is IrDeclarationContainer) {
        current = current.parent
    }
    return current as? IrDeclarationContainer
}

/** Returns the first element of type [E] matching [predicate] in depth-first pre-order, including this element. */
public inline fun <reified E : IrElement> IrElement.findChild(predicate: (E) -> Boolean = { true }): E? {
    if (this is E && predicate(this)) return this
    for (child in descendants()) {
        if (child is E && predicate(child)) return child
    }
    return null
}

/** Creates an expression that reads this in-scope value declaration using [factory]. */
public fun IrValueDeclaration.load(factory: IrFactory = IrApi.factory): IrExpression = factory.createGetValue(this)

/** Creates a value read using [factory]. Throws [IllegalArgumentException] if this symbol is unbound. */
public fun IrValueSymbol.load(factory: IrFactory = IrApi.factory): IrExpression =
    requireNotNull(owner) { "Expected a bound value declaration symbol" }.load(factory)

/** Creates an ordinary constructor call to the constructor identified by this bound symbol. */
public fun IrConstructorSymbol.new(
    typeArguments: Map<String, IrType> = emptyMap(),
    valueArguments: Map<String, IrExpression> = emptyMap(),
    factory: IrFactory = IrApi.factory
): IrCall = requireNotNull(owner) { "Expected a bound constructor symbol" }.new(typeArguments, valueArguments, factory)

/**
 * Creates an ordinary constructor call using [factory]. Supply all class and constructor [typeArguments]
 * by name, and supply [valueArguments] by parameter name, including any required receiver. Omit only
 * defaulted regular parameters or varargs. The result type is substituted with the given type arguments.
 *
 * Use [IrFactory.createCall] directly when parameter names are ambiguous or an explicit result type is needed.
 */
public fun IrConstructor.new(
    typeArguments: Map<String, IrType> = emptyMap(),
    valueArguments: Map<String, IrExpression> = emptyMap(),
    factory: IrFactory = IrApi.factory
): IrCall = call(typeArguments, valueArguments, factory = factory)

/** Returns the symbol of the enum entry named [name], or throws [IllegalArgumentException] if none exists. */
public fun IrClass.getEnumConstant(name: String): IrEnumEntrySymbol = requireNotNull(
    declarations.filterIsInstance<IrEnumEntry>()
        .find { it.name == name }) { "No entry $name in ${qualifiedName ?: this.name}" }.symbol

/** Returns the symbol of the enum entry named [name] in the class bound to this symbol. */
public fun IrClassSymbol.getEnumConstant(name: String): IrEnumEntrySymbol =
    requireNotNull(owner) { "Expected a bound class symbol" }.getEnumConstant(name)