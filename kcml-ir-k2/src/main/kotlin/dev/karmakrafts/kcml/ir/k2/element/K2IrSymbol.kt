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

package dev.karmakrafts.kcml.ir.k2.element

import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import dev.karmakrafts.kcml.api.ir.element.IrDeclaration as KcmlIrDeclaration
import dev.karmakrafts.kcml.api.ir.element.IrSymbol as KcmlIrSymbol

/** Wraps a compiler IR symbol without accessing its owner. */
fun IrSymbol.asKcmlIrSymbol(builtIns: IrBuiltIns): KcmlIrSymbol = K2IrSymbol(this, builtIns)

/** Returns the underlying compiler IR symbol; rejects symbols from other providers. */
fun KcmlIrSymbol.asK2IrSymbol(): IrSymbol {
    require(this is K2IrSymbol) { "Expected a symbol backed by K2 IR" }
    return delegate
}

private class K2IrSymbol(val delegate: IrSymbol, private val builtIns: IrBuiltIns) : KcmlIrSymbol {
    @OptIn(UnsafeDuringIrConstructionAPI::class)
    override val owner: KcmlIrDeclaration?
        get() = if (delegate.isBound) (delegate.owner as? IrDeclaration)?.asKcmlIrDeclaration(builtIns) else null

    override fun equals(other: Any?): Boolean = other is K2IrSymbol && delegate === other.delegate
    override fun hashCode(): Int = System.identityHashCode(delegate)
}