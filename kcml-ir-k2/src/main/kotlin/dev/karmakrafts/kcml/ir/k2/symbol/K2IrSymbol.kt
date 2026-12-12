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

package dev.karmakrafts.kcml.ir.k2.symbol

import dev.karmakrafts.kcml.ir.k2.element.K2IrClass
import dev.karmakrafts.kcml.ir.k2.element.K2IrConstructor
import dev.karmakrafts.kcml.ir.k2.element.K2IrEnumEntry
import dev.karmakrafts.kcml.ir.k2.element.K2IrField
import dev.karmakrafts.kcml.ir.k2.element.K2IrFile
import dev.karmakrafts.kcml.ir.k2.element.K2IrFunction
import dev.karmakrafts.kcml.ir.k2.element.K2IrProperty
import dev.karmakrafts.kcml.ir.k2.element.K2IrReturnableBlock
import dev.karmakrafts.kcml.ir.k2.element.K2IrTypeAlias
import dev.karmakrafts.kcml.ir.k2.element.K2IrTypeParameter
import dev.karmakrafts.kcml.ir.k2.element.K2IrValueDeclaration
import dev.karmakrafts.kcml.ir.k2.element.K2IrValueParameter
import dev.karmakrafts.kcml.ir.k2.element.K2IrVariable
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrDeclaration
import dev.karmakrafts.kcml.ir.k2.element.asKcmlIrElement
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.symbols.IrAnonymousInitializerSymbol
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrClassifierSymbol
import org.jetbrains.kotlin.ir.symbols.IrConstructorSymbol
import org.jetbrains.kotlin.ir.symbols.IrEnumEntrySymbol
import org.jetbrains.kotlin.ir.symbols.IrFieldSymbol
import org.jetbrains.kotlin.ir.symbols.IrFileSymbol
import org.jetbrains.kotlin.ir.symbols.IrFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrLocalDelegatedPropertySymbol
import org.jetbrains.kotlin.ir.symbols.IrPropertySymbol
import org.jetbrains.kotlin.ir.symbols.IrReplSnippetSymbol
import org.jetbrains.kotlin.ir.symbols.IrReturnTargetSymbol
import org.jetbrains.kotlin.ir.symbols.IrReturnableBlockSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeAliasSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.symbols.IrValueParameterSymbol
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.symbols.IrVariableSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import dev.karmakrafts.kcml.api.ir.element.IrClassifier as KcmlIrClassifier
import dev.karmakrafts.kcml.api.ir.element.IrDeclaration as KcmlIrDeclaration
import dev.karmakrafts.kcml.api.ir.element.IrElement as KcmlIrElement
import dev.karmakrafts.kcml.api.ir.symbol.IrCallableSymbol as KcmlIrCallableSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrClassSymbol as KcmlIrClassSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrClassifierSymbol as KcmlIrClassifierSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrConstructorSymbol as KcmlIrConstructorSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrDeclarationSymbol as KcmlIrDeclarationSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrEnumEntrySymbol as KcmlIrEnumEntrySymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFieldSymbol as KcmlIrFieldSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFileSymbol as KcmlIrFileSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrFunctionSymbol as KcmlIrFunctionSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrPropertySymbol as KcmlIrPropertySymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrReturnTargetSymbol as KcmlIrReturnTargetSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrReturnableBlockSymbol as KcmlIrReturnableBlockSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrSymbol as KcmlIrSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrTypeAliasSymbol as KcmlIrTypeAliasSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrTypeParameterSymbol as KcmlIrTypeParameterSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrValueParameterSymbol as KcmlIrValueParameterSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrValueSymbol as KcmlIrValueSymbol
import dev.karmakrafts.kcml.api.ir.symbol.IrVariableSymbol as KcmlIrVariableSymbol

/** Wraps a compiler IR symbol without accessing its owner. */
@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrSymbol = when (this) {
    is IrClassifierSymbol -> asKcmlIrSymbol(builtIns)
    is IrTypeAliasSymbol -> asKcmlIrSymbol(builtIns)
    is IrReturnTargetSymbol -> asKcmlIrSymbol(builtIns)
    is IrPropertySymbol -> asKcmlIrSymbol(builtIns)
    is IrValueSymbol -> asKcmlIrSymbol(builtIns)
    is IrFieldSymbol -> asKcmlIrSymbol(builtIns)
    is IrEnumEntrySymbol -> asKcmlIrSymbol(builtIns)
    is IrFileSymbol -> asKcmlIrSymbol(builtIns)
    is IrLocalDelegatedPropertySymbol -> wrapCallable(builtIns)
    is IrAnonymousInitializerSymbol, is IrReplSnippetSymbol -> wrapDeclaration(builtIns)
    else -> K2IrSymbol(this) { owner.asKcmlIrElement(builtIns) }
}

/** Wraps the class or type alias returned by a compiler classifier lookup. */
fun IrSymbol.asKcmlIrClassifierSymbol(builtIns: IrBuiltIns): KcmlIrClassifierSymbol = when (this) {
    is IrClassifierSymbol -> asKcmlIrSymbol(builtIns)
    is IrTypeAliasSymbol -> asKcmlIrSymbol(builtIns)
    else -> error("Expected a K2 IR classifier symbol")
}

internal fun IrSymbol.asKcmlIrDeclarationSymbol(builtIns: IrBuiltIns): KcmlIrDeclarationSymbol =
    asKcmlIrSymbol(builtIns) as? KcmlIrDeclarationSymbol ?: wrapDeclaration(builtIns)

internal fun IrSymbol.asKcmlIrCallableSymbol(builtIns: IrBuiltIns): KcmlIrCallableSymbol =
    asKcmlIrSymbol(builtIns) as? KcmlIrCallableSymbol ?: wrapCallable(builtIns)

@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrSymbol.wrapDeclaration(builtIns: IrBuiltIns): KcmlIrDeclarationSymbol =
    object : K2IrSymbol<KcmlIrDeclaration>(
        this, { (owner as? IrDeclaration)?.asKcmlIrDeclaration(builtIns) }), KcmlIrDeclarationSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
private fun IrSymbol.wrapCallable(builtIns: IrBuiltIns): KcmlIrCallableSymbol = object : K2IrSymbol<KcmlIrDeclaration>(
    this, { (owner as? IrDeclaration)?.asKcmlIrDeclaration(builtIns) }), KcmlIrCallableSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrClassifierSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrClassifierSymbol = when (this) {
    is IrClassSymbol -> asKcmlIrSymbol(builtIns)
    is IrTypeParameterSymbol -> asKcmlIrSymbol(builtIns)
    else -> object : K2IrSymbol<KcmlIrClassifier>(
        this, { owner.asKcmlIrElement(builtIns) as? KcmlIrClassifier }), KcmlIrClassifierSymbol {}
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrTypeAliasSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrTypeAliasSymbol =
    object : K2IrSymbol<K2IrTypeAlias>(this, { K2IrTypeAlias(owner, builtIns) }), KcmlIrTypeAliasSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrTypeParameterSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrTypeParameterSymbol =
    object : K2IrSymbol<K2IrTypeParameter>(this, { K2IrTypeParameter(owner, builtIns) }), KcmlIrTypeParameterSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrClassSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrClassSymbol =
    object : K2IrSymbol<K2IrClass>(this, { K2IrClass(owner, builtIns) }), KcmlIrClassSymbol {}

fun IrReturnTargetSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrReturnTargetSymbol = when (this) {
    is IrFunctionSymbol -> asKcmlIrSymbol(builtIns)
    is IrReturnableBlockSymbol -> asKcmlIrSymbol(builtIns)
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrReturnableBlockSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrReturnableBlockSymbol =
    object : K2IrSymbol<K2IrReturnableBlock>(
        this, { K2IrReturnableBlock(owner, builtIns) }), KcmlIrReturnableBlockSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrFunctionSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrFunctionSymbol = when (this) {
    is IrConstructorSymbol -> asKcmlIrSymbol(builtIns)
    else -> object : K2IrSymbol<K2IrFunction<*>>(this, { K2IrFunction(owner, builtIns) }), KcmlIrFunctionSymbol {}
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrConstructorSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrConstructorSymbol =
    object : K2IrSymbol<K2IrConstructor>(this, { K2IrConstructor(owner, builtIns) }), KcmlIrConstructorSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrPropertySymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrPropertySymbol =
    object : K2IrSymbol<K2IrProperty>(this, { K2IrProperty(owner, builtIns) }), KcmlIrPropertySymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrFieldSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrFieldSymbol =
    object : K2IrSymbol<K2IrField>(this, { K2IrField(owner, builtIns) }), KcmlIrFieldSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrValueSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrValueSymbol = when (this) {
    is IrVariableSymbol -> asKcmlIrSymbol(builtIns)
    is IrValueParameterSymbol -> asKcmlIrSymbol(builtIns)
    else -> object : K2IrSymbol<K2IrValueDeclaration<*>>(
        this, { K2IrValueDeclaration(owner, builtIns) }), KcmlIrValueSymbol {}
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrVariableSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrVariableSymbol =
    object : K2IrSymbol<K2IrVariable>(this, { K2IrVariable(owner, builtIns) }), KcmlIrVariableSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrValueParameterSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrValueParameterSymbol =
    object : K2IrSymbol<K2IrValueParameter>(
        this, { K2IrValueParameter(owner, builtIns) }), KcmlIrValueParameterSymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrEnumEntrySymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrEnumEntrySymbol =
    object : K2IrSymbol<K2IrEnumEntry>(this, { K2IrEnumEntry(owner, builtIns) }), KcmlIrEnumEntrySymbol {}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun IrFileSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrFileSymbol =
    object : K2IrSymbol<K2IrFile>(this, { K2IrFile(owner, builtIns) }), KcmlIrFileSymbol {}

/** Returns the underlying compiler IR symbol; rejects symbols from other providers. */
fun KcmlIrSymbol.asK2IrSymbol(): IrSymbol {
    require(this is K2IrSymbol<*>) { "Expected a symbol backed by K2 IR" }
    return delegate
}

private open class K2IrSymbol<out O : KcmlIrElement>(
    val delegate: IrSymbol, private val wrapOwner: () -> O?
) : KcmlIrSymbol {
    final override val owner: O?
        get() = if (delegate.isBound) wrapOwner() else null

    final override fun equals(other: Any?): Boolean = other is K2IrSymbol<*> && delegate === other.delegate
    final override fun hashCode(): Int = System.identityHashCode(delegate)
}